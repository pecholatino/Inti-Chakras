package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.RecommendedProgramType
import com.example.licensing.LicensePlan
import com.example.model.ChakraCatalog
import com.example.model.PlaybackMode
import com.example.model.TutaKillaAffirmations
import com.example.ui.AudioKind
import com.example.ui.TutaKillaViewModel
import com.example.ui.screens.ActiveSessionScreen
import com.example.ui.screens.ChakraConfigScreen
import com.example.ui.screens.ChakraExplorerScreen
import com.example.ui.screens.DayDetailRecordingScreen
import com.example.ui.screens.InfoScreen
import com.example.ui.screens.LicenseScreen
import com.example.ui.screens.MantraDetailStudioScreen
import com.example.ui.screens.MantraHubScreen
import com.example.ui.screens.PatientModeScreen
import com.example.ui.screens.PatientPlanGeneratorScreen
import com.example.ui.screens.PortadaScreen
import com.example.ui.screens.QrTestScreen
import com.example.ui.screens.QuickTestsScreen
import com.example.ui.screens.QuickTreatmentsScreen
import com.example.ui.screens.RecordingScreen
import com.example.ui.screens.SessionSelectScreen
import com.example.ui.screens.TherapistAssistantScreen
import com.example.ui.screens.TutaKillaHubScreen
import com.example.ui.screens.VitalHarmonyScreen
import com.example.ui.screens.WelcomeClosingAudioScreen
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.TutaKillaTheme
import kotlinx.coroutines.delay

object TutaKillaRoutes {
  const val PORTADA = "portada"
  const val VITAL_HARMONY = "vital_harmony"
  const val CHAKRA_EXPLORER = "chakra_explorer"
  const val CHAKRA_CONFIG = "chakra_config"
  const val MANTRA_HUB = "mantra_hub"
  const val MANTRA_STUDIO = "mantra_studio"
  const val TUTA_KILLA_HUB = "tuta_killa_hub"
  const val SESSION_SELECT = "session_select"
  const val RECORDING = "recording"
  const val DAY_RECORDING = "day_recording"
  const val INFO = "info"
  const val QR_TEST = "qr_test"
  const val ACTIVE_SESSION = "active_session"
  const val LICENSE = "license"
  const val THERAPIST_ASSISTANT = "therapist_assistant"
  const val QUICK_TREATMENTS = "quick_treatments"
  const val QUICK_TESTS = "quick_tests"
  const val PATIENT_PLAN_GENERATOR = "patient_plan_generator"
  const val PATIENT_MODE = "patient_mode"
  const val WELCOME_CLOSING_AUDIO = "welcome_closing_audio"
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      TutaKillaTheme {
        TutaKillaApp()
      }
    }
  }
}

