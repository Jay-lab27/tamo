package com.example.tamo

import com.example.tamo.ui.verifyGgufIntegrity
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.*

class AndroidComplianceSecurityTest {

    @Test
    fun verifyGgufIntegrityValidatesMagicLengthAndSha256() {
        val tempDir = Files.createTempDirectory("tamo_gguf_test").toFile()
        try {
            val validFile = File(tempDir, "valid.gguf")
            val payload = ByteArray(1_048_576) { idx -> (idx % 251).toByte() }
            payload[0] = 'G'.code.toByte()
            payload[1] = 'G'.code.toByte()
            payload[2] = 'U'.code.toByte()
            payload[3] = 'F'.code.toByte()
            validFile.writeBytes(payload)

            val expectedSha = MessageDigest.getInstance("SHA-256")
                .digest(payload)
                .joinToString("") { "%02x".format(it) }

            assertTrue(verifyGgufIntegrity(validFile, payload.size.toLong(), expectedSha))
            assertFalse(verifyGgufIntegrity(validFile, payload.size.toLong() + 1L, expectedSha))
            assertFalse(verifyGgufIntegrity(validFile, payload.size.toLong(), "0".repeat(64)))

            val badMagic = File(tempDir, "badmagic.gguf")
            val badPayload = payload.copyOf().apply { this[0] = 'B'.code.toByte() }
            badMagic.writeBytes(badPayload)
            assertFalse(verifyGgufIntegrity(badMagic))

            val tooSmall = File(tempDir, "small.gguf")
            tooSmall.writeBytes(byteArrayOf('G'.code.toByte(), 'G'.code.toByte(), 'U'.code.toByte(), 'F'.code.toByte()))
            assertFalse(verifyGgufIntegrity(tooSmall))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
