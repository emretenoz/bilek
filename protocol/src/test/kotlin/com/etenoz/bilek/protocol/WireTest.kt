package com.etenoz.bilek.protocol

import org.junit.Test
import org.junit.Assert.*
import java.io.*

class WireTest {
    private fun bytes(p: Packet) = ByteArrayOutputStream().apply { Wire.write(this,p) }.toByteArray()
    @Test fun goldenStart() {
        assertArrayEquals(byteArrayOf(32,0,0,0,1,1),bytes(Start))
    }
    @Test fun fragmentedStream() {
        val input = ByteArrayInputStream(bytes(Start)+bytes(Tap(4,0f,1f))+bytes(Back(4)))
        assertEquals(Start,Wire.read(input))
        assertEquals(Tap(4,0f,1f),Wire.read(input))
        assertEquals(Back(4),Wire.read(input))
    }
    @Test fun rejectMalformed() {
        for (data in listOf(byteArrayOf(32,0,0,0,1,2),byteArrayOf(2,0,8,0,1),
            byteArrayOf(32,0,0,0,2,1,1),byteArrayOf(127,0,0,0,0),bytes(Ack(3)).dropLast(1).toByteArray())) {
            assertThrows(Exception::class.java) { Wire.read(data.inputStream()) }
        }
    }
    @Test fun rejectInvalidMotion() {
        for (p in listOf(Tap(1,Float.NaN,0f),Tap(1,-1f,1f),Swipe(1,0f,0f,1f,1f,9999)))
            assertThrows(IllegalArgumentException::class.java) { bytes(p) }
    }
    @Test fun frame() {
        val frame = Wire.read(bytes(Frame(1,2,200,400,byteArrayOf(1,2))).inputStream()) as Frame
        assertEquals(2,frame.id)
        assertArrayEquals(byteArrayOf(1,2),frame.jpeg)
    }
    @Test fun roundTrips() {
        for (p in listOf(Start,Stop,Pulse,PermissionNeeded,Hello(2,1080,2300,true),
            Ack(7),Tap(3,.1f,.8f),Swipe(3,.2f,.3f,.9f,.5f,300),Back(3))) {
            assertEquals(p,Wire.read(bytes(p).inputStream()))
        }
    }
    @Test fun truncatedAtAnyOffset() {
        val data = bytes(Swipe(3,.2f,.3f,.9f,.5f,300))
        for (i in data.indices) {
            assertThrows(EOFException::class.java) { Wire.read(data.copyOf(i).inputStream()) }
        }
    }
}
