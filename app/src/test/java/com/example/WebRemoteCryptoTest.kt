package com.example

import com.example.remote.DeviceTelemetryHelper
import com.example.remote.WebRemoteCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebRemoteCryptoTest {

    @Test
    fun pairingCodeMatchesExpectedFormat() {
        val code = WebRemoteCrypto.generatePairingCode()
        assertTrue(Regex("""^AUTO-[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}$""").matches(code))
    }

    @Test
    fun topicDerivationIsDeterministicAndCaseInsensitive() {
        val t1 = WebRemoteCrypto.deriveTopic("AUTO-ABCD-2345-WXYZ")
        val t2 = WebRemoteCrypto.deriveTopic("  auto-abcd-2345-wxyz ")
        assertEquals(t1, t2)
        assertTrue(t1.startsWith("autoai_"))
        assertEquals(31, t1.length)
    }

    @Test
    fun aesGcmRoundTripSucceedsAndRejectsWrongCode() {
        val code = "AUTO-K9M2-P4Q7-R8T3"
        val sampleJson = """{"v":1,"sender":"web","type":"ASK_AI","payload":{"prompt":"আজকের ডলার রেট কত?"}}"""
        val encrypted = WebRemoteCrypto.encryptPacket(code, sampleJson)
        assertNotEquals(sampleJson, encrypted)

        val decrypted = WebRemoteCrypto.decryptPacket(code, encrypted)
        assertEquals(sampleJson, decrypted)

        val wrongKeyResult = WebRemoteCrypto.decryptPacket("AUTO-XXXX-YYYY-ZZZZ", encrypted)
        assertNull(wrongKeyResult)
    }

    @Test
    fun cpuDeltaCalculationIsBoundedAndAccurate() {
        assertEquals(25.0, DeviceTelemetryHelper.computeCpuPercentFromTotals(1000L, 750L), 0.01)
        assertEquals(0.0, DeviceTelemetryHelper.computeCpuPercentFromTotals(0L, 0L), 0.01)
        assertEquals(50.0, DeviceTelemetryHelper.computeProcessCpuPercent(4000L, 1000L, 8), 0.01)
    }
}