@Composable
fun TutaKillaApp(viewModel: TutaKillaViewModel = viewModel()) {
  val navController = rememberNavController()

  val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
  val voiceDays by viewModel.voiceDays.collectAsStateWithLifecycle()
  val musicDays by viewModel.musicDays.collectAsStateWithLifecycle()
  val customMantras by viewModel.customMantras.collectAsStateWithLifecycle()
  val mantraVoiceSet by viewModel.mantraVoiceSet.collectAsStateWithLifecycle()
  val mantraMusicSet by viewModel.mantraMusicSet.collectAsStateWithLifecycle()
  val chakraConfig by viewModel.chakraConfig.collectAsStateWithLifecycle()
  val vitalConfig by viewModel.vitalConfig.collectAsStateWithLifecycle()
  val introVoiceEnabled by viewModel.introVoiceEnabled.collectAsStateWithLifecycle()
  val introVoiceState by viewModel.introVoiceState.collectAsStateWithLifecycle()
  val hasCustomIntroAudio by viewModel.hasCustomIntroAudio.collectAsStateWithLifecycle()
  val mantraStudioState by viewModel.mantraStudioState.collectAsStateWithLifecycle()
  val treatmentAudioState by viewModel.treatmentAudioState.collectAsStateWithLifecycle()
  val previewState by viewModel.previewState.collectAsStateWithLifecycle()
  val studioState by viewModel.studioState.collectAsStateWithLifecycle()
  val therapyState by viewModel.therapyState.collectAsStateWithLifecycle()
  val qrTestUrl by viewModel.qrTestUrl.collectAsStateWithLifecycle()
  val licenseStatus by viewModel.licenseStatus.collectAsStateWithLifecycle()
  val activationFeedback by viewModel.activationFeedback.collectAsStateWithLifecycle()
  val updateResult by viewModel.updateResult.collectAsStateWithLifecycle()
  val userBanner by viewModel.userBanner.collectAsStateWithLifecycle()
  val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
  val therapistPackSummary by viewModel.therapistPackSummary.collectAsStateWithLifecycle()
  val packRechargeFeedback by viewModel.packRechargeFeedback.collectAsStateWithLifecycle()
  val draftPrescription by viewModel.draftPrescription.collectAsStateWithLifecycle()
  val selectedPrescriptionSource by viewModel.selectedPrescriptionSource.collectAsStateWithLifecycle()
  val latestIssuedCode by viewModel.latestIssuedCode.collectAsStateWithLifecycle()
  val latestIssuedRecord by viewModel.latestIssuedRecord.collectAsStateWithLifecycle()
  val patientActivePlan by viewModel.patientActivePlan.collectAsStateWithLifecycle()
  val patientActivationFeedback by viewModel.patientActivationFeedback.collectAsStateWithLifecycle()
  val patientVoiceReady by viewModel.patientVoiceReady.collectAsStateWithLifecycle()
  val patientVoiceStudioState by viewModel.patientVoiceStudioState.collectAsStateWithLifecycle()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route
  var initialLicensePlan by remember { mutableStateOf(LicensePlan.PRO) }
  var lastVisitedPortadaTag by remember { mutableStateOf<String?>(null) }

  val allMantras = remember(customMantras) {
    ChakraCatalog.chakraMantras + ChakraCatalog.sacredMantras + customMantras
  }

  LaunchedEffect(Unit) {
    viewModel.refreshLicenseStatus()
    viewModel.refreshMantraAudioStatus()
    viewModel.refreshTreatmentAudioStatus()
    viewModel.refreshTherapistPackSummary()
    viewModel.refreshPatientPlanState()
    if (viewModel.isPatientModePreferred.value && viewModel.patientActivePlan.value != null) {
      navController.navigate(TutaKillaRoutes.PATIENT_MODE) {
        launchSingleTop = true
      }
    }
  }

  LaunchedEffect(userBanner) {
    if (userBanner != null) {
      delay(3000L)
      viewModel.clearBanner()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    NavHost(
      navController = navController,
      startDestination = TutaKillaRoutes.PORTADA,
    ) {
      composable(TutaKillaRoutes.PORTADA) {
        PortadaScreen(
          licenseStatus = licenseStatus,
          therapistCreditsRemaining = therapistPackSummary.creditsRemaining,
          patientPlanDosesRemaining = patientActivePlan?.dosesRemaining,
          hasWelcomeAudio = treatmentAudioState.hasWelcomeAudio,
          hasClosingAudio = treatmentAudioState.hasClosingAudio,
          lastVisitedTag = lastVisitedPortadaTag,
          onOpenVitalHarmony = {
            lastVisitedPortadaTag = "card_armonizacion_vital"
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              viewModel.refreshMantraAudioStatus()
              navController.navigate(TutaKillaRoutes.VITAL_HARMONY)
            } else {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onOpenQuickTreatments = {
            lastVisitedPortadaTag = "card_tratamientos_rapidos"
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              viewModel.refreshMantraAudioStatus()
              viewModel.refreshTreatmentAudioStatus()
              navController.navigate(TutaKillaRoutes.QUICK_TREATMENTS)
            } else {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onOpenTherapistAssistant = {
            lastVisitedPortadaTag = "card_asistente_ia"
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseAiAssistant) {
              navController.navigate(TutaKillaRoutes.THERAPIST_ASSISTANT)
            } else {
              viewModel.notifyAiProRequired()
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onOpenPatientPlanGenerator = {
            lastVisitedPortadaTag = "card_enviar_paciente"
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseAiAssistant) {
              viewModel.clearPatientPlanDraftSelection()
              navController.navigate(TutaKillaRoutes.PATIENT_PLAN_GENERATOR)
            } else {
              viewModel.notifyPatientPlanProRequired()
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onOpenPatientMode = {
            lastVisitedPortadaTag = "card_modo_paciente"
            viewModel.enterPatientMode()
            navController.navigate(TutaKillaRoutes.PATIENT_MODE)
          },
          onOpenChakras = {
            lastVisitedPortadaTag = "card_chakras_solfeggio"
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              viewModel.refreshMantraAudioStatus()
              navController.navigate(TutaKillaRoutes.CHAKRA_EXPLORER)
            } else {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onOpenMantras = {
            lastVisitedPortadaTag = "card_mantras_estudio"
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              viewModel.refreshMantraAudioStatus()
              navController.navigate(TutaKillaRoutes.MANTRA_HUB)
            } else {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onOpenWelcomeClosingAudio = {
            lastVisitedPortadaTag = "btn_portada_bienvenida_cierre"
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              viewModel.refreshTreatmentAudioStatus()
              navController.navigate(TutaKillaRoutes.WELCOME_CLOSING_AUDIO)
            } else {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onOpenTutaKillaHub = {
            lastVisitedPortadaTag = "card_tuta_killa_hub"
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              navController.navigate(TutaKillaRoutes.TUTA_KILLA_HUB)
            } else {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onOpenInfo = {
            lastVisitedPortadaTag = "card_por_que_funciona"
            navController.navigate(TutaKillaRoutes.INFO)
          },
          onOpenQuickTests = {
            lastVisitedPortadaTag = "btn_portada_pruebas"
            navController.navigate(TutaKillaRoutes.QUICK_TESTS)
          },
          onOpenQrTest = {
            lastVisitedPortadaTag = "btn_portada_qr_test"
            navController.navigate(TutaKillaRoutes.QR_TEST)
          },
          onOpenLicense = {
            viewModel.refreshLicenseStatus()
            initialLicensePlan = LicensePlan.PRO
            navController.navigate(TutaKillaRoutes.LICENSE)
          },
        )
      }

      composable(TutaKillaRoutes.VITAL_HARMONY) {
        VitalHarmonyScreen(
          config = vitalConfig,
          hasAnyMusic = mantraMusicSet.isNotEmpty(),
          canSendToPatient = licenseStatus.canUseAiAssistant,
          introVoiceEnabled = introVoiceEnabled,
          introVoiceState = introVoiceState,
          hasCustomIntroAudio = hasCustomIntroAudio,
          onSelectJourneyMode = { viewModel.updateVitalJourneyMode(it) },
          onSelectMinutesPerChakra = { viewModel.updateVitalMinutesPerChakra(it) },
          onSelectAudioStyle = { viewModel.updateVitalAudioStyle(it) },
          onSelectBinauralPreset = { viewModel.updateVitalBinauralPreset(it) },
          onSelect8DSpeed = { viewModel.updateVital8DSpeed(it) },
          onToggleIntroVoice = { viewModel.toggleIntroVoice(it) },
          onPreviewIntroVoice = { viewModel.previewIntroVoice(it) },
          onImportCustomIntroAudio = { viewModel.importCustomIntroAudio(it) },
          onDeleteCustomIntroAudio = { viewModel.deleteCustomIntroAudio() },
          onSendToPatient = {
            viewModel.stopIntroVoice()
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseAiAssistant) {
              viewModel.preparePatientPlanDraftFromVital()
              navController.navigate(TutaKillaRoutes.PATIENT_PLAN_GENERATOR)
            } else {
              viewModel.notifyPatientPlanProRequired()
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onStartVitalSession = { mode ->
            viewModel.refreshLicenseStatus()
            if (!viewModel.licenseStatus.value.canUseSessions) {
              navController.navigate(TutaKillaRoutes.LICENSE)
            } else if (viewModel.startVitalHarmonySession(mode, isTestMode = false)) {
              navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
            }
          },
          onOpenMantras = {
            viewModel.stopIntroVoice()
            viewModel.refreshMantraAudioStatus()
            navController.navigate(TutaKillaRoutes.MANTRA_HUB)
          },
          onBackToPortada = {
            viewModel.stopIntroVoice()
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          },
        )
      }

      composable(TutaKillaRoutes.CHAKRA_EXPLORER) {
        ChakraExplorerScreen(
          mantraVoiceSet = mantraVoiceSet,
          mantraMusicSet = mantraMusicSet,
          onSelectFrequency = { freq ->
            viewModel.selectChakraFrequency(freq)
            navController.navigate(TutaKillaRoutes.CHAKRA_CONFIG)
          },
          onOpenVitalHarmony = {
            viewModel.refreshMantraAudioStatus()
            navController.navigate(TutaKillaRoutes.VITAL_HARMONY)
          },
          onOpenMantras = {
            viewModel.refreshMantraAudioStatus()
            navController.navigate(TutaKillaRoutes.MANTRA_HUB)
          },
          onBackToPortada = {
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          },
        )
      }

      composable(TutaKillaRoutes.CHAKRA_CONFIG) {
        val selectedMantra =
          allMantras.firstOrNull { it.id == chakraConfig.selectedMantraId }
            ?: ChakraCatalog.defaultMantraFor(chakraConfig.frequency)
        val isPlayingVoicePrev =
          previewState.playingMantraId == selectedMantra.id &&
            previewState.playingKind == AudioKind.VOICE
        val isPlayingMusicPrev =
          previewState.playingMantraId == selectedMantra.id &&
            previewState.playingKind == AudioKind.MUSIC

        ChakraConfigScreen(
          config = chakraConfig,
          selectedMantra = selectedMantra,
          allMantras = allMantras,
          mantraVoiceSet = mantraVoiceSet,
          mantraMusicSet = mantraMusicSet,
          canUseVoice = licenseStatus.canUseVoice,
          canSendToPatient = licenseStatus.canUseAiAssistant,
          isPlayingVoicePreview = isPlayingVoicePrev,
          isPlayingMusicPreview = isPlayingMusicPrev,
          previewProgress = previewState.progress,
          introVoiceEnabled = introVoiceEnabled,
          introVoiceState = introVoiceState,
          onSelectAudioStyle = { viewModel.updateChakraAudioStyle(it) },
          onSelectBinauralPreset = { viewModel.updateChakraBinauralPreset(it) },
          onSelect8DSpeed = { viewModel.updateChakra8DSpeed(it) },
          onSelectDuration = { viewModel.updateChakraDuration(it) },
          onSelectVoiceRepeat = { viewModel.updateChakraVoiceRepeatSeconds(it) },
          onSelectMantra = { viewModel.selectMantraForChakraSession(it) },
          onToggleIntroVoice = { viewModel.toggleIntroVoice(it) },
          onPreviewIntroVoice = { viewModel.previewIntroVoice(it) },
          onOpenMantraStudio = { mantraId ->
            viewModel.stopPreviewPlayback()
            viewModel.stopIntroVoice()
            viewModel.openMantraStudio(mantraId)
            navController.navigate(TutaKillaRoutes.MANTRA_STUDIO)
          },
          onToggleVoicePreview = {
            viewModel.toggleMantraPreview(selectedMantra.id, AudioKind.VOICE)
          },
          onToggleMusicPreview = {
            viewModel.toggleMantraPreview(selectedMantra.id, AudioKind.MUSIC)
          },
          onUpgradeToPro = {
            viewModel.stopPreviewPlayback()
            viewModel.stopIntroVoice()
            initialLicensePlan = LicensePlan.PRO
            navController.navigate(TutaKillaRoutes.LICENSE)
          },
          onSendToPatient = {
            viewModel.stopPreviewPlayback()
            viewModel.stopIntroVoice()
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseAiAssistant) {
              viewModel.preparePatientPlanDraftFromChakra()
              navController.navigate(TutaKillaRoutes.PATIENT_PLAN_GENERATOR)
            } else {
              viewModel.notifyPatientPlanProRequired()
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onStartSession = { mode ->
            viewModel.refreshLicenseStatus()
            if (!viewModel.licenseStatus.value.canUseSessions) {
              navController.navigate(TutaKillaRoutes.LICENSE)
            } else if (viewModel.startChakraSession(mode, isTestMode = false)) {
              navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
            }
          },
          onBack = {
            viewModel.stopPreviewPlayback()
            viewModel.stopIntroVoice()
            navController.popBackStack()
          },
        )
      }

      composable(TutaKillaRoutes.MANTRA_HUB) {
        MantraHubScreen(
          customMantras = customMantras,
          mantraVoiceSet = mantraVoiceSet,
          mantraMusicSet = mantraMusicSet,
          onOpenMantraStudio = { mantra ->
            viewModel.openMantraStudio(mantra.id)
            navController.navigate(TutaKillaRoutes.MANTRA_STUDIO)
          },
          onUseMantraInSession = { mantra ->
            val targetFreq =
              mantra.linkedFrequencyId?.let { ChakraCatalog.findById(it) }
                ?: ChakraCatalog.sevenChakras[2] // 528 Hz harmonic default
            viewModel.selectChakraFrequency(targetFreq)
            viewModel.selectMantraForChakraSession(mantra.id)
            navController.navigate(TutaKillaRoutes.CHAKRA_CONFIG)
          },
          onCreateCustomMantra = { title, tag, text, meaning ->
            viewModel.createCustomMantra(title, tag, text, meaning)
          },
          onDeleteCustomMantra = { viewModel.deleteCustomMantra(it) },
          onBackToPortada = {
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          },
        )
      }

      composable(TutaKillaRoutes.WELCOME_CLOSING_AUDIO) {
        WelcomeClosingAudioScreen(
          treatmentAudioState = treatmentAudioState,
          onStartRecording = { slot -> viewModel.startTreatmentAudioRecording(slot) },
          onStopAndSaveRecording = { viewModel.stopAndSaveTreatmentAudioRecording() },
          onCancelRecording = { viewModel.cancelTreatmentAudioRecording() },
          onImportAudio = { slot, uri -> viewModel.importTreatmentAudio(slot, uri) },
          onTogglePreview = { slot -> viewModel.toggleTreatmentAudioPreview(slot) },
          onDeleteAudio = { slot -> viewModel.deleteTreatmentAudio(slot) },
          onPermissionResult = { slot, granted, permanentlyDenied ->
            if (!granted) viewModel.showTreatmentMicPermissionHelp(slot, permanentlyDenied)
          },
          onDismissPermissionHelp = { viewModel.dismissTreatmentMicPermissionHelp() },
          onStopStudioOnExit = { viewModel.stopTreatmentStudioIfActive() },
          onBackToPortada = {
            viewModel.stopTreatmentStudioIfActive()
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          },
        )
      }

      composable(TutaKillaRoutes.MANTRA_STUDIO) {
        val currentMantra =
          allMantras.firstOrNull { it.id == mantraStudioState.mantraId }
            ?: ChakraCatalog.chakraMantras.first()
        MantraDetailStudioScreen(
          mantra = currentMantra,
          studioState = mantraStudioState,
          previewState = previewState,
          canUseVoice = licenseStatus.canUseVoice,
          onStartRecording = { viewModel.startMantraRecording() },
          onStopAndSaveRecording = { viewModel.stopAndSaveMantraRecording() },
          onCancelRecording = { viewModel.cancelMantraRecording() },
          onToggleVoicePreview = {
            viewModel.toggleMantraPreview(currentMantra.id, AudioKind.VOICE)
          },
          onToggleMusicPreview = {
            viewModel.toggleMantraPreview(currentMantra.id, AudioKind.MUSIC)
          },
          onImportAudio = { kind, uri -> viewModel.importAudioForMantra(currentMantra.id, kind, uri) },
          onDeleteAudio = { kind -> viewModel.deleteAudioForMantra(currentMantra.id, kind) },
          onPermissionResult = { granted, permanentlyDenied ->
            if (!granted) viewModel.showMantraMicPermissionHelp(permanentlyDenied)
          },
          onPermissionGrantedOnResume = {
            viewModel.dismissMantraPermissionHelp()
            viewModel.startMantraRecording()
          },
          onUseMantraInSession = {
            viewModel.closeMantraStudio()
            val targetFreq =
              currentMantra.linkedFrequencyId?.let { ChakraCatalog.findById(it) }
                ?: chakraConfig.frequency
            viewModel.selectChakraFrequency(targetFreq)
            viewModel.selectMantraForChakraSession(currentMantra.id)
            navController.navigate(TutaKillaRoutes.CHAKRA_CONFIG)
          },
          onUpgradeToPro = {
            viewModel.closeMantraStudio()
            initialLicensePlan = LicensePlan.PRO
            navController.navigate(TutaKillaRoutes.LICENSE)
          },
          onBack = {
            viewModel.closeMantraStudio()
            navController.popBackStack()
          },
        )
      }

      composable(TutaKillaRoutes.TUTA_KILLA_HUB) {
        TutaKillaHubScreen(
          onSelectSession = { session ->
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              viewModel.selectSession(session)
              navController.navigate(TutaKillaRoutes.SESSION_SELECT)
            } else {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onBackToPortada = {
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          },
        )
      }

      composable(TutaKillaRoutes.SESSION_SELECT) {
        val todayIndex = TutaKillaAffirmations.todayDayIndex()
        val hasTodayVoice = voiceDays.getOrNull(todayIndex) == true
        val hasAvailableMusic = musicDays.any { it }
        val isPlayingVoicePreview =
          previewState.playingKind == AudioKind.VOICE &&
            previewState.playingDayIndex != null
        val isPlayingMusicPreview =
          previewState.playingKind == AudioKind.MUSIC &&
            previewState.playingDayIndex != null
        SessionSelectScreen(
          sessionType = activeSession,
          canUseVoice = licenseStatus.canUseVoice,
          canSendToPatient = licenseStatus.canUseAiAssistant,
          hasTodayVoice = hasTodayVoice,
          hasAvailableMusic = hasAvailableMusic,
          isPlayingVoicePreview = isPlayingVoicePreview,
          isPlayingMusicPreview = isPlayingMusicPreview,
          previewProgress = previewState.progress,
          onBackToPortada = {
            viewModel.stopPreviewPlayback()
            navController.popBackStack()
          },
          onOpenRecording = {
            viewModel.stopPreviewPlayback()
            viewModel.refreshWeekStatus()
            navController.navigate(TutaKillaRoutes.RECORDING)
          },
          onOpenQrTest = {
            viewModel.stopPreviewPlayback()
            navController.navigate(TutaKillaRoutes.QR_TEST)
          },
          onUpgradeToPro = {
            viewModel.stopPreviewPlayback()
            initialLicensePlan = LicensePlan.PRO
            navController.navigate(TutaKillaRoutes.LICENSE)
          },
          onSendToPatient = {
            viewModel.stopPreviewPlayback()
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseAiAssistant) {
              viewModel.preparePatientPlanDraftFromTutaKilla()
              navController.navigate(TutaKillaRoutes.PATIENT_PLAN_GENERATOR)
            } else {
              viewModel.notifyPatientPlanProRequired()
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onToggleVoicePreview = { viewModel.toggleTodayVoicePreview() },
          onToggleMusicPreview = { viewModel.toggleAvailableMusicPreview() },
          onStartSession = { mode ->
            viewModel.refreshLicenseStatus()
            if (!viewModel.licenseStatus.value.canUseSessions) {
              navController.navigate(TutaKillaRoutes.LICENSE)
            } else {
              viewModel.startTherapySession(activeSession, mode, isTestMode = false)
              navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
            }
          },
        )
      }

      composable(TutaKillaRoutes.RECORDING) {
        RecordingScreen(
          sessionType = activeSession,
          voiceDays = voiceDays,
          musicDays = musicDays,
          onBack = { navController.popBackStack() },
          onSelectDay = { dayIndex ->
            viewModel.openRecordingStudio(dayIndex)
            navController.navigate(TutaKillaRoutes.DAY_RECORDING)
          },
        )
      }

      composable(TutaKillaRoutes.DAY_RECORDING) {
        val dayIdx = studioState.dayIndex.coerceIn(0, 6)
        DayDetailRecordingScreen(
          sessionType = activeSession,
          studioState = studioState,
          hasVoice = voiceDays.getOrNull(dayIdx) == true,
          hasMusic = musicDays.getOrNull(dayIdx) == true,
          previewState = previewState,
          onBackToDays = {
            viewModel.closeRecordingStudio()
            navController.popBackStack()
          },
          onSwitchDay = { newDay -> viewModel.openRecordingStudio(newDay) },
          onStartRecording = { viewModel.startInAppRecording() },
          onStopAndSaveRecording = { viewModel.stopAndSaveInAppRecording() },
          onCancelRecording = { viewModel.cancelActiveRecording() },
          onToggleVoicePreview = { viewModel.toggleStudioPreview() },
          onImportAudio = { kind, uri -> viewModel.importAudioForDay(dayIdx, kind, uri) },
          onDeleteAudio = { kind -> viewModel.deleteAudioForDay(dayIdx, kind) },
          onToggleMusicPreview = { viewModel.toggleCardPreview(dayIdx, AudioKind.MUSIC) },
          onPermissionResult = { granted, permanentlyDenied ->
            if (!granted) viewModel.showMicrophonePermissionHelp(permanentlyDenied)
          },
          onPermissionGrantedOnResume = {
            viewModel.dismissPermissionHelp()
            viewModel.startInAppRecording()
          },
        )
      }

      composable(TutaKillaRoutes.INFO) {
        InfoScreen(
          onBackToPortada = {
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          }
        )
      }

      composable(TutaKillaRoutes.QR_TEST) {
        QrTestScreen(
          qrUrl = qrTestUrl,
          onUrlChange = { viewModel.updateQrTestUrl(it) },
          onBack = { navController.popBackStack() },
        )
      }

      composable(TutaKillaRoutes.QUICK_TESTS) {
        QuickTestsScreen(
          onPlayQuickSolfeggioTone = { hz -> viewModel.playQuickSolfeggioTone(hz) },
          onPlayQuickSolfeggio8D = { hz -> viewModel.playQuickSolfeggio8D(hz) },
          onStopQuickTone = { viewModel.stopQuickTonePreview() },
          onStartQuickVitalTest = {
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              if (viewModel.startVitalHarmonySession(PlaybackMode.SCREEN_ONLY, isTestMode = true)) {
                navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
              }
            } else {
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onStartQuickChakraTest = {
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              viewModel.selectChakraFrequency(ChakraCatalog.sevenChakras[2]) // 528 Hz
              if (viewModel.startChakraSession(PlaybackMode.SCREEN_ONLY, isTestMode = true)) {
                navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
              }
            } else {
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onStartQuickSessionTest = { sessionType ->
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseSessions) {
              viewModel.startTherapySession(sessionType, PlaybackMode.SCREEN_ONLY, isTestMode = true)
              navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
            } else {
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onBack = {
            viewModel.stopQuickTonePreview()
            navController.popBackStack()
          },
        )
      }

      composable(TutaKillaRoutes.LICENSE) {
        LicenseScreen(
          licenseStatus = licenseStatus,
          therapistCreditsRemaining = therapistPackSummary.creditsRemaining,
          activationFeedback = activationFeedback,
          updateResult = updateResult,
          initialSelectedPlan = initialLicensePlan,
          onActivateCode = { viewModel.activateLicenseCode(it) },
          onCheckUpdates = { viewModel.checkForUpdates() },
          onClearFeedback = { viewModel.clearActivationFeedback() },
          onOpenPackRecharge = {
            viewModel.refreshLicenseStatus()
            if (viewModel.licenseStatus.value.canUseAiAssistant) {
              viewModel.clearPatientPlanDraftSelection()
              navController.navigate(TutaKillaRoutes.PATIENT_PLAN_GENERATOR)
            } else {
              viewModel.notifyPatientPlanProRequired()
            }
          },
          onBack = {
            viewModel.clearActivationFeedback()
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          },
        )
      }

      composable(TutaKillaRoutes.ACTIVE_SESSION) {
        ActiveSessionScreen(
          state = therapyState,
          introVoiceState = introVoiceState,
          onNextVitalChakra = { viewModel.skipToNextVitalChakra() },
          onPause = { viewModel.pauseTherapySession() },
          onResume = { viewModel.resumeTherapySession() },
          onExit = {
            viewModel.stopTherapySession()
            navController.popBackStack()
          },
        )
      }

      composable(TutaKillaRoutes.THERAPIST_ASSISTANT) {
        TherapistAssistantScreen(
          state = assistantState,
          onSendMessage = { viewModel.sendAssistantMessage(it) },
          onApplyProtocol = { protocol ->
            viewModel.refreshLicenseStatus()
            if (!viewModel.licenseStatus.value.canUseSessions) {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            } else {
              val destRoute =
                when (viewModel.applyRecommendedProtocol(protocol)) {
                  RecommendedProgramType.CHAKRA -> TutaKillaRoutes.CHAKRA_CONFIG
                  RecommendedProgramType.VITAL_HARMONY -> TutaKillaRoutes.VITAL_HARMONY
                  RecommendedProgramType.TUTA_KILLA -> TutaKillaRoutes.SESSION_SELECT
                }
              navController.navigate(destRoute) {
                popUpTo(TutaKillaRoutes.THERAPIST_ASSISTANT) { inclusive = true }
                launchSingleTop = true
              }
            }
          },
          onRecordSuggestedMantra = { protocol ->
            if (viewModel.prepareAiSuggestedMantraForRecording(protocol)) {
              navController.navigate(TutaKillaRoutes.MANTRA_STUDIO)
            } else {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            }
          },
          onResetChat = { viewModel.resetAssistantChat() },
          onBack = { navController.popBackStack() },
        )
      }

      composable(TutaKillaRoutes.QUICK_TREATMENTS) {
        QuickTreatmentsScreen(
          onStartQuickTreatment = { treatment ->
            viewModel.refreshLicenseStatus()
            if (!viewModel.licenseStatus.value.canUseSessions) {
              initialLicensePlan = LicensePlan.PRO
              navController.navigate(TutaKillaRoutes.LICENSE)
            } else {
              val destRoute =
                when (viewModel.applyQuickTreatment(treatment)) {
                  RecommendedProgramType.CHAKRA -> TutaKillaRoutes.CHAKRA_CONFIG
                  RecommendedProgramType.VITAL_HARMONY -> TutaKillaRoutes.VITAL_HARMONY
                  RecommendedProgramType.TUTA_KILLA -> TutaKillaRoutes.SESSION_SELECT
                }
              navController.navigate(destRoute)
            }
          },
          onBackToPortada = {
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          },
        )
      }

      composable(TutaKillaRoutes.PATIENT_PLAN_GENERATOR) {
        PatientPlanGeneratorScreen(
          draftSeed = draftPrescription,
          selectedSource = selectedPrescriptionSource,
          deviceCode = licenseStatus.deviceCode,
          packSummary = therapistPackSummary,
          packFeedback = packRechargeFeedback,
          latestIssuedCode = latestIssuedCode,
          latestIssuedRecord = latestIssuedRecord,
          onLoadQuickTreatmentIntoDraft = { qt -> viewModel.loadQuickTreatmentIntoPrescriptionDraft(qt) },
          onOpenVitalHarmonyTab = {
            viewModel.clearPackRechargeFeedback()
            viewModel.clearIssuedPrescriptionModal()
            viewModel.refreshMantraAudioStatus()
            navController.navigate(TutaKillaRoutes.VITAL_HARMONY)
          },
          onOpenChakrasTab = {
            viewModel.clearPackRechargeFeedback()
            viewModel.clearIssuedPrescriptionModal()
            viewModel.refreshMantraAudioStatus()
            navController.navigate(TutaKillaRoutes.CHAKRA_EXPLORER)
          },
          onOpenTutaKillaTab = {
            viewModel.clearPackRechargeFeedback()
            viewModel.clearIssuedPrescriptionModal()
            navController.navigate(TutaKillaRoutes.TUTA_KILLA_HUB)
          },
          onGeneratePlan = { draft -> viewModel.issuePatientPrescription(draft) },
          onSaveTherapistProfile = { name, whatsapp -> viewModel.saveTherapistProfile(name, whatsapp) },
          onRedeemPackCode = { code -> viewModel.redeemPackCode(code) },
          onClearPackFeedback = { viewModel.clearPackRechargeFeedback() },
          onSelectHistoryRecord = { record -> viewModel.selectIssuedHistoryRecord(record) },
          onClearIssuedModal = { viewModel.clearIssuedPrescriptionModal() },
          onBack = {
            viewModel.clearPackRechargeFeedback()
            viewModel.clearIssuedPrescriptionModal()
            navController.popBackStack()
          },
        )
      }

      composable(TutaKillaRoutes.PATIENT_MODE) {
        PatientModeScreen(
          activePlan = patientActivePlan,
          hasPatientVoice = patientVoiceReady,
          voiceStudioState = patientVoiceStudioState,
          activationFeedback = patientActivationFeedback,
          onActivatePrescriptionInput = { raw -> viewModel.activatePatientPrescriptionCode(raw) },
          onClearActivationFeedback = { viewModel.clearPatientActivationFeedback() },
          onStartPatientVoiceRecording = { viewModel.startPatientVoiceRecording() },
          onStopAndSavePatientVoice = { viewModel.stopAndSavePatientVoiceRecording() },
          onCancelPatientVoiceRecording = { viewModel.cancelPatientVoiceRecording() },
          onTogglePatientVoicePreview = { viewModel.togglePatientVoicePreview() },
          onMicPermissionResult = { granted, permanentlyDenied ->
            if (!granted) viewModel.showPatientMicPermissionHelp(permanentlyDenied)
          },
          onDismissMicPermissionHelp = { viewModel.dismissPatientMicPermissionHelp() },
          onStartPatientSession = {
            if (viewModel.startPatientPlanSession()) {
              navController.navigate(TutaKillaRoutes.ACTIVE_SESSION)
            }
          },
          onExitToTherapistMode = {
            viewModel.exitPatientModeToTherapist()
            navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
          },
        )
      }
    }

    // Discreet floating Back ("Retornar atrás") button across all sub-screens
    // (hidden only on the root Portada screen and during full-screen active light+sound therapy)
    val showFloatingBackButton =
      currentRoute != null &&
        currentRoute !in
          setOf(
            TutaKillaRoutes.PORTADA,
            TutaKillaRoutes.ACTIVE_SESSION,
          )
    val floatingBackBottomPadding =
      if (currentRoute == TutaKillaRoutes.THERAPIST_ASSISTANT) 86.dp else 16.dp

    AnimatedVisibility(
      visible = showFloatingBackButton,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(end = 16.dp, bottom = floatingBackBottomPadding),
    ) {
      Surface(
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable {
              viewModel.stopPreviewPlayback()
              viewModel.stopIntroVoice()
              when (currentRoute) {
                TutaKillaRoutes.PATIENT_MODE -> {
                  viewModel.exitPatientModeToTherapist()
                  navController.popBackStack(TutaKillaRoutes.PORTADA, inclusive = false)
                }
                TutaKillaRoutes.PATIENT_PLAN_GENERATOR -> {
                  viewModel.clearPackRechargeFeedback()
                  viewModel.clearIssuedPrescriptionModal()
                  navController.popBackStack()
                }
                else -> navController.popBackStack()
              }
            }
            .testTag("fab_retornar_atras"),
        shape = CircleShape,
        color = Color(0xFF1A2A48),
        border = BorderStroke(1.4.dp, MoonGoldWarm.copy(alpha = 0.85f)),
        shadowElevation = 8.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Retornar atrás",
            tint = MoonGold,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Retornar atrás",
            color = MoonGoldWarm,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Black,
          )
        }
      }
    }

    AnimatedVisibility(
      visible = userBanner != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
      userBanner?.let { msg ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = DeepNightCard.copy(alpha = 0.96f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.65f)),
          shadowElevation = 6.dp,
        ) {
          Text(
            text = msg,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
          )
        }
      }
    }
  }
}
