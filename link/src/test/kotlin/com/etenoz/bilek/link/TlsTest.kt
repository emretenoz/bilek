package com.etenoz.bilek.link

import com.etenoz.bilek.protocol.*
import java.io.File
import java.net.*
import java.security.*
import java.security.cert.X509Certificate
import java.util.concurrent.*
import javax.net.ssl.SSLException
import org.junit.Assert.*
import org.junit.Test
import kotlin.concurrent.thread

class TlsTest {
    private fun fixture():Credentials {
        val file=File.createTempFile("bilek",".p12")
        file.delete()
        try {
            val tool=File(System.getProperty("java.home"),"bin/keytool")
            val process=ProcessBuilder(tool.path,"-genkeypair","-alias","test","-keyalg","EC",
                "-groupname","secp256r1","-dname","CN=Test","-keystore",file.path,
                "-storetype","PKCS12","-storepass","testpass","-noprompt").start()
            check(process.waitFor(15,TimeUnit.SECONDS) && process.exitValue()==0)
            val store=KeyStore.getInstance("PKCS12")
            file.inputStream().use { store.load(it,"testpass".toCharArray()) }
            return Credentials(store.getCertificate("test") as X509Certificate,
                store.getKey("test","testpass".toCharArray()) as PrivateKey)
        } finally { file.delete() }
    }
    private fun exchange(wrong:Boolean) {
        val phone=fixture()
        val watch=fixture()
        ServerSocket(0,1,InetAddress.getLoopbackAddress()).use { listener ->
            val result=FutureTask {
                listener.accept().use { raw ->
                    val tls=phone.handshake(raw,false,watch.pin,false)
                    assertEquals(Start,Wire.read(tls.inputStream))
                    Wire.write(tls.outputStream,Hello(1,1080,2400,true))
                    assertEquals(Tap(1,.25f,.75f),Wire.read(tls.inputStream))
                }
            }
            thread(isDaemon=true) { result.run() }
            Socket(listener.inetAddress,listener.localPort).use { raw ->
                if (wrong) {
                    assertThrows(SSLException::class.java) { watch.handshake(raw,true,watch.pin,false) }
                } else {
                    val tls=watch.handshake(raw,true,phone.pin,false)
                    assertEquals("TLSv1.3",tls.session.protocol)
                    Wire.write(tls.outputStream,Start)
                    assertEquals(Hello(1,1080,2400,true),Wire.read(tls.inputStream))
                    Wire.write(tls.outputStream,Tap(1,.25f,.75f))
                }
            }
            if (!wrong) result.get(10,TimeUnit.SECONDS)
        }
    }
    @Test fun mutualTlsCarriesCommands()=exchange(false)
    @Test fun incorrectPinRejectsSession()=exchange(true)
}
