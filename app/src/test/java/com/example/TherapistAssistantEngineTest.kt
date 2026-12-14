package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.MissingGeminiApiKeyException
import com.example.ai.RecommendedProgramType
import com.example.ai.TherapistAssistantEngine
import com.example.model.ChakraAudioStyle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TherapistAssistantEngineTest {

  @Test
  fun `missing GEMINI_API_KEY throws clear setup exception without touching Firebase`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val engine = TherapistAssistantEngine(context = context, apiKeyProvider = { "" })

    var caught: Throwable? = null
    try {
      engine.sendMessage("Consultante con estrés", emptyList(), 0)
    } catch (t: Throwable) {
      caught = t
    }

    assertTrue(caught is MissingGeminiApiKeyException)
    assertTrue(caught?.message.orEmpty().contains("GEMINI_API_KEY"))

    val engineWithDefault =
      TherapistAssistantEngine(context = context, apiKeyProvider = { "GEMINI_API_KEY_DEFAULT_VALUE" })
    var caughtDefault: Throwable? = null
    try {
      engineWithDefault.sendMessage("Consultante con estrés", emptyList(), 0)
    } catch (t: Throwable) {
      caughtDefault = t
    }
    assertTrue(caughtDefault is MissingGeminiApiKeyException)
  }

  @Test
  fun `parses structured Gemini protocol response with suggested mantra`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val engine = TherapistAssistantEngine(context = context, apiKeyProvider = { "test-key" })
    val sampleJson =
      """
      {
        "assistantReply": "Te recomiendo una sesión de 528 Hz para calmar el estrés.",
        "hasProtocol": true,
        "protocol": {
          "title": "Calma Cardiaca 528 Hz",
          "programType": "CHAKRA",
          "frequencyId": "chakra_528",
          "audioStyle": "SOLFEGGIO_BINAURAL",
          "binauralPreset": "THETA",
          "durationMinutes": 15,
          "voiceRepeatSeconds": 30,
          "recommendedPlaybackMode": "VOICE",
          "sessionTips": "Respira lento con audífonos.",
          "suggestedMantra": {
            "title": "Mantra de Calma",
            "tag": "CALMA",
            "text": "Mi corazón late en paz y armonía.",
            "meaning": "Equilibra el sistema nervioso."
          }
        }
      }
      """.trimIndent()

    val result = engine.parseResponseJson(sampleJson, emptyList())
    assertEquals("Te recomiendo una sesión de 528 Hz para calmar el estrés.", result.replyText)
    assertNotNull(result.protocol)
    assertEquals(RecommendedProgramType.CHAKRA, result.protocol?.programType)
    assertEquals(ChakraAudioStyle.SOLFEGGIO_BINAURAL, result.protocol?.audioStyle)
    assertEquals("Mi corazón late en paz y armonía.", result.protocol?.suggestedMantra?.text)
  }
}
