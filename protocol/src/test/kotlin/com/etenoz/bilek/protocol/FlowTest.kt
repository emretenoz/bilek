package com.etenoz.bilek.protocol

import org.junit.Assert.*
import org.junit.Test

class FlowTest {
    @Test fun roundScreen() {
        val rect=fit(400,400,100,200)
        assertEquals(.5f to .5f,rect.point(200f,200f))
        assertNull(rect.point(50f,200f))
        assertTrue(rect.top>0 && rect.left>100)
        assertEquals(0f to 0f,rect.point(rect.left,rect.top))
    }
    @Test fun bounded() {
        val flow=Flow(true)
        assertTrue(flow.ready(0))
        assertTrue(flow.offer(1,byteArrayOf(2),0))
        assertFalse(flow.ready(500))
        assertFalse(flow.ack(2,510))
        assertTrue(flow.ack(1,520))
        assertTrue(flow.quality<55)
        assertFalse(flow.offer(2,byteArrayOf(2),1000))
        assertTrue(flow.offer(3,byteArrayOf(3),1500))
    }
    @Test fun recoversAndCaps() {
        val f=Flow(false)
        assertEquals(35,f.quality)
        assertTrue(f.offer(1,byteArrayOf(1),0))
        assertFalse(f.ready(200))
        f.ack(1,900)
        assertTrue(f.quality<35)
        for (id in 2..20) {
            assertTrue(f.offer(id,byteArrayOf(id.toByte()),id*1000L))
            f.ack(id,id*1000L+50)
        }
        assertEquals(35,f.quality)
    }
    @Test fun rotationDropsOldWaitAndImageCache() {
        val f=Flow(true)
        assertTrue(f.offer(1,byteArrayOf(1),0))
        f.resetGeometry()
        assertTrue(f.offer(2,byteArrayOf(1),1))
        assertTrue(f.ack(1,2))
        assertFalse(f.ready(400))
        assertTrue(f.ack(2,410))
    }
    @Test fun exitNeverHitsImage() {
        for ((w,h) in listOf(200 to 480,480 to 200,400 to 400)) {
            val rect=fit(400,400,w,h)
            val (x,y)=rect.exitCenter(400,400)
            assertNull(rect.point(x,y))
        }
    }
}
