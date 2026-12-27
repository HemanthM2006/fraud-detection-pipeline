package kit

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class EngineTest {
    @Test fun levelerImprovesQuietPassagesWithoutChangingZerosOrClippingPeaks() {
        val leveler = MixedLeveler()
        repeat(40) {
            val quiet = ShortArray(320) { if (it % 2 == 0) 1147 else -1147 }
            leveler.apply(quiet)
            if (it == 39) assertTrue(quiet.last().toInt() in -2294..-1500)
        }
        val peaks = shortArrayOf(32767,-32768,0)
        leveler.apply(peaks)
        assertArrayEquals(shortArrayOf(32767,-32768,0),peaks)
        val silence = ShortArray(320)
        leveler.apply(silence)
        assertArrayEquals(ShortArray(320),silence)
    }
    @Test fun twoWayAutomaticSkipsReceiverWhenWifiIsOff() = runBlocking {
        val own = Fake(EngineId.OWN_VOICE)
        val speaker = Fake(EngineId.SPEAKER)
        fun options(allowed: Boolean) = EngineSelector(listOf(CleanEngine(FakeAdb(false)) { true },own,speaker)
            .filter { automaticReady(it.id,true,true,allowed,bothVoices=true) })
        assertNull(options(false).select(call))
        assertSame(speaker,options(true).select(call.copy(speakerRequested=true)))
        assertFalse(automaticReady(EngineId.SPEAKER,true,false,true,true))
        assertTrue(automaticReady(EngineId.OWN_VOICE,true,true,true,false))
    }
    @Test fun mixedHelperHasAnIndependentTrackContract() {
        val mixed = SilenceWatchdog(EngineId.CLEAN,true)
        repeat(150) { mixed.accept(frame(Track.MIXED,320)) }
        assertTrue(mixed.complete)
        assertThrows(EngineFailed::class.java) {
            SilenceWatchdog(EngineId.CLEAN).accept(frame(Track.MIXED,320))
        }
        val silent = SilenceWatchdog(EngineId.CLEAN,true)
        assertThrows(EngineFailed::class.java) { repeat(150) { silent.accept(frame(Track.MIXED,0)) } }
    }
    @Test fun screenOffDropsBlockedFramesUntilRecovery() {
        val changes = mutableListOf<Boolean>()
        val gate = MicGate(false) { changes.add(it) }
        repeat(3000) { assertFalse(gate.accept(true,false)) }
        assertTrue(gate.accept(false,true))
        assertEquals(3000L,gate.dropped)
        assertEquals(listOf(true,false),changes)
    }
    @Test fun blockedTestsFailAndAwakeRecoveryIsBounded() {
        assertThrows(IllegalStateException::class.java) { MicGate(true) {}.accept(true,false) }
        val gate = MicGate(false) {}
        repeat(149) { assertFalse(gate.accept(true,true)) }
        assertThrows(IllegalStateException::class.java) { gate.accept(true,true) }
    }
    @Test fun compressionPreservesSilenceSignAndRange() {
        val samples = ShortArray(65536) { (it - 32768).toShort() }
        boostQuietAudio(samples)
        assertEquals(0,samples[32768].toInt())
        assertEquals(3,samples[32769].toInt())
        assertEquals(-3,samples[32767].toInt())
        assertTrue(samples.indices.drop(1).all { samples[it] >= samples[it-1] })
    }
    @Test fun fallbackRequiresConfirmationAndSpeakerConsent() {
        assertFalse(automaticReady(EngineId.OWN_VOICE,true,false,true))
        assertFalse(automaticReady(EngineId.SPEAKER,true,true,false))
        assertFalse(automaticReady(EngineId.SPEAKER,false,true,true))
        assertTrue(automaticReady(EngineId.SPEAKER,true,true,true))
    }
    private val call = ProtectedCall("id",false) { true }
    private fun frame(track: Track, nonzero: Int) = AudioFrame(track,ShortArray(320) {
        if (it < nonzero) 1 else 0
    },0)
    @Test fun exactBoundary() {
        val watch = SilenceWatchdog(EngineId.OWN_VOICE)
        watch.accept(frame(Track.RECEIVER,320))
        watch.accept(frame(Track.RECEIVER,160))
        repeat(147) { watch.accept(frame(Track.RECEIVER,0)) }
        assertFalse(watch.complete)
        watch.accept(frame(Track.RECEIVER,0))
        assertTrue(watch.complete)
    }
    @Test fun oneBelowBoundary() {
        val watch = SilenceWatchdog(EngineId.SPEAKER)
        watch.accept(frame(Track.MIXED,320))
        watch.accept(frame(Track.MIXED,159))
        assertThrows(EngineFailed::class.java) { repeat(148) { watch.accept(frame(Track.MIXED,0)) } }
    }
    @Test fun independentChannels() {
        val watch = SilenceWatchdog(EngineId.CLEAN)
        repeat(150) { watch.accept(frame(Track.CALLER,320)) }
        assertFalse(watch.complete)
        assertThrows(EngineFailed::class.java) { repeat(150) { watch.accept(frame(Track.RECEIVER,0)) } }
    }
    private class FakeAdb(val wifi: Boolean = true, val fail: Boolean = false) : LocalBridge {
        var closed = false
        override fun connectedToWifi() = wifi
        override suspend fun prepare() { check(!fail) { "Connection refused" } }
        override suspend fun release() { closed = true }
        override fun frames(call: ProtectedCall) = flow<AudioFrame> { error("Helper lost") }
    }
    private inner class Fake(override val id: EngineId, val silent: Boolean = false) : CaptureEngine {
        override suspend fun isAvailable() = true
        var stopped = false
        override suspend fun stop() { stopped = true }
        override fun start(call: ProtectedCall) = flow {
            repeat(150) { emit(frame(if (id == EngineId.SPEAKER) Track.MIXED else Track.RECEIVER,
                if (silent) 0 else 320)) }
        }
    }
    @Test fun orderAndOptIn() = runBlocking {
        val own = Fake(EngineId.OWN_VOICE)
        val speaker = Fake(EngineId.SPEAKER)
        val clean = CleanEngine(FakeAdb()) { true }
        val selector = EngineSelector(listOf(speaker,own,clean))
        assertSame(clean,selector.select(call))
        assertSame(own,EngineSelector(listOf(CleanEngine(FakeAdb(false)) { true }, own)).select(call))
        assertNull(EngineSelector(listOf(speaker)).select(call))
        assertSame(speaker,EngineSelector(listOf(speaker)).select(call.copy(speakerRequested=true)))
    }
    @Test fun failedConnectionOrHelperClosesAndFallsBack() = runBlocking {
        for (failure in listOf(true,false)) {
            val adb = FakeAdb(fail=failure)
            val own = Fake(EngineId.OWN_VOICE)
            val failures = mutableListOf<EngineId>()
            val success = mutableListOf<EngineId>()
            EngineSelector(listOf(own,CleanEngine(adb) { true })).collect(call,true,{},
                { failures += it.engine }, { success += it }) { _,_ -> }
            assertEquals(listOf(EngineId.CLEAN),failures)
            assertEquals(listOf(EngineId.OWN_VOICE),success)
            assertTrue(adb.closed && own.stopped)
        }
    }
    @Test fun silentFallback() = runBlocking {
        val failed = mutableListOf<EngineId>()
        val passed = mutableListOf<EngineId>()
        EngineSelector(listOf(Fake(EngineId.OWN_VOICE,true),Fake(EngineId.SPEAKER))).collect(
            call.copy(speakerRequested=true),true,{}, {failed += it.engine}, {passed += it}) { _,_ -> }
        assertEquals(listOf(EngineId.OWN_VOICE),failed)
        assertEquals(listOf(EngineId.SPEAKER),passed)
    }
    @Test fun interruptedCallStopsWithoutFailureOrFallback(): Unit = runBlocking {
        val own = Fake(EngineId.OWN_VOICE)
        var active = true
        try {
            EngineSelector(listOf(own)).collect(call.copy(stillEligible={ active }),false,{},
                { error("No engine failure expected") },{ error("No pass expected") }) { _,_ -> active = false }
            fail<Unit>("Expected cancellation")
        } catch (_: CancellationException) { assertTrue(own.stopped) }
    }
    @Test fun partialEnableRollsBackAllThree() {
        val off = mutableListOf<String>()
        val options = DebugOptions(object : Switches {
            override fun change(key: String, enabled: Boolean) {
                if (!enabled) off += key
                else if (key == "adb_enabled") error("Permission revoked")
            }
        })
        assertThrows(IllegalStateException::class.java) { options.enable() }
        assertEquals(listOf("adb_wifi_enabled","adb_enabled","development_settings_enabled"),off)
    }
}
