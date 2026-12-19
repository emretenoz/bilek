package com.etenoz.bilek.protocol

import java.security.MessageDigest

fun trusted(saved:String?, remote:String, pairing:Boolean) =
    if (saved==null) pairing else saved==remote

fun code(local:String,peer:String):String = MessageDigest.getInstance("SHA-256")
    .digest(listOf(local,peer).sorted().joinToString(":").toByteArray())
    .take(4).joinToString("") { "%02X".format(it) }.chunked(4).joinToString(" ")

fun backoff(failures:Int) = 1 shl failures.coerceIn(0,3)
fun replace(activeWifi:Boolean,newWifi:Boolean) = !activeWifi || newWifi

fun sameSubnet(local:ByteArray,bits:Int,remote:ByteArray):Boolean {
    if (local.size!=4 || remote.size!=4 || bits !in 1..32) return false
    for (i in 0..3) {
        val used=(bits-i*8).coerceIn(0,8)
        val mask=(255 shl (8-used)) and 255
        if (((local[i].toInt() xor remote[i].toInt()) and mask)!=0) return false
    }
    return true
}
