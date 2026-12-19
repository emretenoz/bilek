@file:Suppress("DEPRECATION","MissingPermission")
package com.etenoz.bilek.link

import android.bluetooth.*
import android.content.Context
import android.net.*
import android.net.nsd.*
import android.os.Build
import com.etenoz.bilek.protocol.*
import java.io.*
import java.net.*
import java.util.UUID
import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

private val uuid = UUID.fromString("97d9c07e-5a59-41bf-ad7f-6b41bdfc2c81")
private val timer=ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy=true }
private const val TYPE="_bilek._tcp."
private fun Context.adapter()=requireNotNull(getSystemService(BluetoothManager::class.java).adapter)
fun pairedDevices(context:Context)=context.adapter().bondedDevices.map { (it.name ?: "Android") to it.address }

class Pipe(val raw:Socket,val radio:BluetoothSocket?=null,private val drain:CountDownLatch?=null):Closeable {
    val wifi get()=radio==null
    override fun close() {
        runCatching { raw.close() }
        if (radio!=null) timer.schedule({ runCatching { radio?.close() } },1,TimeUnit.SECONDS)
    }
    fun finishWrites() {
        val pending=drain ?: return
        runCatching { raw.shutdownOutput(); pending.await(800,TimeUnit.MILLISECONDS) }
    }
}

// Android TLS uses a TCP file descriptor. Only encrypted TLS records cross this loopback pair.
private fun bridge(bt:BluetoothSocket):Pipe {
    val loop=InetAddress.getLoopbackAddress()
    val tcp=Socket()
    try {
        val pump=ServerSocket(0,1,loop).use { server ->
            tcp.connect(InetSocketAddress(loop,server.localPort),1000)
            server.accept().also {
                if (it.port!=tcp.localPort) { it.close(); error("Loopback") }
            }
        }
        tcp.tcpNoDelay=true
        pump.tcpNoDelay=true
        val sent=CountDownLatch(1)
        fun relay(input:InputStream,output:OutputStream,outbound:Boolean=false) = thread(isDaemon=true) {
            try { input.copyTo(output); output.flush() } catch (_:IOException) {}
            finally {
                if (outbound) sent.countDown()
                else { runCatching { pump.close() }; runCatching { bt.close() } }
            }
        }
        relay(bt.inputStream,pump.getOutputStream())
        relay(pump.getInputStream(),bt.outputStream,true)
        return Pipe(tcp,bt,sent)
    } catch(e:Exception) { tcp.close(); bt.close(); throw e }
}

fun dial(context:Context,address:String):Pipe {
    val device=context.adapter().getRemoteDevice(address)
    check(device.bondState==BluetoothDevice.BOND_BONDED)
    val bt=device.createRfcommSocketToServiceRecord(uuid)
    val timeout=timer.schedule({ runCatching { bt.close() } },8,TimeUnit.SECONDS)
    try { bt.connect(); return bridge(bt) }
    catch(e:Exception) { bt.close(); throw e }
    finally { timeout.cancel(false) }
}

private fun Context.wifi():Network? {
    val cm=getSystemService(ConnectivityManager::class.java)
    return cm.allNetworks.firstOrNull { n ->
        cm.getNetworkCapabilities(n)?.let {
            it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && it.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        }==true
    }
}

private fun Context.local(net:Network) = getSystemService(ConnectivityManager::class.java)
    .getLinkProperties(net)?.linkAddresses?.firstOrNull { it.address is Inet4Address }

