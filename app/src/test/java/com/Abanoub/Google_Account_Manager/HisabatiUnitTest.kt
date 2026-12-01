package com.Abanoub.Google_Account_Manager

import com.Abanoub.Google_Account_Manager.data.local.entity.UpdateIntervalType
import com.Abanoub.Google_Account_Manager.security.CryptoManager
import com.Abanoub.Google_Account_Manager.util.DateUtils
import com.Abanoub.Google_Account_Manager.util.QrCodeHelper
import com.Abanoub.Google_Account_Manager.util.ThermalPrinterManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class HisabatiUnitTest {

    @Test
    fun fourteenDayTestCalculation_isExact() {
        val start = 1_700_000_000_000L
        val end = DateUtils.calculateTestEndDate(start)
        val diffDays = TimeUnit.MILLISECONDS.toDays(end - start)
        assertEquals(14L, diffDays)

        val remainingAtStart = DateUtils.calculateRemainingDays(end, start)
        assertEquals(14, remainingAtStart)

        val remainingAfterEnd = DateUtils.calculateRemainingDays(end, end + 1000L)
        assertEquals(0, remainingAfterEnd)
    }

    @Test
    fun updateScheduleCalculation_handlesAllIntervals() {
        val base = 1_700_000_000_000L
        val threeDays = DateUtils.calculateNextUpdateDate(UpdateIntervalType.THREE_DAYS, base, null)
        assertEquals(3L, TimeUnit.MILLISECONDS.toDays(threeDays - base))

        val fiveDays = DateUtils.calculateNextUpdateDate(UpdateIntervalType.FIVE_DAYS, base, null)
        assertEquals(5L, TimeUnit.MILLISECONDS.toDays(fiveDays - base))

        val oneWeek = DateUtils.calculateNextUpdateDate(UpdateIntervalType.ONE_WEEK, base, null)
        assertEquals(7L, TimeUnit.MILLISECONDS.toDays(oneWeek - base))

        val oneMonth = DateUtils.calculateNextUpdateDate(UpdateIntervalType.ONE_MONTH, base, null)
        assertEquals(30L, TimeUnit.MILLISECONDS.toDays(oneMonth - base))

        val manualTarget = base + TimeUnit.DAYS.toMillis(10)
        val manual = DateUtils.calculateNextUpdateDate(UpdateIntervalType.MANUAL, base, manualTarget)
        assertEquals(manualTarget, manual)
    }

    @Test
    fun qrPayload_containsOnlyUidAndParsesSafely() {
        val uid = "abc-123-xyz"
        val payload = QrCodeHelper.buildQrPayload(uid)
        assertEquals("GAM_ACC:abc-123-xyz", payload)
        assertEquals(uid, QrCodeHelper.parseAccountUid(payload))
        assertNull(QrCodeHelper.parseAccountUid("https://example.com"))
    }

    @Test
    fun pinHashing_verifiesCorrectPinAndRejectsWrongPin() {
        val salt = CryptoManager.generateSalt()
        val hash = CryptoManager.hashPin("123456", salt)
        assertTrue(CryptoManager.verifyPin("123456", salt, hash))
        assertFalse(CryptoManager.verifyPin("654321", salt, hash))
    }

    @Test
    fun iPrintPacketFraming_hasValidHeaderTrailerAndCrc() {
        val payload = byteArrayOf(0x33)
        val packet = ThermalPrinterManager.frameIPrintPacket(0xAF, payload)
        assertEquals(0x51.toByte(), packet[0])
        assertEquals(0x78.toByte(), packet[1])
        assertEquals(0xAF.toByte(), packet[2])
        assertEquals(0x00.toByte(), packet[3])
        assertEquals(0x01.toByte(), packet[4])
        assertEquals(0x00.toByte(), packet[5])
        assertEquals(0x33.toByte(), packet[6])
        assertEquals(ThermalPrinterManager.crc8(payload), packet[7])
        assertEquals(0xFF.toByte(), packet[8])
    }
}
