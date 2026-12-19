package com.etenoz.bilek.wear

import android.content.Context
import android.net.*
import com.etenoz.bilek.link.*
import com.etenoz.bilek.protocol.*
import java.io.Closeable
import kotlin.concurrent.thread

class WatchLink(private val context:Context,private val update:(Session?,String,Packet?)->Unit):Closeable {
    private val cm=context.getSystemService(ConnectivityManager::class.java)
    private val callback=object:ConnectivityManager.NetworkCallback() {}
    private val identity=Identity(context)
    @Volatile private var open=true
    @Volatile private var active:Session?=null
    private fun report(s:Session?,text:String,p:Packet?=null) {
        context.mainExecutor.execute { if(open && active===s) update(s,text,p) }
    }
    fun start() {
        runCatching {
            cm.requestNetwork(NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),callback)
        }
        thread(isDaemon=true) {
            var failures=0
            while(open) {
                if (active?.wifi!=true) {
                    if (active==null) report(null,"Telefon aranıyor")
                    val wifi=runCatching { discover(context) }.getOrNull()
                    if (wifi!=null) connect(wifi)
                    if (open && active==null) {
                        val bt=runCatching { dial(context,requireNotNull(identity.address)) }.getOrNull()
                        if (bt!=null) connect(bt)
                    }
                }
                if (active==null) {
                    report(null,"Telefonda paylaşımı açın • Yeniden deneniyor")
                    Thread.sleep(backoff(failures++)*1000L)
                } else {
                    failures=0
                    repeat(12) { if(open && active!=null) Thread.sleep(500) }
                }
            }
        }
    }
    private fun connect(pipe:Pipe) {
        try {
            if (!open) { pipe.close(); return }
            val next=Session(pipe,identity,true)
            val ready=java.util.concurrent.CountDownLatch(1)
            val mode=if(next.wifi) "Wi-Fi" else "Bluetooth"
            next.send(Start)
            thread(isDaemon=true) {
                try {
                    next.run { p ->
                        require(p is Hello || p is Frame || p===PermissionNeeded)
                        if (ready.count!=0L) {
                            require(p is Hello)
                            synchronized(this) {
                                check(open && !next.closed)
                                val old=active
                                active=next
                                old?.close()
                            }
                            ready.countDown()
                        }
                        report(next,mode,p)
                    }
                } catch (_:Exception) {} finally {
                    ready.countDown()
                    synchronized(this) {
                        if (active===next) {
                            active=null
                            report(null,"Bağlantı kesildi • Telefonda izni kontrol edin")
                        }
                    }
                }
            }
            if (!ready.await(5,java.util.concurrent.TimeUnit.SECONDS)) next.close()
        } catch (_:Exception) { pipe.close() }
    }
    @Synchronized override fun close() {
        open=false
        val old=active
        active=null
        old?.send(Stop)
        if (old!=null) thread(isDaemon=true) { Thread.sleep(300); old.close() }
        runCatching { cm.unregisterNetworkCallback(callback) }
    }
}
