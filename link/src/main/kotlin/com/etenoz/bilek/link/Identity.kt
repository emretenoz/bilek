package com.etenoz.bilek.link

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties.*
import com.etenoz.bilek.protocol.*
import java.net.Socket
import java.security.*
import java.security.cert.X509Certificate
import java.security.cert.CertificateException
import java.security.spec.ECGenParameterSpec
import javax.net.ssl.*

internal const val TLS_KEY_ALIAS = "bilek-tls-v2"
// Conscrypt signs an already hashed handshake transcript through Android Keystore.
internal fun tlsDigests() = arrayOf(DIGEST_NONE,DIGEST_SHA256,DIGEST_SHA384,DIGEST_SHA512)
private fun fingerprint(cert:X509Certificate) = MessageDigest.getInstance("SHA-256")
    .digest(cert.publicKey.encoded).joinToString("") { "%02x".format(it) }

class Identity(context:Context) {
    private val prefs=context.getSharedPreferences("peer",Context.MODE_PRIVATE)
    val pin get()=prefs.getString("pin",null)
    val address get()=prefs.getString("address",null)
    fun forget() { prefs.edit().clear().commit() }
    @Synchronized private fun keys():KeyStore {
        val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!store.containsAlias(TLS_KEY_ALIAS)) {
            KeyPairGenerator.getInstance(KEY_ALGORITHM_EC,"AndroidKeyStore").apply {
                initialize(KeyGenParameterSpec.Builder(TLS_KEY_ALIAS,PURPOSE_SIGN or PURPOSE_VERIFY)
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                    .setDigests(*tlsDigests()).build())
                generateKeyPair()
            }
        }
        return store
    }

    fun secure(raw:Socket,client:Boolean,pairAddress:String?,approve:(String)->Boolean):SSLSocket {
        val pairing=pairAddress!=null
        val saved=pin
        check(pairing==(saved==null))
        val store=keys()
        val cert=store.getCertificate(TLS_KEY_ALIAS) as X509Certificate
        val key=store.getKey(TLS_KEY_ALIAS,null) as PrivateKey
        val socket=Credentials(cert,key).handshake(raw,client,saved,pairing)
        val remote=fingerprint(socket.session.peerCertificates.first() as X509Certificate)
        check(trusted(saved,remote,pairing))
        if (pairing) {
            socket.soTimeout=65000
            check(approve(code(fingerprint(cert),remote)))
            socket.outputStream.apply { write(1); flush() }
            check(socket.inputStream.read()==1 && pin==null)
            check(prefs.edit().putString("pin",remote).putString("address",pairAddress).commit())
        } else check(pin==remote)
        socket.soTimeout=6500
        return socket
    }
}

internal class Credentials(private val cert:X509Certificate,private val key:PrivateKey) {
    val pin get()=fingerprint(cert)
    fun handshake(raw:Socket,client:Boolean,saved:String?,pairing:Boolean):SSLSocket {
        check(pairing==(saved==null))
        val km=object:X509ExtendedKeyManager() {
            override fun getPrivateKey(alias:String?)=key
            override fun getCertificateChain(alias:String?)=arrayOf(cert)
            override fun getClientAliases(t:String?,i:Array<out Principal>?)=arrayOf(TLS_KEY_ALIAS)
            override fun getServerAliases(t:String?,i:Array<out Principal>?)=arrayOf(TLS_KEY_ALIAS)
            override fun chooseClientAlias(t:Array<out String>?,i:Array<out Principal>?,s:Socket?)=TLS_KEY_ALIAS
            override fun chooseServerAlias(t:String?,i:Array<out Principal>?,s:Socket?)=
                if (t=="EC") TLS_KEY_ALIAS else null
        }
        val trust=object:X509TrustManager {
            override fun getAcceptedIssuers()=emptyArray<X509Certificate>()
            override fun checkClientTrusted(chain:Array<out X509Certificate>,auth:String) = verify(chain)
            override fun checkServerTrusted(chain:Array<out X509Certificate>,auth:String) = verify(chain)
            private fun verify(chain:Array<out X509Certificate>) {
                if (chain.size!=1 || !trusted(saved,fingerprint(chain[0]),pairing))
                    throw CertificateException("Bilinmeyen cihaz")
            }
        }
        val tls=SSLContext.getInstance("TLS").apply { init(arrayOf(km),arrayOf(trust),null) }
        val socket=tls.socketFactory.createSocket(raw,raw.inetAddress.hostAddress,raw.port,true) as SSLSocket
        socket.useClientMode=client
        if (!client) socket.needClientAuth=true
        socket.enabledProtocols=arrayOf("TLSv1.3")
        socket.soTimeout=5000
        socket.startHandshake()
        return socket
    }
}
