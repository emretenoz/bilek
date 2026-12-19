package com.etenoz.bilek.protocol

import org.junit.Assert.*
import org.junit.Test

class GateTest {
    @Test fun onlyActiveUnlockedCurrentGeometry() {
        val current = Hello(9,1080,2400,true)
        assertTrue(accepts(current,Back(9),true))
        assertFalse(accepts(current,Back(8),true))
        assertFalse(accepts(current,Back(9),false))
        assertFalse(accepts(null,Back(9),true))
        assertFalse(accepts(current.copy(control=false),Tap(9,0f,1f),true))
    }
    @Test fun lastPixelInsideBounds() {
        assertEquals(1079f,pixel(1f,1080),0f)
        assertEquals(0f,pixel(0f,1080),0f)
    }
}
