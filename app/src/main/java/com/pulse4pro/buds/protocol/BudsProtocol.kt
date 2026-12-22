package com.pulse4pro.buds.protocol

import com.pulse4pro.buds.model.EarPlacement
import com.pulse4pro.buds.model.FitStatus
import com.pulse4pro.buds.model.GestureAction
import com.pulse4pro.buds.model.HwEqPreset
import com.pulse4pro.buds.model.NoiseControlMode
import java.util.UUID

/**
 * Samsung Galaxy Buds SPP/RFCOMM binary protocol implementation.
 *
 * Frame layout:
 *   0xFD | header(2, LE) | msgID(1) | payload(N) | crc16(2, LE) | 0xDD
 *
 * Verified against open-source GalaxyBudsClient & BudsSwitch protocol documentation:
 *   - length = 1 (msgID) + N (payload) + 2 (CRC), stored in low 10 bits of header (header & 0x03FF)
 *   - CRC-16/XMODEM computed over msgID + payload, stored little-endian
 */
object BudsProtocol {
    val GEAR_MANAGER_UUID: UUID = UUID.fromString("2e73a4ad-332d-41fc-90e2-16bef06523f2")
    val AUTO_SWITCH_UUID: UUID = UUID.fromString("f8620674-a1ed-41ab-a8b9-de9ad655729d")
    val STANDARD_SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    const val PREAMBLE: Byte = 0xFD.toByte()
    const val POSTAMBLE: Byte = 0xDD.toByte()
    const val SMEP_PREAMBLE: Byte = 0xFC.toByte()
    const val SMEP_POSTAMBLE: Byte = 0xCC.toByte()

    // Message IDs (decimal and hex matching Samsung SPP protocol)
    const val MSG_STATUS_UPDATED = 0x60            // 96
    const val MSG_EXTENDED_STATUS_UPDATED = 0x61   // 97
    const val MSG_RESPONSE_ACK = 0x42              // 66
    const val MSG_VERSION_INFO = 0x68              // 104
    const val MSG_SET_IN_BAND_RINGTONE = 0x6E      // 110
    const val MSG_NOISE_CONTROL_ONE_EAR = 0x6F     // 111
    const val MSG_NOISE_CONTROLS = 0x78            // 120
    const val MSG_SET_TOUCH_HOLD_NOISE = 0x79      // 121
    const val MSG_DETECT_CONVERSATIONS = 0x7A      // 122
    const val MSG_DETECT_CONVERSATIONS_DURATION = 0x7B // 123
    const val MSG_AMBIENT_VOLUME = 0x84            // 132
    const val MSG_EQUALIZER = 0x86                 // 134
    const val MSG_MANAGER_INFO = 0x88              // 136
    const val MSG_AMBIENT_DURING_CALL = 0x8B       // 139
    const val MSG_SOUND_BALANCE = 0x8F             // 143
    const val MSG_LOCK_TOUCHPAD = 0x90             // 144
    const val MSG_SET_TOUCHPAD_OPTION = 0x92       // 146
    const val MSG_EXTRA_HIGH_AMBIENT = 0x96        // 150
    const val MSG_FIT_TEST = 0x9D                  // 157
    const val MSG_FIT_TEST_RESULT = 0x9E           // 158
    const val MSG_FIND_MY_EARBUDS_START = 0xA0     // 160
    const val MSG_FIND_MY_EARBUDS_STOP = 0xA1      // 161
    const val MSG_MUTE_EARBUD = 0xA2               // 162

