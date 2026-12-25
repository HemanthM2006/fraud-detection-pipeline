package demo

import android.content.Context
import kit.*
import java.io.Closeable

@Suppress("UNUSED_PARAMETER")
class DebugTracks(context: Context, enabled: Boolean) : Closeable {
    fun write(engine: EngineId, frame: AudioFrame) = Unit
    override fun close() = Unit
}
