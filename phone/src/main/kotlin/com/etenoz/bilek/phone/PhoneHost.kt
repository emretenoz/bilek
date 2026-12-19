package com.etenoz.bilek.phone

import android.os.SystemClock.elapsedRealtime
import android.os.Handler
import android.os.Looper
import com.etenoz.bilek.link.*
import com.etenoz.bilek.protocol.*
import java.io.Closeable

class PhoneHost(private val service:CaptureService):Closeable {
    private val main=Handler(Looper.getMainLooper())
    private val identity=Identity(service)
    private val host=Host(service,::connect)
    @Volatile private var active:Remote?=null
    @Volatile private var stopped=false
    fun start()=host.start()
    private inner class Remote(val link:Session):CaptureService.Viewer {
        override val edge get()=flow.edge
        override fun waitMillis()=flow.waitMillis(elapsedRealtime())
        private val flow=Flow(link.wifi)
        override val quality get()=flow.quality
        @Volatile private var epoch=0
        override fun ready():Boolean {
            if (flow.expired(elapsedRealtime())) link.close()
            return flow.ready(elapsedRealtime()) && active===this && !link.closed
        }
        fun ack(id:Int) { require(flow.ack(id,elapsedRealtime())) }
        @Synchronized override fun offer(p:Packet) {
            if (active!==this) return
            if (p is Hello) { flow.resetGeometry(); epoch=p.epoch }
            if (p is Frame && (p.epoch!=epoch || !flow.offer(p.id,p.jpeg,elapsedRealtime()))) return
            link.send(p)
        }
    }
    private fun connect(pipe:Pipe) {
        if (stopped || identity.pin==null) return
        val link=Session(pipe,identity,false)
        val remote=Remote(link)
        var started=false
        try {
            link.run { p ->
                if (!started) {
                    require(p===Start)
                    synchronized(this) {
                        check(!stopped && replace(active?.link?.wifi==true,link.wifi))
                        active?.link?.close()
                        active=remote
                    }
                    started=true
                    main.post { if (active===remote) service.attach(remote) }
                } else {
                    check(active===remote)
                    when(p) {
                        is Ack -> remote.ack(p.id)
                        is Command -> main.post { if (active===remote) service.command(remote,p) }
                        else -> error("Yön")
                    }
                }
            }
        } finally {
            synchronized(this) { if (active===remote) active=null }
            main.post { service.detach(remote) }
        }
    }
    @Synchronized override fun close() {
        stopped=true
        host.close()
        active?.link?.close()
        active=null
    }
}
