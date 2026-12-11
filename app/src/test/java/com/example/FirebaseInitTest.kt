package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.ai.configureAppCheck
import com.example.ai.ensureFirebaseAndAppCheck
import com.example.ai.ensureFirebaseInitialized
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseInitTest {

  @Test
  fun `firebase initializes automatically with app check and ai model`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val initializedApp = ensureFirebaseInitialized(context)
    assertNotNull("FirebaseApp should initialize automatically", initializedApp)
    assertEquals("1:653421896299:android:2c59e47e4c8f5ee1c1072e", initializedApp?.options?.applicationId)
    assertEquals("gen-lang-client-0858200332", initializedApp?.options?.projectId)

    configureAppCheck(context, Intent())
    val ensuredApp = ensureFirebaseAndAppCheck(context)
    assertNotNull("ensureFirebaseAndAppCheck should return initialized FirebaseApp", ensuredApp)

    val model =
      Firebase.ai(app = ensuredApp!!).generativeModel(
        modelName = "gemini-3.1-flash-tts-preview",
        generationConfig =
          generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
          },
      )
    assertNotNull(model)
  }
}