class Host(private val context:Context,private val accept:(Pipe)->Unit):Closeable {
    @Volatile private var open=true
    @Volatile private var bluetooth:BluetoothServerSocket?=null
    @Volatile private var tcp:ServerSocket?=null
    private val nsd=context.getSystemService(NsdManager::class.java)
    private val slots=Semaphore(3)
    private fun deliver(pipe:Pipe) {
        if (!open || !slots.tryAcquire()) { pipe.close(); return }
        thread(isDaemon=true) {
            try { pipe.use(accept) } catch (_:Exception) {} finally { slots.release() }
        }
    }
    fun start() {
        thread(isDaemon=true) {
            while(open) {
                try {
                    context.adapter().listenUsingRfcommWithServiceRecord("Bilek",uuid).use { server ->
                        bluetooth=server
                        while(open) {
                            val bt=server.accept()
                            if (bt.remoteDevice.bondState==BluetoothDevice.BOND_BONDED) deliver(bridge(bt))
                            else bt.close()
                        }
                    }
                } catch (_:Exception) { Thread.sleep(2000) }
            }
        }
        thread(isDaemon=true) {
            while(open) {
                val registration=object:NsdManager.RegistrationListener {
                    override fun onRegistrationFailed(s:NsdServiceInfo,c:Int) {}
                    override fun onUnregistrationFailed(s:NsdServiceInfo,c:Int) {}
                    override fun onServiceRegistered(s:NsdServiceInfo) {}
                    override fun onServiceUnregistered(s:NsdServiceInfo) {}
                }
                try {
                    val net=requireNotNull(context.wifi())
                    val local=requireNotNull(context.local(net))
                    ServerSocket(0,4,local.address).use { server ->
                        tcp=server
                        server.soTimeout=1500
                        val info=NsdServiceInfo().apply {
                            serviceName="Bilek"
                            serviceType=TYPE
                            port=server.localPort
                            if (Build.VERSION.SDK_INT>=33) network=net
                        }
                        nsd.registerService(info,NsdManager.PROTOCOL_DNS_SD,registration)
                        while(open && context.wifi()==net && context.local(net)==local) {
                            try {
                                val s=server.accept()
                                if (sameSubnet(local.address.address,local.prefixLength,s.inetAddress.address)) {
                                    s.tcpNoDelay=true
                                    deliver(Pipe(s))
                                } else s.close()
                            } catch (_:SocketTimeoutException) {}
                        }
                    }
                } catch (_:Exception) { Thread.sleep(2000) }
                finally { runCatching { nsd.unregisterService(registration) } }
            }
        }
    }
    override fun close() {
        open=false
        runCatching { bluetooth?.close() }
        runCatching { tcp?.close() }
    }
}

fun discover(context:Context):Pipe? {
    val net=context.wifi() ?: return null
    val local=context.local(net) ?: return null
    val nsd=context.getSystemService(NsdManager::class.java)
    val results=LinkedBlockingQueue<InetSocketAddress>(8)
    val busy=AtomicBoolean()
    val listener=object:NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(t:String) {}
        override fun onDiscoveryStopped(t:String) {}
        override fun onStartDiscoveryFailed(t:String,c:Int) {}
        override fun onStopDiscoveryFailed(t:String,c:Int) {}
        override fun onServiceLost(s:NsdServiceInfo) {}
        override fun onServiceFound(s:NsdServiceInfo) {
            if (!s.serviceName.startsWith("Bilek") || !busy.compareAndSet(false,true)) return
            nsd.resolveService(s,object:NsdManager.ResolveListener {
                override fun onResolveFailed(i:NsdServiceInfo,c:Int) { busy.set(false) }
                override fun onServiceResolved(i:NsdServiceInfo) {
                    busy.set(false)
                    val ips=if (Build.VERSION.SDK_INT>=34) i.hostAddresses else listOfNotNull(i.host)
                    ips.firstOrNull { sameSubnet(local.address.address,local.prefixLength,it.address) }
                        ?.let { results.offer(InetSocketAddress(it,i.port)) }
                }
            })
        }
    }
    val end=System.nanoTime()+TimeUnit.SECONDS.toNanos(2)
    try {
        if (Build.VERSION.SDK_INT>=33) nsd.discoverServices(TYPE,NsdManager.PROTOCOL_DNS_SD,net,context.mainExecutor,listener)
        else nsd.discoverServices(TYPE,NsdManager.PROTOCOL_DNS_SD,listener)
        val target=results.poll(1800,TimeUnit.MILLISECONDS) ?: return null
        val socket=net.socketFactory.createSocket()
        try {
            socket.tcpNoDelay=true
            socket.connect(target,TimeUnit.NANOSECONDS.toMillis(end-System.nanoTime()).coerceAtLeast(1).toInt())
            return Pipe(socket)
        } catch(e:Exception) { socket.close(); throw e }
    } finally { runCatching { nsd.stopServiceDiscovery(listener) } }
}
