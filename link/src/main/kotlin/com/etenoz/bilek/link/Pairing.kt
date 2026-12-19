@file:Suppress("MissingPermission")
package com.etenoz.bilek.link

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class Pairing(private val context:Context,private val update:(String,Confirmation?)->Unit):Closeable {
    private val main=Handler(Looper.getMainLooper())
    private val identity=Identity(context)
    private val busy=AtomicBoolean()
    @Volatile private var closed=false
    @Volatile private var current:Pipe?=null
    @Volatile private var question:Confirmation?=null
    private var host:Host?=null
    private fun notice(text:String,q:Confirmation?=null) {
        main.post { if (!closed) update(text,q) }
    }
    fun listen() {
        notice("Saatten bu telefonu seçin")
        host=Host(context) { p ->
            if (!p.wifi && !closed && busy.compareAndSet(false,true)) {
                try { exchange(p,false) } finally { busy.set(false) }
            }
        }.also { it.start() }
    }
    fun call(address:String) {
        notice("Telefona bağlanılıyor")
        thread(isDaemon=true) {
            try { dial(context,address).use { if (!closed) exchange(it,true) } }
            catch (_:Exception) { notice("Telefonda eşleştirmeyi başlatın") }
        }
    }
    private fun exchange(p:Pipe,client:Boolean) {
        current=p
        try {
            check(!closed)
            identity.secure(p.raw,client,p.radio!!.remoteDevice.address) { value ->
                val q=Confirmation(value)
                question=q
                notice("Kodlar aynı mı?",q)
                !closed && q.await() && !closed
            }
            p.finishWrites()
            host?.close()
            notice("Eşleşti")
        } catch (_:Exception) { notice("Eşleşme iptal edildi veya bağlantı kesildi") }
        finally { current=null; question=null }
    }
    override fun close() {
        closed=true
        host?.close()
        question?.decide(false)
        current?.close()
    }
}
