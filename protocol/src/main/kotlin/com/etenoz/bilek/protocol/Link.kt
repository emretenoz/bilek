package com.etenoz.bilek.protocol

import java.security.MessageDigest

fun trusted(saved:String?, remote:String, pairing:Boolean) =
    if (saved==null) pairing else saved==remote

fun code(local:String,peer:String):String = MessageDigest.getInstance("SHA-256")
    .digest(listOf(local,peer).sorted().joinToString(":").toByteArray())
    .take(4).joinToString("") { "%02X".format(it) }.chunked(4).joinToString(" ")

fun backoff(failures:Int) = 1 shl failures.coerceIn(0,3)
fun replace(activeWifi:Boolean,newWifi:Boolean) = !activeWifi || newWifi
