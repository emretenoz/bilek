package com.etenoz.bilek.link

import com.etenoz.bilek.protocol.*
import java.io.Closeable
import java.util.concurrent.*
import kotlin.concurrent.thread

class Session(private val pipe:Pipe,identity:Identity,client:Boolean):Closeable {
    val wifi get()=pipe.wifi
    private val tls=identity.secure(pipe.raw,client,null){ false }
    private val queue=ArrayBlockingQueue<Packet>(12)
    @Volatile var closed=false
        private set
    @Volatile private var lastRead=System.nanoTime()
    fun send(packet:Packet) {
        if (!closed && !queue.offer(packet)) close()
    }
    fun run(receive:(Packet)->Unit) {
        val writer=thread(isDaemon=true) {
            try {
                while(!closed) {
                    val p=queue.poll(2,TimeUnit.SECONDS) ?: Pulse
                    Wire.write(tls.outputStream,p)
                    if (p===Stop || p===PermissionNeeded) { pipe.finishWrites(); break }
                }
            } catch (_:Exception) {} finally { close() }
        }
        val watchdog=thread(isDaemon=true) {
            try {
                while(!closed) {
                    Thread.sleep(1500)
                    if (System.nanoTime()-lastRead>7_000_000_000L) close()
                }
            } catch (_:InterruptedException) {}
        }
        try {
            while(!closed) {
                val packet=Wire.read(tls.inputStream)
                lastRead=System.nanoTime()
                if (packet===Stop) break
                if (packet!==Pulse) receive(packet)
            }
        } finally { close(); writer.interrupt(); watchdog.interrupt() }
    }
    override fun close() { closed=true; pipe.close() }
}

class Confirmation(val code:String) {
    private val result=ArrayBlockingQueue<Boolean>(1)
    fun decide(ok:Boolean) { result.offer(ok) }
    fun await()=result.poll(60,TimeUnit.SECONDS)==true
}
