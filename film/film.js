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
function playAt(second){
  if(second!==undefined) video.currentTime=second
  if(video.ended) video.currentTime=0
  video.play().catch(()=>video.focus())
  const screen=document.querySelector('#screen')
  if(smooth) smooth.scrollTo(screen,{offset:-24})
  else screen.scrollIntoView({block:'center'})
  video.focus({preventScroll:true})
}
document.querySelector('#play').onclick=()=>playAt()
rows.forEach(row=>row.onclick=()=>playAt(+row.dataset.time))
let previous
video.ontimeupdate=()=>{
  const current=rows.filter(row=>+row.dataset.time<=video.currentTime).pop()
  if(previous===current)return
  previous?.removeAttribute('aria-current')
  current.setAttribute('aria-current','true')
  document.querySelector('#now').textContent='0'+(rows.indexOf(current)+1)+' / '+current.firstChild.textContent.toUpperCase()
  previous=current
}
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
    gsap.from('video',{scale:.92,scrollTrigger:{trigger:'video',start:'top bottom',end:'top 20%',scrub:.35}})
    rows.forEach(row=>gsap.from(row,{x:-15,duration:.5,scrollTrigger:{trigger:row,start:'top 98%'}}))
    return ()=>{gsap.ticker.remove(frame);smooth.destroy();smooth=null}
  })
}
