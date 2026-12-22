package com.pulse4pro.buds.protocol

/**
 * CRC-16/XMODEM (poly 0x1021, init 0x0000, no reflection) as used by Samsung Galaxy Buds
 * RFCOMM/SPP frames across the msgID + payload slice.
 */
object Crc16 {
    private val TABLE = IntArray(256).apply {
        for (i in 0 until 256) {
            var crc = i shl 8
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
            this[i] = crc
        }
    }

    fun compute(data: ByteArray, offset: Int = 0, length: Int = data.size - offset): Int {
        var crc = 0x0000
        for (i in offset until offset + length) {
            val b = data[i].toInt() and 0xFF
            val idx = ((crc ushr 8) xor b) and 0xFF
            crc = ((crc shl 8) xor TABLE[idx]) and 0xFFFF
        }
        return crc and 0xFFFF
    }
}
