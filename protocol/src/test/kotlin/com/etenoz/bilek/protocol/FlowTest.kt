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
        assertEquals(65,flow.quality)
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
    @Test fun wifiDetailAndFrameBudget() {
        val f=Flow(true)
        assertEquals(960,f.edge)
        assertEquals(75,f.quality)
        assertTrue(f.offer(1,byteArrayOf(1),0))
        assertTrue(f.ack(1,32))
        assertEquals(18L,f.waitMillis(32))
        assertTrue(f.ready(50))
        assertEquals(240,Flow(false).edge)
    }
    @Test fun zoomAndPanKeepInputAligned() {
        val centered=zoom(480,480,444,960,.5f,.5f)
        assertEquals(480f,centered.width,0.1f)
        assertEquals(.5f,centered.point(240f,240f)!!.second,.001f)
        val top=zoom(480,480,444,960,0f,0f)
        assertEquals(0f,top.point(240f,240f)!!.second,.001f)
        val bottom=zoom(480,480,444,960,1f,1f)
        assertEquals(1f,bottom.point(240f,240f)!!.second,.001f)
        assertEquals(480f,zoom(480,480,960,444,.5f,.5f).height,.1f)
    }
}
