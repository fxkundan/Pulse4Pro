package com.pulse4pro.buds.protocol

import com.pulse4pro.buds.model.EarPlacement
import com.pulse4pro.buds.model.FitStatus
import com.pulse4pro.buds.model.HwEqPreset
import com.pulse4pro.buds.model.NoiseControlMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BudsProtocolTest {

    @Test
    fun crc16XmodemMatchesStandardVector() {
        // Standard CRC-16/XMODEM check value for "123456789" is 0x31C3
        val vector = "123456789".toByteArray(Charsets.US_ASCII)
        assertEquals(0x31C3, Crc16.compute(vector))
    }

    @Test
    fun encodeAndParseNoiseControlFrameRoundTrip() {
        val frameBytes = BudsProtocol.buildNoiseControl(NoiseControlMode.ADAPTIVE)
        assertEquals(BudsProtocol.PREAMBLE, frameBytes.first())
        assertEquals(BudsProtocol.POSTAMBLE, frameBytes.last())

        val parser = BudsProtocol.FrameParser()
        val parsed = parser.feed(frameBytes)
        assertEquals(1, parsed.size)
        assertEquals(BudsProtocol.MSG_NOISE_CONTROLS, parsed[0].msgId)
        assertArrayEquals(byteArrayOf(3), parsed[0].payload)
    }

    @Test
    fun parserHandlesFragmentedAndNoisyConcatenatedStream() {
        val f1 = BudsProtocol.buildEqualizer(HwEqPreset.DYNAMIC)
        val f2 = BudsProtocol.buildAmbientVolume(4)
        val stream = byteArrayOf(0x00, 0xFF.toByte(), 0x12) + f1 + byteArrayOf(0xFD.toByte(), 0x01) + f2

        val parser = BudsProtocol.FrameParser()
        val collected = mutableListOf<BudsProtocol.SppFrame>()
        // Feed 2 bytes at a time to simulate arbitrary RFCOMM reads
        var i = 0
        while (i < stream.size) {
            val end = minOf(stream.size, i + 2)
            collected.addAll(parser.feed(stream.copyOfRange(i, end)))
            i += 2
        }

        assertEquals(2, collected.size)
        assertEquals(BudsProtocol.MSG_EQUALIZER, collected[0].msgId)
        assertEquals(HwEqPreset.DYNAMIC.wireValue, collected[0].payload[0].toInt())
        assertEquals(BudsProtocol.MSG_AMBIENT_VOLUME, collected[1].msgId)
        assertEquals(4, collected[1].payload[0].toInt())
    }

    @Test
    fun parseStatusUpdatedDecodesBatteriesAndPlacements() {
        val payload = byteArrayOf(
            0x01,       // revision/placeholder
            88,         // left battery
            82,         // right battery
            0x00, 0x00, // unused
            0x13,       // left=IN_EAR (1), right=IN_CASE_OPEN (3)
            70,         // case battery
            0x05        // right charging (0x04) + case charging (0x01)
        )
        val status = BudsProtocol.parseStatusUpdated(payload)
        assertNotNull(status)
        assertEquals(88, status!!.leftBattery)
        assertEquals(82, status.rightBattery)
        assertEquals(70, status.caseBattery)
        assertEquals(EarPlacement.IN_EAR, status.leftPlacement)
        assertEquals(EarPlacement.IN_CASE_OPEN, status.rightPlacement)
        assertTrue(!status.leftCharging && status.rightCharging && status.caseCharging)
    }

    @Test
    fun parseFitTestResultMapsStatuses() {
        val res = BudsProtocol.parseFitTestResult(byteArrayOf(1, 0))
        assertNotNull(res)
        assertEquals(FitStatus.GOOD, res!!.left)
        assertEquals(FitStatus.LOOSE, res.right)
    }

    @Test
    fun soundBalanceMapsRangeCorrectly() {
        val center = BudsProtocol.FrameParser().feed(BudsProtocol.buildSoundBalance(0f)).single()
        assertEquals(16, center.payload[0].toInt())
        val left = BudsProtocol.FrameParser().feed(BudsProtocol.buildSoundBalance(-1f)).single()
        assertEquals(0, left.payload[0].toInt())
        val right = BudsProtocol.FrameParser().feed(BudsProtocol.buildSoundBalance(1f)).single()
        assertEquals(32, right.payload[0].toInt())
    }

    @Test
    fun managerInfoHandshakeEncodesExpectedPayload() {
        val frame = BudsProtocol.FrameParser()
            .feed(BudsProtocol.buildManagerInfo(isSamsungDevice = true, sdkInt = 35))
            .single()
        assertEquals(BudsProtocol.MSG_MANAGER_INFO, frame.msgId)
        assertArrayEquals(byteArrayOf(1, 1, 35), frame.payload)
    }
}
