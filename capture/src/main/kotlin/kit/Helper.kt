package kit

import android.content.Context
import android.media.MediaRecorder.AudioSource
import android.os.Looper
import com.flyfishxu.kadb.Kadb
import kotlinx.coroutines.*
import java.io.*
import java.net.*
import java.util.UUID

// One authenticated loopback session. A warm helper owns no recorder between calls.
// Only a READ request consumes another 20 ms. Losing the client stops recording.
private const val SPLIT = 1
private const val MIXED = 2
private const val READ = 3
private const val END = 4
private const val READY = 5
private const val PING = 6
private const val FAILED = 7

object ShellAudio {
    @JvmStatic fun main(args: Array<String>) {
        check(android.os.Process.myUid() == 2000)
        Looper.prepare()
        Socket("127.0.0.1", args[0].toInt()).use { socket ->
            socket.soTimeout = 5000
            socket.tcpNoDelay = true
            val output = DataOutputStream(socket.getOutputStream().buffered())
            val input = DataInputStream(socket.getInputStream())
            output.writeUTF(args[1])
            output.flush()
            check(input.readUTF() == args[2])
            while (true) {
                socket.soTimeout = 0
                val sources = when (input.read()) {
                    -1 -> return
                    PING -> { output.writeByte(READY); output.flush(); continue }
                    SPLIT -> listOf(AudioSource.VOICE_DOWNLINK, AudioSource.VOICE_UPLINK)
                    MIXED -> listOf(AudioSource.VOICE_CALL)
                    else -> error("Unexpected command")
                }
                socket.soTimeout = 5000
                try {
                    withRecorders(sources) { records ->
                        output.writeByte(READY)
                        output.flush()
                        val frame = ByteArray(FRAME)
                        while (true) {
                            when (input.read()) {
                                END -> break
                                READ -> records.forEach { rec ->
                                    val muted = rec.frame(frame,0)
                                    output.writeByte(if (muted) 1 else 0)
                                    output.write(frame)
                                }
                                else -> throw EOFException()
                            }
                            output.flush()
                        }
                    }
                    output.writeByte(READY)
                    output.flush()
                } catch (e: Exception) {
                    output.writeByte(FAILED)
                    output.writeUTF(e.message.orEmpty().take(200))
                    output.flush()
                    return
                }
            }
        }
    }
}

class Helper private constructor(private val socket: Socket, private val job: Job) : Closeable {
    private val input = DataInputStream(socket.getInputStream().buffered())
    private val output = DataOutputStream(socket.getOutputStream())
    private val frame = ByteArray(FRAME)
    private var count = 2

    private fun command(value: Int) {
        output.writeByte(value)
        when (input.read()) {
            READY -> Unit
            FAILED -> error("Shell audio: " + input.readUTF())
            else -> error("Shell helper disconnected")
        }
    }
    fun ping() = command(PING)
    fun begin(mixed: Boolean = false) {
        count = if (mixed) 1 else 2
        command(if (mixed) MIXED else SPLIT)
    }
    fun read(consume: (Int,ByteArray,Boolean) -> Unit) {
        output.writeByte(READ)
        repeat(count) { i ->
            val muted = when (input.read()) {
                0 -> false
                1 -> true
                FAILED -> error("Shell audio: " + input.readUTF())
                else -> error("Shell audio stream closed")
            }
            input.readFully(frame)
            consume(i,frame,muted)
        }
    }
    fun end() = command(END)
    override fun close() {
        runCatching { socket.close() }
        job.cancel()
    }
    companion object {
        suspend fun open(context: Context, adb: Kadb): Helper {
            val secret = UUID.randomUUID().toString()
            val reply = UUID.randomUUID().toString()
            ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use { server ->
                server.soTimeout = 12000
                val apk = context.applicationInfo.sourceDir
                require(!apk.contains("'"))
                val command = "CLASSPATH='$apk' app_process / kit.ShellAudio " +
                    "${server.localPort} $secret $reply"
                val job = CoroutineScope(Dispatchers.IO).launch {
                    try { adb.shell(command) }
                    catch (_: Exception) { android.util.Log.w("Guard","Shell helper disconnected") }
                    finally { server.close() }
                }
                var client: Socket? = null
                try {
                    val socket = server.accept()
                    client = socket
                    socket.soTimeout = 5000
                    socket.tcpNoDelay = true
                    val helper = Helper(socket,job)
                    check(helper.input.readUTF() == secret) { "Helper authentication failed" }
                    currentCoroutineContext().ensureActive()
                    helper.output.writeUTF(reply)
                    helper.ping()
                    return helper
                } catch (e: Throwable) {
                    job.cancel()
                    client?.close()
                    throw e
                }
            }
        }
    }
}
