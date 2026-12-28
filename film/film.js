const video=document.querySelector('video')
const rows=[...document.querySelectorAll('[data-time]')]
const motion=matchMedia('(prefers-reduced-motion: no-preference)')
const wave=document.querySelector('#wave')
for(let i=0;i<36;i++){
  const path=document.createElementNS(wave.namespaceURI,'path')
  let d=''
  for(let x=0;x<=1200;x+=3){
    const y=230+Math.sin(x/73+i*.092)*Math.cos(x/145-i*.04)*(80+i*3)
    d+=(x?'L':'M')+x+' '+y.toFixed(1)
  }
  path.setAttribute('d',d)
  path.setAttribute('opacity',.22+i/90)
  wave.append(path)
}
let smooth
const player=document.querySelector('dialog')
const prev=document.querySelector('#prev')
const next=document.querySelector('#next')
const fallback=document.querySelector('#fallback')
let active=0
const names=rows.map(row=>row.firstChild.textContent.trim())
function highlight(index){
  active=index
  rows.forEach((row,i)=>{
    if(i===index) row.setAttribute('aria-current','true')
    else row.removeAttribute('aria-current')
  })
  document.querySelector('#now').textContent='0'+(index+1)+' / '+names[index].toUpperCase()
  prev.disabled=index===0
  next.disabled=index===rows.length-1
}
function playAt(index){
  if(!player.open){
    player.showModal()
    smooth?.stop()
  }
  if(index!==undefined){
    highlight(index)
    video.currentTime=Number(rows[index].dataset.time)
  }else if(video.ended) video.currentTime=0
  fallback.hidden=true
  video.play().catch(error=>{
    if(error.name!=='AbortError') fallback.hidden=false
  })
}
rows.forEach((row,i)=>{
  const img=new Image()
  img.alt=''
  img.src='scene-'+row.dataset.time+'.jpg'
  row.prepend(img)
  row.onclick=()=>playAt(i)
})
document.querySelector('#play').onclick=()=>playAt()
document.querySelector('#close').onclick=()=>player.close()
player.onclose=()=>{video.pause();smooth?.start()}
player.onclick=e=>{
  if(e.target===player) player.close()
}
prev.onclick=()=>playAt(active-1)
next.onclick=()=>playAt(active+1)
video.ontimeupdate=()=>{
  const i=rows.filter(row=>Number(row.dataset.time)<=video.currentTime).length-1
  if(i>=0 && active!==i) highlight(i)
}
highlight(0)
if(window.gsap && window.ScrollTrigger && window.Lenis){
  gsap.registerPlugin(ScrollTrigger)
  gsap.matchMedia().add(motion.media,()=>{
    smooth=new Lenis({autoRaf:false,anchors:true})
    smooth.on('scroll',ScrollTrigger.update)
    const frame=t=>smooth.raf(t*1000)
    gsap.ticker.add(frame)
    gsap.ticker.lagSmoothing(0)
    gsap.from('h1 span,#intro p,#play',{y:24,opacity:0,duration:.8,stagger:.09,ease:'power3.out'})
    gsap.from('#wave path',{opacity:0,stagger:.018,duration:1})
    gsap.to('#wave',{yPercent:19,scrollTrigger:{trigger:'#intro',start:'top top',end:'bottom top',scrub:true}})

    rows.forEach(row=>gsap.from(row,{x:-15,duration:.5,scrollTrigger:{trigger:row,start:'top 98%'}}))
    return ()=>{gsap.ticker.remove(frame);smooth.destroy();smooth=null}
  })
}