    data class SppFrame(
        val msgId: Int,
        val payload: ByteArray,
        val isResponse: Boolean = false,
        val isFragment: Boolean = false,
        val rawBytes: ByteArray = ByteArray(0)
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is SppFrame) return false
            return msgId == other.msgId &&
                isResponse == other.isResponse &&
                isFragment == other.isFragment &&
                payload.contentEquals(other.payload)
        }

        override fun hashCode(): Int {
            var result = msgId
            result = 31 * result + payload.contentHashCode()
            result = 31 * result + isResponse.hashCode()
            result = 31 * result + isFragment.hashCode()
            return result
        }
    }

    data class StatusUpdate(
        val leftBattery: Int,
        val rightBattery: Int,
        val caseBattery: Int,
        val leftPlacement: EarPlacement,
        val rightPlacement: EarPlacement,
        val leftCharging: Boolean,
        val rightCharging: Boolean,
        val caseCharging: Boolean
    )

    data class ExtendedStatusUpdate(
        val revision: Int,
        val leftBattery: Int?,
        val rightBattery: Int?,
        val caseBattery: Int?,
        val leftPlacement: EarPlacement,
        val rightPlacement: EarPlacement,
        val eqPreset: HwEqPreset?,
        val noiseMode: NoiseControlMode?,
        val ambientVolume: Int?,
        val soundBalance: Int?,
        val touchLocked: Boolean?,
        val voiceDetect: Boolean?,
        val extraHighAmbient: Boolean?,
        val leftCharging: Boolean?,
        val rightCharging: Boolean?,
        val caseCharging: Boolean?
    )

    data class FitTestResult(
        val left: FitStatus,
        val right: FitStatus
    )

    fun encodeFrame(msgId: Int, payload: ByteArray = ByteArray(0)): ByteArray {
        val lengthField = 1 + payload.size + 2 // msgID + payload + CRC16
        val header = lengthField and 0x03FF
        val crcInput = ByteArray(1 + payload.size)
        crcInput[0] = (msgId and 0xFF).toByte()
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, crcInput, 1, payload.size)
        }
        val crc = Crc16.compute(crcInput)

        val frame = ByteArray(1 + 2 + 1 + payload.size + 2 + 1)
        frame[0] = PREAMBLE
        frame[1] = (header and 0xFF).toByte()
        frame[2] = ((header ushr 8) and 0xFF).toByte()
        frame[3] = (msgId and 0xFF).toByte()
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, frame, 4, payload.size)
        }
        val crcOffset = 4 + payload.size
        frame[crcOffset] = (crc and 0xFF).toByte()
        frame[crcOffset + 1] = ((crc ushr 8) and 0xFF).toByte()
        frame[crcOffset + 2] = POSTAMBLE
        return frame
    }

    /**
     * Stateful streaming parser that handles partial reads, concatenated frames,
     * and resynchronizes on 0xFD when noise bytes appear.
     */
    class FrameParser {
        private var buffer = ByteArray(0)

        fun feed(chunk: ByteArray, count: Int = chunk.size): List<SppFrame> {
            if (count <= 0) return emptyList()
            val merged = ByteArray(buffer.size + count)
            System.arraycopy(buffer, 0, merged, 0, buffer.size)
            System.arraycopy(chunk, 0, merged, buffer.size, count)
            buffer = merged

            val frames = mutableListOf<SppFrame>()
            var cursor = 0
            while (cursor < buffer.size) {
                if (buffer[cursor] != PREAMBLE) {
                    cursor++
                    continue
                }
                if (buffer.size - cursor < 7) {
                    break // Need more bytes for minimum frame (FD + 2 hdr + 1 id + 2 crc + DD)
                }
                val headerLo = buffer[cursor + 1].toInt() and 0xFF
                val headerHi = buffer[cursor + 2].toInt() and 0xFF
                val header = headerLo or (headerHi shl 8)
                val bodyLen = header and 0x03FF // msgID + payload + CRC
                val isFragment = (header and 0x0800) != 0
                val isResponse = (header and 0x1000) != 0

                if ((header and 0xE000) != 0 || bodyLen < 3 || bodyLen > 1024) {
                    cursor++ // Invalid header; resync
                    continue
                }

                val totalLen = 1 + 2 + bodyLen + 1 // preamble + header + bodyLen + postamble
                if (buffer.size - cursor < totalLen) {
                    break // Wait for rest of frame
                }

                if (buffer[cursor + totalLen - 1] != POSTAMBLE) {
                    cursor++ // Framing mismatch; resync
                    continue
                }

                val payloadLen = bodyLen - 3
                val crcInputOffset = cursor + 3 // msgID + payload
                val crcInputLen = 1 + payloadLen
                val expectedCrc = Crc16.compute(buffer, crcInputOffset, crcInputLen)
                val crcOffset = crcInputOffset + crcInputLen
                val actualCrc = (buffer[crcOffset].toInt() and 0xFF) or
                    ((buffer[crcOffset + 1].toInt() and 0xFF) shl 8)

                if (expectedCrc != actualCrc) {
                    cursor++ // Bad checksum; resync
                    continue
                }

                val msgId = buffer[crcInputOffset].toInt() and 0xFF
                val payload = if (payloadLen > 0) {
                    buffer.copyOfRange(crcInputOffset + 1, crcInputOffset + 1 + payloadLen)
                } else {
                    ByteArray(0)
                }
                val raw = buffer.copyOfRange(cursor, cursor + totalLen)
                frames.add(SppFrame(msgId, payload, isResponse, isFragment, raw))
                cursor += totalLen
            }

            buffer = if (cursor >= buffer.size) {
                ByteArray(0)
            } else {
                buffer.copyOfRange(cursor, buffer.size)
            }
            return frames
        }

        fun reset() {
            buffer = ByteArray(0)
        }
    }

    // ---- Command builders ----

    fun buildNoiseControl(mode: NoiseControlMode): ByteArray =
        encodeFrame(MSG_NOISE_CONTROLS, byteArrayOf((mode.wireValue and 0xFF).toByte()))

    fun buildAmbientVolume(level: Int): ByteArray =
        encodeFrame(MSG_AMBIENT_VOLUME, byteArrayOf(level.coerceIn(0, 4).toByte()))

    fun buildExtraHighAmbient(enabled: Boolean): ByteArray =
        encodeFrame(MSG_EXTRA_HIGH_AMBIENT, byteArrayOf(if (enabled) 1 else 0))

    fun buildEqualizer(preset: HwEqPreset): ByteArray =
        encodeFrame(MSG_EQUALIZER, byteArrayOf((preset.wireValue and 0xFF).toByte()))

    fun buildSoundBalance(balanceFloat: Float): ByteArray {
        // Maps -1.0 (full L) .. 0.0 (center) .. +1.0 (full R) -> 0 .. 32
        val byteVal = ((balanceFloat.coerceIn(-1f, 1f) + 1f) * 16f).toInt().coerceIn(0, 32)
        return encodeFrame(MSG_SOUND_BALANCE, byteArrayOf(byteVal.toByte()))
    }

    fun buildDetectConversations(enabled: Boolean): ByteArray =
        encodeFrame(MSG_DETECT_CONVERSATIONS, byteArrayOf(if (enabled) 1 else 0))

    fun buildDetectConversationsDuration(seconds: Int): ByteArray {
        val step = when {
            seconds <= 5 -> 0
            seconds <= 10 -> 1
            else -> 2
        }
        return encodeFrame(MSG_DETECT_CONVERSATIONS_DURATION, byteArrayOf(step.toByte()))
    }

    fun buildNoiseControlOneEar(enabled: Boolean): ByteArray =
        encodeFrame(MSG_NOISE_CONTROL_ONE_EAR, byteArrayOf(if (enabled) 1 else 0))

    fun buildAmbientDuringCall(enabled: Boolean): ByteArray =
        encodeFrame(MSG_AMBIENT_DURING_CALL, byteArrayOf(if (enabled) 1 else 0))

    fun buildTouchLock(locked: Boolean): ByteArray =
        encodeFrame(
            MSG_LOCK_TOUCHPAD,
            byteArrayOf(if (locked) 0 else 1, 1, 1, 1, 1, 1, 1) // 0=locked, 1=unlocked + gesture masks
        )

    fun buildTouchHoldAction(left: GestureAction, right: GestureAction): ByteArray =
        encodeFrame(
            MSG_SET_TOUCHPAD_OPTION,
            byteArrayOf((left.wireValue and 0xFF).toByte(), (right.wireValue and 0xFF).toByte())
        )

    fun buildFindMyEarbuds(start: Boolean): ByteArray =
        encodeFrame(if (start) MSG_FIND_MY_EARBUDS_START else MSG_FIND_MY_EARBUDS_STOP)

    fun buildMuteEarbud(muteLeft: Boolean, muteRight: Boolean): ByteArray =
        encodeFrame(
            MSG_MUTE_EARBUD,
            byteArrayOf(if (muteLeft) 1 else 0, if (muteRight) 1 else 0)
        )

    fun buildFitTest(start: Boolean): ByteArray =
        encodeFrame(MSG_FIT_TEST, byteArrayOf(if (start) 1 else 0))

    /**
     * Introduces this app to the earbuds (Samsung Wearable client ID = 1) so the Buds
     * immediately respond with EXTENDED_STATUS_UPDATED.
     */
    fun buildManagerInfo(isSamsungDevice: Boolean, sdkInt: Int): ByteArray =
        encodeFrame(
            MSG_MANAGER_INFO,
            byteArrayOf(
                1, // Wearable app client type
                if (isSamsungDevice) 1 else 2,
                (sdkInt and 0xFF).toByte()
            )
        )

    /**
     * Read-only property request on the Auto-Switch (SMEP) channel (FC ... CC).
     */
    fun buildSmepQueryValues(): ByteArray = byteArrayOf(
        SMEP_PREAMBLE, 0x06, 0x00, 0x01, 0x44, 0x00, 0x02, 0x9B.toByte(), 0x97.toByte(), SMEP_POSTAMBLE
    )

    // ---- Payload decoders ----

    fun parseStatusUpdated(payload: ByteArray): StatusUpdate? {
        if (payload.size < 7) return null
        val placementByte = payload[5].toInt() and 0xFF
        val chargingByte = if (payload.size > 7) payload[7].toInt() and 0xFF else 0
        return StatusUpdate(
            leftBattery = (payload[1].toInt() and 0xFF).coerceIn(0, 100),
            rightBattery = (payload[2].toInt() and 0xFF).coerceIn(0, 100),
            caseBattery = (payload[6].toInt() and 0xFF).coerceIn(0, 100),
            leftPlacement = EarPlacement.fromWire((placementByte ushr 4) and 0x0F),
            rightPlacement = EarPlacement.fromWire(placementByte and 0x0F),
            leftCharging = (chargingByte and 0x10) != 0,
            rightCharging = (chargingByte and 0x04) != 0,
            caseCharging = (chargingByte and 0x01) != 0
        )
    }

    fun parseExtendedStatus(payload: ByteArray): ExtendedStatusUpdate? {
        if (payload.size < 13) return null
        val revision = payload[0].toInt() and 0xFF
        val leftBat = (payload[2].toInt() and 0xFF).takeIf { it in 1..100 }
        val rightBat = (payload[3].toInt() and 0xFF).takeIf { it in 1..100 }
        val placementByte = payload[6].toInt() and 0xFF
        val caseBat = (payload[7].toInt() and 0xFF).takeIf { it in 1..100 }
        val eqPreset = HwEqPreset.fromWire(payload[9].toInt() and 0xFF)
        val touchByte = payload[10].toInt() and 0xFF
        val noiseMode = NoiseControlMode.fromWire(payload[12].toInt() and 0xFF)
        val ambientVol = payload.getOrNull(23)?.toInt()?.and(0xFF)?.coerceIn(0, 4)
        val balance = payload.getOrNull(25)?.toInt()?.and(0xFF)?.coerceIn(0, 32)
        val voiceDetect = payload.getOrNull(26)?.let { (it.toInt() and 0xFF) != 0 }
        val chargingByte = if (payload.size > 43 && revision >= 11) payload[43].toInt() and 0xFF else null
        val extraHigh = payload.getOrNull(45)?.let { (it.toInt() and 0xFF) != 0 }

        return ExtendedStatusUpdate(
            revision = revision,
            leftBattery = leftBat,
            rightBattery = rightBat,
            caseBattery = caseBat,
            leftPlacement = EarPlacement.fromWire((placementByte ushr 4) and 0x0F),
            rightPlacement = EarPlacement.fromWire(placementByte and 0x0F),
            eqPreset = eqPreset,
            noiseMode = noiseMode,
            ambientVolume = ambientVol,
            soundBalance = balance,
            touchLocked = (touchByte and 0x80) == 0,
            voiceDetect = voiceDetect,
            extraHighAmbient = extraHigh,
            leftCharging = chargingByte?.let { (it and 0x10) != 0 },
            rightCharging = chargingByte?.let { (it and 0x04) != 0 },
            caseCharging = chargingByte?.let { (it and 0x01) != 0 }
        )
    }

    fun parseFitTestResult(payload: ByteArray): FitTestResult? {
        if (payload.size < 2) return null
        return FitTestResult(
            left = FitStatus.fromWire(payload[0].toInt() and 0xFF),
            right = FitStatus.fromWire(payload[1].toInt() and 0xFF)
        )
    }

    fun toHex(bytes: ByteArray): String = bytes.joinToString(" ") { "%02X".format(it) }
}
