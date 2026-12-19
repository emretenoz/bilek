package com.etenoz.bilek.protocol

import org.junit.Assert.*
import org.junit.Test

class LinkTest {
    @Test fun pinMismatchIsFatal() {
        assertFalse(trusted(null,"a",false))
        assertTrue(trusted(null,"a",true))
        assertTrue(trusted("a","a",false))
        assertFalse(trusted("a","b",true))
    }
    @Test fun codesAgree() {
        assertEquals(code("a","b"),code("b","a"))
        assertNotEquals(code("a","c"),code("a","b"))
    }
    @Test fun boundedReconnect() {
        assertEquals(listOf(1,2,4,8,8,8),(0..5).map(::backoff))
    }
    @Test fun wifiWins() {
        assertTrue(replace(false,true))
        assertFalse(replace(true,false))
        assertTrue(replace(true,true))
    }
}
