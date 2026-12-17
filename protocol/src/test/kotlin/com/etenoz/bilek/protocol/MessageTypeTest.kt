package com.etenoz.bilek.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MessageTypeTest {

    @Test
    fun codesAreUnique() {
        val codes = MessageType.entries.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun fromCodeRoundTripsEveryType() {
        for (type in MessageType.entries) {
            assertEquals(type, MessageType.fromCode(type.code))
        }
    }

    @Test
    fun fromCodeReturnsNullForUnknownCode() {
        assertNull(MessageType.fromCode(0x7F))
    }

    @Test
    fun channelPathMatchesDesign() {
        assertEquals("/bilek/stream", Bilek.CHANNEL_PATH)
        assertEquals("bilek_phone", Bilek.PHONE_CAPABILITY)
    }
}
