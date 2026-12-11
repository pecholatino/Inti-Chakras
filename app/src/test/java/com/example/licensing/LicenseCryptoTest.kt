package com.example.licensing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseCryptoTest {

  @Test
  fun generatedCodeVerifiesForMatchingDeviceAndRejectsOthers() {
    val devCode = LicenseCrypto.deriveDeviceCode("android-test-seed-12345")
    val code =
      LicenseCrypto.generateActivationCode(
        deviceCode = devCode,
        plan = LicensePlan.PRO,
        duration = LicenseDuration.DAYS_90,
        salt = 12345,
        anyDevice = false,
      )

    val valid = LicenseCrypto.verifyActivationCode(code, devCode)
    assertTrue(valid is LicenseCrypto.VerifyOutcome.Valid)
    val payload = (valid as LicenseCrypto.VerifyOutcome.Valid).payload
    assertEquals(LicensePlan.PRO, payload.plan)
    assertEquals(LicenseDuration.DAYS_90, payload.duration)
    assertEquals(12345, payload.salt)

    val wrongDevice = LicenseCrypto.verifyActivationCode(code, "ZZZZ-YYYY")
    assertTrue(wrongDevice is LicenseCrypto.VerifyOutcome.WrongDeviceOrTampered)
  }

  @Test
  fun anyDeviceCodeVerifiesAcrossDevicesWithPrefix() {
    val code =
      LicenseCrypto.generateActivationCode(
        deviceCode = "IGNORED",
        plan = LicensePlan.BASIC,
        duration = LicenseDuration.DAYS_30,
        salt = 777,
        anyDevice = true,
      )

    val res = LicenseCrypto.verifyActivationCode("IC-$code", "7K4M-9P2X")
    assertTrue(res is LicenseCrypto.VerifyOutcome.Valid)
    val payload = (res as LicenseCrypto.VerifyOutcome.Valid).payload
    assertEquals(LicensePlan.BASIC, payload.plan)
    assertEquals(LicenseDuration.DAYS_30, payload.duration)
    assertTrue(payload.anyDevice)
  }

  @Test
  fun survey3DayGiftCodeVerifiesCleanly() {
    val code =
      LicenseCrypto.generateActivationCode(
        deviceCode = "7K4M-9P2X",
        plan = LicensePlan.PRO,
        duration = LicenseDuration.DAYS_3,
        salt = 4242,
        anyDevice = false,
      )
    val verified = LicenseCrypto.verifyActivationCode(code, "7K4M-9P2X")
    assertTrue(verified is LicenseCrypto.VerifyOutcome.Valid)
    val payload = (verified as LicenseCrypto.VerifyOutcome.Valid).payload
    assertEquals(LicensePlan.PRO, payload.plan)
    assertEquals(LicenseDuration.DAYS_3, payload.duration)
    assertEquals(3, payload.duration.days)
  }
}
