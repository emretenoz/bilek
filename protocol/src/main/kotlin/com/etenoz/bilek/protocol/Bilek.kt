package com.etenoz.bilek.protocol

/** Telefon ve saat uygulamasının ortak sabitleri. */
object Bilek {
    /** ChannelClient kanal yolu. */
    const val CHANNEL_PATH = "/bilek/stream"

    /** Telefon uygulamasının Wear Data Layer'da ilan ettiği yetenek. */
    const val PHONE_CAPABILITY = "bilek_phone"

    /** Mesaj başlığı: [1 bayt tür][4 bayt uzunluk]. */
    const val HEADER_SIZE = 5
}

/**
 * Protokoldeki mesaj türleri ve kablodaki 1 baytlık kodları.
 * Kodlar sabittir; bir türün kodu sonradan değiştirilmemeli.
 * Gövde kodlama/çözme Aşama 3'te eklenecek.
 */
enum class MessageType(val code: Byte) {
    HELLO(0x01),
    FRAME(0x02),
    ACK(0x03),
    TAP(0x10),
    LONG_PRESS(0x11),
    SWIPE(0x12),
    SCROLL(0x13),
    KEY(0x14),
    START(0x20),
    STOP(0x21);

    companion object {
        private val byCode = entries.associateBy { it.code }

        /** Bilinmeyen kod için null döner. */
        fun fromCode(code: Byte): MessageType? = byCode[code]
    }
}
