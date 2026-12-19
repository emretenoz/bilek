package com.etenoz.bilek.protocol

import java.io.*

sealed interface Packet
data object Start : Packet
data object Stop : Packet
data object Pulse : Packet
data object PermissionNeeded : Packet
data class Hello(val epoch:Int,val width:Int,val height:Int,val control:Boolean): Packet
data class Frame(val epoch:Int,val id:Int,val width:Int,val height:Int,val jpeg:ByteArray): Packet
data class Ack(val id:Int): Packet
sealed interface Command: Packet { val epoch:Int }
data class Tap(override val epoch:Int,val x:Float,val y:Float): Command
data class Back(override val epoch:Int): Command
data class Swipe(override val epoch:Int,val x:Float,val y:Float,val u:Float,val v:Float,val ms:Int): Command

object Wire {
    private const val LIMIT = 512 * 1024
    private fun validate(p:Packet) {
        when(p) {
            is Tap -> require(p.x in 0f..1f && p.y in 0f..1f)
            is Swipe -> require(p.ms in 1..2000 && listOf(p.x,p.y,p.u,p.v).all { it in 0f..1f })
            is Hello -> require(p.width in 1..16384 && p.height in 1..16384)
            is Frame -> require(p.width in 1..1024 && p.height in 1..1024 && p.jpeg.size in 1..LIMIT-16)
            else -> Unit
        }
    }

    fun write(out:OutputStream,p:Packet) {
        validate(p)
        val bytes = ByteArrayOutputStream()
        val type = with(DataOutputStream(bytes)) {
            when(p) {
                Start -> { writeByte(1); MessageType.START }
                Stop -> MessageType.STOP
                Pulse -> MessageType.PULSE
                PermissionNeeded -> MessageType.PERMISSION
                is Hello -> {
                    writeInt(p.epoch); writeInt(p.width); writeInt(p.height); writeBoolean(p.control)
                    MessageType.HELLO
                }
                is Frame -> {
                    writeInt(p.epoch); writeInt(p.id); writeInt(p.width); writeInt(p.height); write(p.jpeg)
                    MessageType.FRAME
                }
                is Ack -> { writeInt(p.id); MessageType.ACK }
                is Back -> { writeInt(p.epoch); writeByte(1); MessageType.KEY }
                is Tap -> { writeInt(p.epoch); writeFloat(p.x); writeFloat(p.y); MessageType.TAP }
                is Swipe -> {
                    writeInt(p.epoch); writeFloat(p.x); writeFloat(p.y)
                    writeFloat(p.u); writeFloat(p.v); writeInt(p.ms)
                    MessageType.SWIPE
                }
            }
        }
        with(DataOutputStream(out)) {
            writeByte(type.code.toInt()); writeInt(bytes.size()); bytes.writeTo(this); flush()
        }
    }

    fun read(input:InputStream):Packet {
        val source = DataInputStream(input)
        val type = MessageType.fromCode(source.readByte())
        val n = source.readInt()
        require(n in 0..LIMIT)
        val body = DataInputStream(ByteArray(n).also(source::readFully).inputStream())
        return with(body) {
            when(type) {
                MessageType.START -> { require(readUnsignedByte()==1); Start }
                MessageType.STOP -> Stop
                MessageType.PULSE -> Pulse
                MessageType.PERMISSION -> PermissionNeeded
                MessageType.HELLO -> Hello(readInt(),readInt(),readInt(),readUnsignedByte().also { require(it<=1) }==1)
                MessageType.FRAME -> Frame(readInt(),readInt(),readInt(),readInt(),readBytes())
                MessageType.ACK -> Ack(readInt())
                MessageType.KEY -> Back(readInt()).also { require(readUnsignedByte()==1) }
                MessageType.TAP -> Tap(readInt(),readFloat(),readFloat())
                MessageType.SWIPE -> Swipe(readInt(),readFloat(),readFloat(),readFloat(),readFloat(),readInt())
                else -> error("Unsupported message")
            }.also { require(available()==0); validate(it) }
        }
    }
}
