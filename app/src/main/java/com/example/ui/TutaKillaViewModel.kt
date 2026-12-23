package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AssistantChatMessage
import com.example.ai.GeminiApiException
import com.example.ai.MissingGeminiApiKeyException
import com.example.ai.RecommendedProgramType
import com.example.ai.RecommendedProtocol
import com.example.ai.TherapistAssistantEngine
import com.example.ai.TherapistAssistantUiState
import com.example.audio.AudioDspProcessor
import com.example.audio.AudioPlayerManager
import com.example.audio.BinauralEngine
import com.example.audio.IntroVoiceUiState
import com.example.audio.SessionIntroVoiceManager
import com.example.audio.VoiceRecorderManager
import com.example.data.AudioRepository
import com.example.licensing.ActivatePatientPlanResult
import com.example.licensing.ActivationResult
import com.example.licensing.IssuePrescriptionResult
import com.example.data.ClientRecordStore
import com.example.licensing.LicenseManager
import com.example.licensing.LicenseStatus
import com.example.licensing.PackRechargeResult
import com.example.licensing.PatientPrescriptionManager
import com.example.licensing.UpdateCheckResult
import com.example.licensing.UpdateChecker
import com.example.model.BinauralWavePreset
import com.example.model.ChakraAudioStyle
import com.example.model.ChakraCatalog
import com.example.model.ChakraFrequency
import com.example.model.ClientHistoryEntry
import com.example.model.ClientRecord
import com.example.model.PendingClinicSession
import com.example.model.DailyAffirmation
import com.example.model.GeneratedPrescriptionRecord
import com.example.model.IntroVoiceKey
import com.example.model.MantraCategory
import com.example.model.MantraItem
import com.example.model.PatientActivePlan
import com.example.model.PatientPrescription
import com.example.model.PatientPrescriptionCodec
import com.example.model.PlaybackMode
import com.example.model.PrescriptionSourceTab
import com.example.model.QuickTreatment
import com.example.model.SessionType
import com.example.model.Spatial8DSpeed
import com.example.model.TherapistPackSummary
import com.example.model.TherapyStage
import com.example.model.TreatmentAudioSlot
import com.example.model.TreatmentAudioStudioState
import com.example.model.TutaKillaAffirmations
import com.example.model.VitalJourneyMode
import java.io.File
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AudioKind {
  VOICE,
  MUSIC,
}

enum class StudioPhase {
  READY,
  PERMISSION_NEEDED,
  RECORDING,
  SAVED,
}

data class PreviewPlaybackState(
  val playingDayIndex: Int? = null,
  val playingMantraId: String? = null,
  val playingKind: AudioKind? = null,
  val progress: Float = 0f,
)

data class RecordingStudioState(
  val isVisible: Boolean = false,
  val dayIndex: Int = 0,
  val phase: StudioPhase = StudioPhase.READY,
  val isPermissionPermanentlyDenied: Boolean = false,
  val elapsedMs: Long = 0L,
  val amplitudes: List<Float> = List(28) { 0.08f },
  val isPlayingPreview: Boolean = false,
  val previewProgress: Float = 0f,
  val hasExistingRecording: Boolean = false,
  val errorMessage: String? = null,
  val statusMessage: String? = null,
)

data class MantraStudioState(
  val mantraId: String = ChakraCatalog.chakraMantras.first().id,
  val phase: StudioPhase = StudioPhase.READY,
  val isPermissionPermanentlyDenied: Boolean = false,
  val elapsedMs: Long = 0L,
  val amplitudes: List<Float> = List(28) { 0.08f },
  val isPlayingPreview: Boolean = false,
  val previewProgress: Float = 0f,
  val hasExistingVoice: Boolean = false,
  val hasExistingMusic: Boolean = false,
  val errorMessage: String? = null,
  val statusMessage: String? = null,
)

data class ChakraSessionConfig(
  val frequency: ChakraFrequency = ChakraCatalog.sevenChakras[2], // 528 Hz default
  val audioStyle: ChakraAudioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
  val binauralPreset: BinauralWavePreset = BinauralWavePreset.THETA,
  val spatial8DSpeed: Spatial8DSpeed = Spatial8DSpeed.MEDIUM,
  val durationMinutes: Int = 15,
  val voiceRepeatSeconds: Int = 30,
  val selectedMantraId: String = ChakraCatalog.defaultMantraFor(ChakraCatalog.sevenChakras[2]).id,
)

data class VitalHarmonyConfig(
  val journeyMode: VitalJourneyMode = VitalJourneyMode.SEVEN_CHAKRAS_ASC,
  val minutesPerChakra: Int = 2,
  val audioStyle: ChakraAudioStyle = ChakraAudioStyle.SOLFEGGIO_8D,
  val binauralPreset: BinauralWavePreset = BinauralWavePreset.THETA,
  val spatial8DSpeed: Spatial8DSpeed = Spatial8DSpeed.MEDIUM,
)

data class TherapySessionState(
  val isActive: Boolean = false,
  val isPaused: Boolean = false,
  val isTestMode: Boolean = false,
  val isChakraSession: Boolean = false,
  val isVitalHarmonySession: Boolean = false,
  val vitalJourneyMode: VitalJourneyMode = VitalJourneyMode.SEVEN_CHAKRAS_ASC,
  val vitalSequence: List<ChakraFrequency> = emptyList(),
  val vitalCurrentIndex: Int = 0,
  val vitalStageRemainingSeconds: Int = 0,
  val vitalStageDurationSeconds: Int = 120,
  val sessionType: SessionType = SessionType.SUENIO,
  val chakraFrequency: ChakraFrequency? = null,
  val chakraAudioStyle: ChakraAudioStyle = ChakraAudioStyle.PURE_SOLFEGGIO,
  val binauralPreset: BinauralWavePreset = BinauralWavePreset.THETA,
  val spatial8DSpeed: Spatial8DSpeed = Spatial8DSpeed.MEDIUM,
  val spatial8DAngleRad: Float = 0f,
  val activeMantra: MantraItem? = null,
  val voiceRepeatSeconds: Int = 45,
  val mode: PlaybackMode = PlaybackMode.SCREEN_ONLY,
  val totalSeconds: Int = 1800,
  val remainingSeconds: Int = 1800,
  val hzActual: Double = 14.0,
  val leftFreqHz: Double = 200.0,
  val rightFreqHz: Double = 214.0,
  val phaseName: String = "BETA - Despierto",
  val colorLabel: String = "BETA - 14.0 Hz",
  val rgbLabel: String = "RGB 255,248,214",
  val backgroundColor: Color = Color(0xFFFFF8D6),
  val isDarkText: Boolean = true,
  val todayAffirmation: DailyAffirmation = TutaKillaAffirmations.forToday(SessionType.SUENIO),
  val stage: TherapyStage = TherapyStage.PROGRAM,
  val lightMultiplier: Float = 1.0f,
  val isPatientPlanSession: Boolean = false,
  val patientPlanDoseLabel: String? = null,
)

class TutaKillaViewModel(application: Application) : AndroidViewModel(application) {

  private val prefs =
    application.getSharedPreferences("inti_chakras_prefs", android.content.Context.MODE_PRIVATE)

  private val repository = AudioRepository(application)
  private val licenseManager = LicenseManager(application)
  private val recorder = VoiceRecorderManager(application)
  private val previewPlayer = AudioPlayerManager()
  private val sessionExtraPlayer = AudioPlayerManager()
  private val binauralEngine = BinauralEngine()
  private val introVoiceManager = SessionIntroVoiceManager(application)
  private val assistantEngine = TherapistAssistantEngine(application)
  private val patientPrescriptionManager = PatientPrescriptionManager(application)
  private val clientRecordStore = ClientRecordStore(application)

  private val _licenseStatus = MutableStateFlow(licenseManager.currentStatus())
  val licenseStatus: StateFlow<LicenseStatus> = _licenseStatus.asStateFlow()

  private val _activationFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
  val activationFeedback: StateFlow<Pair<Boolean, String>?> = _activationFeedback.asStateFlow()

  private val _updateResult = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
  val updateResult: StateFlow<UpdateCheckResult> = _updateResult.asStateFlow()

  private val _qrTestUrl =
    MutableStateFlow(
      prefs.getString("qr_test_url", null)
        ?.takeIf { it.isNotBlank() && !it.contains("TutaKilla.apk", ignoreCase = true) }
        ?: UpdateChecker.FALLBACK_APK_URL
    )
  val qrTestUrl: StateFlow<String> = _qrTestUrl.asStateFlow()

  // --- Classic Tuta Killa State ---
  private val _activeSession = MutableStateFlow(SessionType.SUENIO)
  val activeSession: StateFlow<SessionType> = _activeSession.asStateFlow()

  private val _voiceDays = MutableStateFlow(repository.getVoiceStatusForWeek(SessionType.SUENIO))
  val voiceDays: StateFlow<List<Boolean>> = _voiceDays.asStateFlow()

  private val _musicDays = MutableStateFlow(repository.getMusicStatusForWeek(SessionType.SUENIO))
  val musicDays: StateFlow<List<Boolean>> = _musicDays.asStateFlow()

  // --- Inti Chakras & Mantras State ---
  private val _customMantras = MutableStateFlow(repository.loadCustomMantras())
  val customMantras: StateFlow<List<MantraItem>> = _customMantras.asStateFlow()

  private val _mantraVoiceSet = MutableStateFlow<Set<String>>(emptySet())
  val mantraVoiceSet: StateFlow<Set<String>> = _mantraVoiceSet.asStateFlow()

  private val _mantraMusicSet = MutableStateFlow<Set<String>>(emptySet())
  val mantraMusicSet: StateFlow<Set<String>> = _mantraMusicSet.asStateFlow()

  private val _chakraConfig = MutableStateFlow(ChakraSessionConfig())
  val chakraConfig: StateFlow<ChakraSessionConfig> = _chakraConfig.asStateFlow()

  private val _vitalConfig = MutableStateFlow(VitalHarmonyConfig())
  val vitalConfig: StateFlow<VitalHarmonyConfig> = _vitalConfig.asStateFlow()

  private val _introVoiceEnabled =
    MutableStateFlow(prefs.getBoolean("intro_voice_enabled", true))
  val introVoiceEnabled: StateFlow<Boolean> = _introVoiceEnabled.asStateFlow()

  private val _introVoiceState = MutableStateFlow<IntroVoiceUiState>(IntroVoiceUiState.Idle)
  val introVoiceState: StateFlow<IntroVoiceUiState> = _introVoiceState.asStateFlow()

  private val _hasCustomIntroAudio = MutableStateFlow(introVoiceManager.hasCustomIntroAudio())
  val hasCustomIntroAudio: StateFlow<Boolean> = _hasCustomIntroAudio.asStateFlow()

  private val _mantraStudioState = MutableStateFlow(MantraStudioState())
  val mantraStudioState: StateFlow<MantraStudioState> = _mantraStudioState.asStateFlow()

  private val _treatmentAudioState = MutableStateFlow(TreatmentAudioStudioState())
  val treatmentAudioState: StateFlow<TreatmentAudioStudioState> = _treatmentAudioState.asStateFlow()

  // --- Shared Audio Preview, Recording Studio & Active Session State ---
  private val _previewState = MutableStateFlow(PreviewPlaybackState())
  val previewState: StateFlow<PreviewPlaybackState> = _previewState.asStateFlow()

  private val _studioState = MutableStateFlow(RecordingStudioState())
  val studioState: StateFlow<RecordingStudioState> = _studioState.asStateFlow()

  private val _therapyState = MutableStateFlow(TherapySessionState())
  val therapyState: StateFlow<TherapySessionState> = _therapyState.asStateFlow()

  private val _userBanner = MutableStateFlow<String?>(null)
  val userBanner: StateFlow<String?> = _userBanner.asStateFlow()

  private val _assistantState = MutableStateFlow(TherapistAssistantUiState())
  val assistantState: StateFlow<TherapistAssistantUiState> = _assistantState.asStateFlow()

  private val _therapistPackSummary =
    MutableStateFlow(
      patientPrescriptionManager.currentTherapistSummary(_licenseStatus.value.canUseAiAssistant)
    )
  val therapistPackSummary: StateFlow<TherapistPackSummary> = _therapistPackSummary.asStateFlow()

  private val _packRechargeFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
  val packRechargeFeedback: StateFlow<Pair<Boolean, String>?> = _packRechargeFeedback.asStateFlow()

  private val _draftPrescription =
    MutableStateFlow(
      PatientPrescription(
        rxId = "DRAFT",
        patientName = "",
        therapistName = _therapistPackSummary.value.therapistName,
        therapistWhatsapp = _therapistPackSummary.value.therapistWhatsapp,
        title = "Armonización 528 Hz • Plexo Solar",
        programType = RecommendedProgramType.CHAKRA,
        frequencyId = "chakra_528",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
        binauralPreset = BinauralWavePreset.THETA,
        durationMinutes = 15,
        mantraTitle = "Mantra Plexo Solar",
        mantraText = ChakraCatalog.defaultMantraFor(ChakraCatalog.sevenChakras[2]).text,
        guidanceNote = "Aplicar 1 vez al día en calma con audífonos.",
        totalDoses = 5,
        validDays = 0,
      )
    )
  val draftPrescription: StateFlow<PatientPrescription> = _draftPrescription.asStateFlow()

  private val _selectedPrescriptionSource = MutableStateFlow<PrescriptionSourceTab?>(null)
  val selectedPrescriptionSource: StateFlow<PrescriptionSourceTab?> =
    _selectedPrescriptionSource.asStateFlow()

  private val _latestIssuedCode = MutableStateFlow<String?>(null)
  val latestIssuedCode: StateFlow<String?> = _latestIssuedCode.asStateFlow()

  private val _latestIssuedRecord = MutableStateFlow<GeneratedPrescriptionRecord?>(null)
  val latestIssuedRecord: StateFlow<GeneratedPrescriptionRecord?> = _latestIssuedRecord.asStateFlow()

  private val _latestIssuedClientPhone = MutableStateFlow("")
  val latestIssuedClientPhone: StateFlow<String> = _latestIssuedClientPhone.asStateFlow()

  private val _latestIssuedClientSafetyNote = MutableStateFlow("")
  val latestIssuedClientSafetyNote: StateFlow<String> = _latestIssuedClientSafetyNote.asStateFlow()

  private val _clients = MutableStateFlow(clientRecordStore.loadAll())
  val clients: StateFlow<List<ClientRecord>> = _clients.asStateFlow()

  private val _selectedClientForPlan = MutableStateFlow<ClientRecord?>(null)
  val selectedClientForPlan: StateFlow<ClientRecord?> = _selectedClientForPlan.asStateFlow()

  private val _pendingClinicSession = MutableStateFlow<PendingClinicSession?>(null)
  val pendingClinicSession: StateFlow<PendingClinicSession?> = _pendingClinicSession.asStateFlow()

  private val _patientActivePlan = MutableStateFlow(patientPrescriptionManager.currentPatientPlan())
  val patientActivePlan: StateFlow<PatientActivePlan?> = _patientActivePlan.asStateFlow()

  private val _patientActivationFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
  val patientActivationFeedback: StateFlow<Pair<Boolean, String>?> = _patientActivationFeedback.asStateFlow()

  private val _patientVoiceReady =
    MutableStateFlow(
      patientPrescriptionManager.currentPatientPlan()?.let {
        repository.hasMantraVoice(it.prescription.voiceStorageKey)
      } ?: false
    )
  val patientVoiceReady: StateFlow<Boolean> = _patientVoiceReady.asStateFlow()

  private val _patientVoiceStudioState = MutableStateFlow(MantraStudioState())
  val patientVoiceStudioState: StateFlow<MantraStudioState> = _patientVoiceStudioState.asStateFlow()

  private val _isPatientModePreferred =
    MutableStateFlow(patientPrescriptionManager.isPatientModePreferred())
  val isPatientModePreferred: StateFlow<Boolean> = _isPatientModePreferred.asStateFlow()

  private var assistantJob: Job? = null

  private var recordingTickerJob: Job? = null
  private var previewTickerJob: Job? = null
  private var therapyFlickerJob: Job? = null
  private var therapySecondsJob: Job? = null
  private var voiceRepeatJob: Job? = null
  private var quickToneJob: Job? = null
  private var introVoiceJob: Job? = null
  private var sessionOrchestratorJob: Job? = null

  private var therapyStartMs: Long = 0L
  private var therapyPhaseAccum: Double = 0.0
  private var therapyLastFrameMs: Long = 0L
  private var smoothBaseR: Double = 255.0
  private var smoothBaseG: Double = 216.0
  private var smoothBaseB: Double = 53.0
  private var activeSessionIsPatientPlan: Boolean = false

  init {
    refreshMantraAudioStatus()
    refreshTreatmentAudioStatus()
    refreshTherapistPackSummary()
    refreshPatientPlanState()
  }

  fun allMantras(): List<MantraItem> =
    ChakraCatalog.chakraMantras + ChakraCatalog.sacredMantras + _customMantras.value

  fun findMantraById(id: String): MantraItem =
    allMantras().firstOrNull { it.id == id } ?: ChakraCatalog.chakraMantras.first()

  fun refreshMantraAudioStatus() {
    val all = allMantras()
    _mantraVoiceSet.value = all.filter { repository.hasMantraVoice(it.id) }.map { it.id }.toSet()
    _mantraMusicSet.value = all.filter { repository.hasMantraMusic(it.id) }.map { it.id }.toSet()
  }

  // --- Treatment Welcome (Inicio) & Closing (Cierre) Solo Audio Studio ---

  fun refreshTreatmentAudioStatus() {
    viewModelScope.launch {
      val hasWelcome = repository.hasWelcomeAudio()
      val hasClosing = repository.hasClosingAudio()
      val (welcomeMs, closingMs) =
        withContext(Dispatchers.IO) {
          val w = if (hasWelcome) AudioPlayerManager.getAudioDurationMs(repository.welcomeAudioFile()) else 0L
          val c = if (hasClosing) AudioPlayerManager.getAudioDurationMs(repository.closingAudioFile()) else 0L
          w to c
        }
      _treatmentAudioState.update {
        it.copy(
          hasWelcomeAudio = hasWelcome,
          hasClosingAudio = hasClosing,
          welcomeDurationMs = welcomeMs,
          closingDurationMs = closingMs,
        )
      }
    }
  }

  fun startTreatmentAudioRecording(slot: TreatmentAudioSlot) {
    stopPreviewPlayback()
    stopIntroVoice()
    stopQuickTonePreview()
    val tempFile = repository.tempVoiceFile()
    val result = recorder.startRecording(tempFile)
    if (result.isFailure) {
      _treatmentAudioState.update {
        it.copy(
          recordingSlot = null,
          errorMessage = "No se pudo activar el micrófono. Intenta de nuevo o sube un audio.",
          statusMessage = null,
        )
      }
      return
    }

    val startMs = System.currentTimeMillis()
    _treatmentAudioState.update {
      it.copy(
        recordingSlot = slot,
        elapsedMs = 0L,
        amplitudes = List(28) { 0.08f },
        permissionNeededSlot = null,
        errorMessage = null,
        statusMessage = null,
      )
    }

    recordingTickerJob?.cancel()
    recordingTickerJob =
      viewModelScope.launch {
        while (isActive && _treatmentAudioState.value.recordingSlot == slot) {
          val amp = recorder.getNormalizedAmplitude()
          val elapsed = System.currentTimeMillis() - startMs
          _treatmentAudioState.update { state ->
            state.copy(elapsedMs = elapsed, amplitudes = state.amplitudes.drop(1) + amp)
          }
          delay(65L)
        }
      }
  }

  fun stopAndSaveTreatmentAudioRecording() {
    val slot = _treatmentAudioState.value.recordingSlot ?: return
    recordingTickerJob?.cancel()
    recordingTickerJob = null

    _treatmentAudioState.update {
      it.copy(recordingSlot = null, isProcessingSlot = slot, errorMessage = null)
    }

    viewModelScope.launch {
      val stopRes = withContext(Dispatchers.IO) { recorder.stopRecording() }
      if (stopRes.isFailure) {
        repository.discardTempRecording()
        _treatmentAudioState.update {
          it.copy(
            isProcessingSlot = null,
            errorMessage = "La grabación fue muy corta. Intenta hablar al menos 1 segundo.",
          )
        }
        return@launch
      }

      val isWelcome = slot == TreatmentAudioSlot.WELCOME
      val commitRes = withContext(Dispatchers.IO) { repository.commitTempTreatmentAudio(isWelcome) }
      commitRes
        .onSuccess { savedFile ->
          val durMs =
            recorder.lastTrimResult?.finalDurationMs
              ?: withContext(Dispatchers.IO) { AudioPlayerManager.getAudioDurationMs(savedFile) }
          val secsText = "%.1f".format(durMs / 1000.0)
          refreshTreatmentAudioStatus()
          val label = if (isWelcome) "Inicio" else "Cierre"
          _treatmentAudioState.update {
            it.copy(
              isProcessingSlot = null,
              errorMessage = null,
              statusMessage = "✅ Audio de $label recortado, nivelado y con fade-in/out • $secsText s",
            )
          }
          _userBanner.value = "✅ Audio de $label guardado y nivelado ($secsText s)"
        }
        .onFailure { err ->
          repository.discardTempRecording()
          _treatmentAudioState.update {
            it.copy(
              isProcessingSlot = null,
              errorMessage = err.message ?: "No se pudo guardar la grabación.",
            )
          }
        }
    }
  }

  fun cancelTreatmentAudioRecording() {
    if (_treatmentAudioState.value.recordingSlot == null) return
    recordingTickerJob?.cancel()
    recordingTickerJob = null
    recorder.stopAndRelease()
    repository.discardTempRecording()
    _treatmentAudioState.update {
      it.copy(recordingSlot = null, elapsedMs = 0L, errorMessage = null)
    }
  }

  fun importTreatmentAudio(slot: TreatmentAudioSlot, uri: Uri) {
    stopPreviewPlayback()
    stopIntroVoice()
    val isWelcome = slot == TreatmentAudioSlot.WELCOME
    _treatmentAudioState.update {
      it.copy(isProcessingSlot = slot, errorMessage = null, statusMessage = null)
    }
    viewModelScope.launch {
      repository
        .importTreatmentAudioFromUri(isWelcome = isWelcome, uri = uri)
        .onSuccess { savedFile ->
          val durMs = withContext(Dispatchers.IO) { AudioPlayerManager.getAudioDurationMs(savedFile) }
          val secsText = "%.1f".format(durMs / 1000.0)
          refreshTreatmentAudioStatus()
          val label = if (isWelcome) "Inicio" else "Cierre"
          _treatmentAudioState.update {
            it.copy(
              isProcessingSlot = null,
              errorMessage = null,
              statusMessage = "✅ Audio de $label subido y recortado (> -40 dB) • $secsText s",
            )
          }
          _userBanner.value = "✅ Audio de $label listo ($secsText s)"
        }
        .onFailure { err ->
          val msg = err.message ?: "No se pudo importar el audio."
          _treatmentAudioState.update { it.copy(isProcessingSlot = null, errorMessage = msg) }
          _userBanner.value = msg
        }
    }
  }

  fun toggleTreatmentAudioPreview(slot: TreatmentAudioSlot) {
    if (_treatmentAudioState.value.previewSlot == slot) {
      stopPreviewPlayback()
      return
    }
    stopPreviewPlayback()
    stopIntroVoice()
    val file = repository.treatmentAudioFile(slot == TreatmentAudioSlot.WELCOME)
    if (!file.exists() || file.length() <= 44L) return

    _treatmentAudioState.update {
      it.copy(previewSlot = slot, previewProgress = 0f, errorMessage = null)
    }
    previewTickerJob =
      viewModelScope.launch {
        withContext(Dispatchers.IO) { AudioDspProcessor.boostExistingVoiceIfQuiet(file) }
        if (!isActive || _treatmentAudioState.value.previewSlot != slot) return@launch
        previewPlayer.playFile(
          file = file,
          volume = 1.0f,
          looping = false,
          onCompletion = {
            previewTickerJob?.cancel()
            _treatmentAudioState.update { it.copy(previewSlot = null, previewProgress = 0f) }
          },
          onError = { err ->
            previewTickerJob?.cancel()
            _treatmentAudioState.update {
              it.copy(previewSlot = null, previewProgress = 0f, errorMessage = err)
            }
          },
        )
        while (isActive && _treatmentAudioState.value.previewSlot == slot) {
          _treatmentAudioState.update { it.copy(previewProgress = previewPlayer.progressFraction()) }
          delay(100L)
        }
      }
  }

  fun deleteTreatmentAudio(slot: TreatmentAudioSlot) {
    stopPreviewPlayback()
    val isWelcome = slot == TreatmentAudioSlot.WELCOME
    repository.deleteTreatmentAudio(isWelcome)
    refreshTreatmentAudioStatus()
    val label = if (isWelcome) "Inicio" else "Cierre"
    _treatmentAudioState.update {
      it.copy(
        statusMessage = "Audio de $label eliminado.",
        errorMessage = null,
      )
    }
    _userBanner.value = "Audio de $label eliminado."
  }

  fun showTreatmentMicPermissionHelp(slot: TreatmentAudioSlot, permanentlyDenied: Boolean) {
    _treatmentAudioState.update {
      it.copy(
        permissionNeededSlot = slot,
        isPermissionPermanentlyDenied = permanentlyDenied,
      )
    }
  }

  fun dismissTreatmentMicPermissionHelp() {
    _treatmentAudioState.update {
      it.copy(permissionNeededSlot = null, isPermissionPermanentlyDenied = false)
    }
  }

  fun stopTreatmentStudioIfActive() {
    if (_treatmentAudioState.value.recordingSlot != null) {
      cancelTreatmentAudioRecording()
    }
    if (_treatmentAudioState.value.previewSlot != null) {
      stopPreviewPlayback()
    }
  }

  fun updateQrTestUrl(url: String) {
    _qrTestUrl.value = url
    prefs.edit().putString("qr_test_url", url).apply()
  }

  fun clearBanner() {
    _userBanner.value = null
  }

  fun refreshLicenseStatus() {
    val status = licenseManager.currentStatus()
    _licenseStatus.value = status
    _therapistPackSummary.value =
      patientPrescriptionManager.currentTherapistSummary(status.canUseAiAssistant)
  }

  fun activateLicenseCode(rawCode: String) {
    when (val res = licenseManager.activateCode(rawCode)) {
      is ActivationResult.Activated -> {
        _licenseStatus.value = res.status
        _therapistPackSummary.value =
          patientPrescriptionManager.currentTherapistSummary(res.status.canUseAiAssistant)
        _activationFeedback.value = true to res.message
      }
      is ActivationResult.Rejected -> {
        _activationFeedback.value = false to res.message
      }
    }
  }

  fun clearActivationFeedback() {
    _activationFeedback.value = null
  }

  fun checkForUpdates() {
    if (_updateResult.value is UpdateCheckResult.Checking) return
    _updateResult.value = UpdateCheckResult.Checking
    viewModelScope.launch {
      _updateResult.value = UpdateChecker.checkForUpdates()
    }
  }

  // --- Chakra / Solfeggio Selection & Config ---

  fun selectChakraFrequency(freq: ChakraFrequency) {
    stopPreviewPlayback()
    refreshMantraAudioStatus()
    val defaultMantra = ChakraCatalog.defaultMantraFor(freq)
    _chakraConfig.update {
      it.copy(
        frequency = freq,
        selectedMantraId = defaultMantra.id,
      )
    }
  }

  fun updateChakraAudioStyle(style: ChakraAudioStyle) {
    _chakraConfig.update { it.copy(audioStyle = style) }
  }

  fun updateChakraBinauralPreset(preset: BinauralWavePreset) {
    _chakraConfig.update { it.copy(binauralPreset = preset) }
  }

  fun updateChakra8DSpeed(speed: Spatial8DSpeed) {
    _chakraConfig.update { it.copy(spatial8DSpeed = speed) }
  }

  fun updateVitalJourneyMode(mode: VitalJourneyMode) {
    _vitalConfig.update { it.copy(journeyMode = mode) }
  }

  fun updateVitalMinutesPerChakra(minutes: Int) {
    _vitalConfig.update { it.copy(minutesPerChakra = minutes.coerceIn(1, 10)) }
  }

  fun updateVitalAudioStyle(style: ChakraAudioStyle) {
    _vitalConfig.update { it.copy(audioStyle = style) }
  }

  fun updateVitalBinauralPreset(preset: BinauralWavePreset) {
    _vitalConfig.update { it.copy(binauralPreset = preset) }
  }

  fun updateVital8DSpeed(speed: Spatial8DSpeed) {
    _vitalConfig.update { it.copy(spatial8DSpeed = speed) }
  }

  fun toggleIntroVoice(enabled: Boolean) {
    _introVoiceEnabled.value = enabled
    prefs.edit().putBoolean("intro_voice_enabled", enabled).apply()
    if (!enabled) {
      stopIntroVoice()
    }
  }

  fun importCustomIntroAudio(uri: Uri) {
    stopIntroVoice()
    viewModelScope.launch {
      introVoiceManager
        .importCustomIntroAudio(uri)
        .onSuccess {
          _hasCustomIntroAudio.value = true
          _introVoiceState.value = IntroVoiceUiState.Idle
          _userBanner.value = "✅ Audio propio de voz guía cargado"
        }
        .onFailure { err ->
          _userBanner.value = err.message ?: "No se pudo cargar el audio de voz guía"
        }
    }
  }

  fun deleteCustomIntroAudio() {
    introVoiceManager.deleteCustomIntroAudio()
    _hasCustomIntroAudio.value = false
    _introVoiceState.value = IntroVoiceUiState.Idle
    _userBanner.value = "Audio propio eliminado • Se usará voz guía automática"
  }

  fun previewIntroVoice(key: IntroVoiceKey) {
    if (_introVoiceState.value is IntroVoiceUiState.Speaking ||
      _introVoiceState.value is IntroVoiceUiState.Preparing
    ) {
      stopIntroVoice()
      return
    }
    stopPreviewPlayback()
    stopQuickTonePreview()
    introVoiceJob?.cancel()
    introVoiceJob =
      viewModelScope.launch {
        _introVoiceState.value = IntroVoiceUiState.Preparing
        val result = introVoiceManager.prepareIntroVoice(key)
        result
          .onSuccess { prepared ->
            introVoiceManager.playPrepared(
              prepared = prepared,
              volume = 0.96f,
              onStarted = { label ->
                _introVoiceState.value = IntroVoiceUiState.Speaking(label)
              },
              onCompleted = { _introVoiceState.value = IntroVoiceUiState.Idle },
              onError = { err -> _introVoiceState.value = IntroVoiceUiState.Error(err) },
            )
          }
          .onFailure { err ->
            val msg = err.message ?: "No se pudo generar la voz guía."
            _introVoiceState.value = IntroVoiceUiState.Error(msg)
            _userBanner.value = msg
          }
      }
  }

  fun stopIntroVoice() {
    introVoiceJob?.cancel()
    introVoiceJob = null
    introVoiceManager.stop()
    binauralEngine.setDucked(false)
    _introVoiceState.value = IntroVoiceUiState.Idle
  }

  private fun launchSessionIntroVoice(
    key: IntroVoiceKey,
    onFinished: () -> Unit = {},
  ) {
    introVoiceJob?.cancel()
    introVoiceManager.stop()
    if (!_introVoiceEnabled.value) {
      binauralEngine.setDucked(false)
      _introVoiceState.value = IntroVoiceUiState.Idle
      onFinished()
      return
    }

    binauralEngine.setDucked(true)
    introVoiceJob =
      viewModelScope.launch {
        _introVoiceState.value = IntroVoiceUiState.Preparing
        val result = introVoiceManager.prepareIntroVoice(key)
        if (!_therapyState.value.isActive) {
          binauralEngine.setDucked(false)
          _introVoiceState.value = IntroVoiceUiState.Idle
          return@launch
        }
        result
          .onSuccess { prepared ->
            introVoiceManager.playPrepared(
              prepared = prepared,
              volume = 0.96f,
              onStarted = { label ->
                _introVoiceState.value = IntroVoiceUiState.Speaking(label)
              },
              onCompleted = {
                binauralEngine.setDucked(false)
                _introVoiceState.value = IntroVoiceUiState.Idle
                onFinished()
              },
              onError = { err ->
                binauralEngine.setDucked(false)
                _introVoiceState.value = IntroVoiceUiState.Error(err)
                onFinished()
              },
            )
            if (_therapyState.value.isPaused) {
              introVoiceManager.pause()
            }
          }
          .onFailure { err ->
            binauralEngine.setDucked(false)
            val msg = err.message ?: "Voz guía no disponible en este momento."
            _introVoiceState.value = IntroVoiceUiState.Error(msg)
            onFinished()
          }
      }
  }

  fun updateChakraDuration(minutes: Int) {
    _chakraConfig.update { it.copy(durationMinutes = minutes.coerceIn(5, 60)) }
  }

  fun updateChakraVoiceRepeatSeconds(seconds: Int) {
    _chakraConfig.update { it.copy(voiceRepeatSeconds = seconds.coerceIn(15, 90)) }
  }

  fun selectMantraForChakraSession(mantraId: String) {
    stopPreviewPlayback()
    _chakraConfig.update { it.copy(selectedMantraId = mantraId) }
  }

  fun createCustomMantra(title: String, tag: String, text: String, meaning: String): MantraItem? {
    val cleanTitle = title.trim()
    val cleanText = text.trim()
    if (cleanTitle.isEmpty() || cleanText.isEmpty()) {
      _userBanner.value = "Escribe un título y la frase de tu mantra."
      return null
    }
    val item =
      MantraItem(
        id = "custom_${System.currentTimeMillis()}",
        title = cleanTitle,
        bijaOrTag = tag.trim().ifEmpty { "MI MANTRA" }.uppercase().take(16),
        text = cleanText,
        meaning = meaning.trim().ifEmpty { "Mantra personal creado por ti" },
        category = MantraCategory.CUSTOM,
        accentColor = Color(0xFFF5D36F),
      )
    val updated = listOf(item) + _customMantras.value
    _customMantras.value = updated
    repository.saveCustomMantras(updated)
    refreshMantraAudioStatus()
    _userBanner.value = "✅ Mantra \"$cleanTitle\" guardado."
    return item
  }

  fun deleteCustomMantra(mantraId: String) {
    stopPreviewPlayback()
    repository.deleteMantraVoice(mantraId)
    repository.deleteMantraMusic(mantraId)
    val updated = _customMantras.value.filterNot { it.id == mantraId }
    _customMantras.value = updated
    repository.saveCustomMantras(updated)
    refreshMantraAudioStatus()
    if (_chakraConfig.value.selectedMantraId == mantraId) {
      val fallback = ChakraCatalog.defaultMantraFor(_chakraConfig.value.frequency)
      _chakraConfig.update { it.copy(selectedMantraId = fallback.id) }
    }
    _userBanner.value = "Mantra eliminado."
  }

  // --- Mantra Recording Studio ---

  fun openMantraStudio(mantraId: String) {
    if (_mantraStudioState.value.phase == StudioPhase.RECORDING) {
      cancelMantraRecording()
    }
    stopPreviewPlayback()
    val hasVoice = repository.hasMantraVoice(mantraId)
    val hasMusic = repository.hasMantraMusic(mantraId)
    _mantraStudioState.value =
      MantraStudioState(
        mantraId = mantraId,
        phase = if (hasVoice) StudioPhase.SAVED else StudioPhase.READY,
        hasExistingVoice = hasVoice,
        hasExistingMusic = hasMusic,
        statusMessage = if (hasVoice) "Ya tienes tu voz grabada para este mantra" else null,
      )
  }

  fun closeMantraStudio() {
    if (_mantraStudioState.value.phase == StudioPhase.RECORDING) {
      cancelMantraRecording()
    }
    stopPreviewPlayback()
    _mantraStudioState.update { it.copy(isPlayingPreview = false, errorMessage = null) }
  }

  fun showMantraMicPermissionHelp(permanentlyDenied: Boolean) {
    _mantraStudioState.update {
      it.copy(
        phase = StudioPhase.PERMISSION_NEEDED,
        isPermissionPermanentlyDenied = permanentlyDenied,
        errorMessage = null,
      )
    }
  }

  fun dismissMantraPermissionHelp() {
    val id = _mantraStudioState.value.mantraId
    val exists = repository.hasMantraVoice(id)
    _mantraStudioState.update {
      it.copy(phase = if (exists) StudioPhase.SAVED else StudioPhase.READY, errorMessage = null)
    }
  }

  fun startMantraRecording() {
    stopPreviewPlayback()
    val tempFile = repository.tempVoiceFile()
    val result = recorder.startRecording(tempFile)
    if (result.isFailure) {
      _mantraStudioState.update {
        it.copy(
          phase = StudioPhase.READY,
          errorMessage = "No se pudo activar el micrófono. Puedes intentar de nuevo o subir un audio.",
        )
      }
      return
    }

    val startMs = System.currentTimeMillis()
    _mantraStudioState.update {
      it.copy(
        phase = StudioPhase.RECORDING,
        elapsedMs = 0L,
        amplitudes = List(28) { 0.08f },
        errorMessage = null,
        statusMessage = "Recita tu mantra con calma, te estamos grabando...",
      )
    }

    recordingTickerJob?.cancel()
    recordingTickerJob =
      viewModelScope.launch {
        while (isActive && _mantraStudioState.value.phase == StudioPhase.RECORDING) {
          val amp = recorder.getNormalizedAmplitude()
          val elapsed = System.currentTimeMillis() - startMs
          _mantraStudioState.update { state ->
            state.copy(elapsedMs = elapsed, amplitudes = state.amplitudes.drop(1) + amp)
          }
          delay(65L)
        }
      }
  }

  fun stopAndSaveMantraRecording() {
    if (_mantraStudioState.value.phase != StudioPhase.RECORDING) return
    recordingTickerJob?.cancel()
    recordingTickerJob = null

    val stopRes = recorder.stopRecording()
    val mantraId = _mantraStudioState.value.mantraId
    if (stopRes.isFailure) {
      repository.discardTempRecording()
      _mantraStudioState.update {
        it.copy(
          phase = if (repository.hasMantraVoice(mantraId)) StudioPhase.SAVED else StudioPhase.READY,
          errorMessage = "La grabación fue muy corta. Intenta recitar al menos 1 segundo.",
        )
      }
      return
    }

    repository
      .commitTempMantraRecording(mantraId)
      .onSuccess {
        refreshMantraAudioStatus()
        val trimSecs =
          recorder.lastTrimResult?.let { " • ${"%.1f".format(it.finalDurationMs / 1000.0)} s" } ?: ""
        _mantraStudioState.update {
          it.copy(
            phase = StudioPhase.SAVED,
            hasExistingVoice = true,
            errorMessage = null,
            statusMessage = "✅ ¡Listo! Voz guardada, nivelada y con fade-in/out$trimSecs",
          )
        }
      }
      .onFailure { err ->
        repository.discardTempRecording()
        _mantraStudioState.update {
          it.copy(
            phase = if (repository.hasMantraVoice(mantraId)) StudioPhase.SAVED else StudioPhase.READY,
            errorMessage = err.message ?: "No se pudo guardar la grabación.",
          )
        }
      }
  }

  fun cancelMantraRecording() {
    recordingTickerJob?.cancel()
    recordingTickerJob = null
    recorder.stopAndRelease()
    repository.discardTempRecording()
    val mantraId = _mantraStudioState.value.mantraId
    val exists = repository.hasMantraVoice(mantraId)
    _mantraStudioState.update {
      it.copy(phase = if (exists) StudioPhase.SAVED else StudioPhase.READY, elapsedMs = 0L)
    }
  }

  fun toggleMantraPreview(mantraId: String, kind: AudioKind) {
    val current = _previewState.value
    if (current.playingMantraId == mantraId && current.playingKind == kind) {
      stopPreviewPlayback()
      return
    }
    stopPreviewPlayback()
    val file =
      when (kind) {
        AudioKind.VOICE -> repository.mantraVoiceFile(mantraId)
        AudioKind.MUSIC -> {
          repository.availableMantraMusicFile(mantraId, allMantras().map { it.id })
            ?: repository.mantraMusicFile(mantraId)
        }
      }
    if (!file.exists() || file.length() <= 0L) return

    _previewState.value = PreviewPlaybackState(playingMantraId = mantraId, playingKind = kind, progress = 0f)
    if (_mantraStudioState.value.mantraId == mantraId && kind == AudioKind.VOICE) {
      _mantraStudioState.update { it.copy(isPlayingPreview = true, previewProgress = 0f) }
    }
    previewTickerJob =
      viewModelScope.launch {
        if (kind == AudioKind.VOICE) {
          withContext(Dispatchers.IO) { AudioDspProcessor.boostExistingVoiceIfQuiet(file) }
          if (!isActive || _previewState.value.playingMantraId != mantraId || _previewState.value.playingKind != kind) {
            return@launch
          }
        }
        previewPlayer.playFile(
          file = file,
          volume = if (kind == AudioKind.VOICE) 1.0f else 0.72f,
          looping = false,
          onCompletion = {
            previewTickerJob?.cancel()
            _previewState.value = PreviewPlaybackState()
            _mantraStudioState.update { it.copy(isPlayingPreview = false, previewProgress = 0f) }
          },
          onError = { err ->
            previewTickerJob?.cancel()
            _previewState.value = PreviewPlaybackState()
            _mantraStudioState.update { it.copy(isPlayingPreview = false, errorMessage = err) }
            _userBanner.value = err
          },
        )
        while (isActive && _previewState.value.playingMantraId == mantraId) {
          val prog = previewPlayer.progressFraction()
          _previewState.update { it.copy(progress = prog) }
          if (_mantraStudioState.value.mantraId == mantraId && kind == AudioKind.VOICE) {
            _mantraStudioState.update { it.copy(previewProgress = prog) }
          }
          delay(100L)
        }
      }
  }

  fun importAudioForMantra(mantraId: String, kind: AudioKind, uri: Uri) {
    stopPreviewPlayback()
    viewModelScope.launch {
      repository
        .importMantraAudioFromUri(mantraId, isVoice = (kind == AudioKind.VOICE), uri = uri)
        .onSuccess {
          refreshMantraAudioStatus()
          if (kind == AudioKind.VOICE) {
            _userBanner.value = "✅ Audio de voz guardado para tu mantra."
            if (_mantraStudioState.value.mantraId == mantraId) {
              _mantraStudioState.update {
                it.copy(
                  phase = StudioPhase.SAVED,
                  hasExistingVoice = true,
                  errorMessage = null,
                  statusMessage = "✅ Audio de voz guardado.",
                )
              }
            }
          } else {
            _userBanner.value = "🎵 Música/mantra guardado."
            if (_mantraStudioState.value.mantraId == mantraId) {
              _mantraStudioState.update { it.copy(hasExistingMusic = true, errorMessage = null) }
            }
          }
        }
        .onFailure { err ->
          val msg = err.message ?: "No se pudo importar el audio."
          _userBanner.value = msg
          _mantraStudioState.update { it.copy(errorMessage = msg) }
        }
    }
  }

  fun deleteAudioForMantra(mantraId: String, kind: AudioKind) {
    stopPreviewPlayback()
    when (kind) {
      AudioKind.VOICE -> repository.deleteMantraVoice(mantraId)
      AudioKind.MUSIC -> repository.deleteMantraMusic(mantraId)
    }
    refreshMantraAudioStatus()
    if (_mantraStudioState.value.mantraId == mantraId) {
      _mantraStudioState.update {
        if (kind == AudioKind.VOICE) {
          it.copy(
            phase = StudioPhase.READY,
            hasExistingVoice = false,
            statusMessage = "Voz borrada. Puedes volver a grabarla cuando quieras.",
          )
        } else {
          it.copy(hasExistingMusic = false)
        }
      }
    }
  }

  // --- Start Chakra / Solfeggio Synchronized Session ---

  fun startChakraSession(mode: PlaybackMode, isTestMode: Boolean = false): Boolean {
    stopPreviewPlayback()
    stopQuickTonePreview()
    val currentLicense = licenseManager.currentStatus()
    _licenseStatus.value = currentLicense
    if (!currentLicense.canUseSessions) {
      _userBanner.value = "Tu prueba de 7 días terminó. Activa un código para continuar."
      return false
    }
    if (mode == PlaybackMode.VOICE && !currentLicense.canUseVoice) {
      _userBanner.value = "Grabar y escuchar tu propia voz es parte del Plan PRO."
      return false
    }

    val cfg = _chakraConfig.value
    val freq = cfg.frequency
    val mantra = findMantraById(cfg.selectedMantraId)

    if (mode == PlaybackMode.VOICE && !repository.hasMantraVoice(mantra.id)) {
      _userBanner.value = "Primero graba o sube tu voz para este mantra."
      return false
    }
    val musicFile =
      if (mode == PlaybackMode.MUSIC) {
        repository.availableMantraMusicFile(mantra.id, allMantras().map { it.id })
      } else null
    if (mode == PlaybackMode.MUSIC && musicFile == null) {
      _userBanner.value = "Primero sube un audio o música de mantra para usar esta opción."
      return false
    }

    val totalSecs = if (isTestMode) 60 else cfg.durationMinutes * 60
    val isBinaural = cfg.audioStyle == ChakraAudioStyle.SOLFEGGIO_BINAURAL
    val beatHz = if (isBinaural) cfg.binauralPreset.beatHz else 0.0
    val leftHz = if (isBinaural) freq.hz - (beatHz / 2.0) else freq.hz.toDouble()
    val rightHz = if (isBinaural) freq.hz + (beatHz / 2.0) else freq.hz.toDouble()
    val phaseLabel =
      when (cfg.audioStyle) {
        ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "${freq.hz} Hz + ${cfg.binauralPreset.label}"
        ChakraAudioStyle.SOLFEGGIO_8D -> "8D ENVOLVENTE • ${freq.hz} Hz"
        ChakraAudioStyle.PURE_SOLFEGGIO -> "TONO PURO • ${freq.hz} Hz"
      }

    therapyStartMs = System.currentTimeMillis()
    therapyLastFrameMs = therapyStartMs
    therapyPhaseAccum = 0.0
    smoothBaseR = freq.rgb[0].toDouble()
    smoothBaseG = freq.rgb[1].toDouble()
    smoothBaseB = freq.rgb[2].toDouble()

    _therapyState.value =
      TherapySessionState(
        isActive = true,
        isPaused = false,
        isTestMode = isTestMode,
        isChakraSession = true,
        isVitalHarmonySession = false,
        vitalSequence = emptyList(),
        vitalCurrentIndex = 0,
        chakraFrequency = freq,
        chakraAudioStyle = cfg.audioStyle,
        binauralPreset = cfg.binauralPreset,
        spatial8DSpeed = cfg.spatial8DSpeed,
        spatial8DAngleRad = 0f,
        activeMantra = mantra,
        voiceRepeatSeconds = cfg.voiceRepeatSeconds,
        mode = mode,
        totalSeconds = totalSecs,
        remainingSeconds = totalSecs,
        hzActual = if (isBinaural) beatHz else freq.hz.toDouble(),
        leftFreqHz = leftHz,
        rightFreqHz = rightHz,
        phaseName = phaseLabel,
        colorLabel = "${freq.orderLabel} · ${freq.bijaMantra}",
        rgbLabel = "RGB ${freq.rgb[0]},${freq.rgb[1]},${freq.rgb[2]}",
        backgroundColor = Color(14, 14, 24),
        isDarkText = false,
        stage = TherapyStage.WELCOME,
        lightMultiplier = 0.05f,
      )

    // Start frequency engine silently (gain = 0.0) so Bienvenida plays completely SOLO
    when (cfg.audioStyle) {
      ChakraAudioStyle.SOLFEGGIO_8D ->
        binauralEngine.startSolfeggio8D(
          freq.hz.toDouble(),
          cfg.spatial8DSpeed.cycleSeconds,
          startSilently = true,
        )
      ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
        binauralEngine.startSolfeggio(freq.hz.toDouble(), beatHz, startSilently = true)
      ChakraAudioStyle.PURE_SOLFEGGIO ->
        binauralEngine.startSolfeggio(freq.hz.toDouble(), 0.0, startSilently = true)
    }

    val voiceFile = if (mode == PlaybackMode.VOICE) repository.mantraVoiceFile(mantra.id) else null
    val introKey = IntroVoiceKey.forChakra(cfg.audioStyle, isVitalJourney = false)

    startChakraFlickerLoop()
    launchUnifiedTreatmentFlow(
      introKey = introKey,
      voiceFile = voiceFile,
      voiceRepeatSeconds = cfg.voiceRepeatSeconds,
      musicFile = musicFile,
      startCountdownLoop = { startChakraCountdownLoop() },
    )
    return true
  }

  /**
   * Starts **Armonización Vital — Todos los Chakras**:
   * Automatically guides the user smoothly across all 7 Chakras (or all 9 Solfeggio frequencies),
   * gliding audio frequencies & colors seamlessly with each Chakra's traditional Bija mantra.
   */
  fun startVitalHarmonySession(mode: PlaybackMode, isTestMode: Boolean = false): Boolean {
    stopPreviewPlayback()
    stopQuickTonePreview()
    val currentLicense = licenseManager.currentStatus()
    _licenseStatus.value = currentLicense
    if (!currentLicense.canUseSessions) {
      _userBanner.value = "Tu prueba de 7 días terminó. Activa un código para continuar."
      return false
    }

    val cfg = _vitalConfig.value
    val sequence = cfg.journeyMode.sequence()
    if (sequence.isEmpty()) return false

    val firstFreq = sequence.first()
    val firstMantra = ChakraCatalog.defaultMantraFor(firstFreq)
    val musicFile =
      if (mode == PlaybackMode.MUSIC) {
        repository.availableMantraMusicFile(firstMantra.id, allMantras().map { it.id })
      } else null
    if (mode == PlaybackMode.MUSIC && musicFile == null) {
      _userBanner.value = "Primero sube una música en Mantras para usar esta opción."
      return false
    }

    val stageSeconds = if (isTestMode) 10 else cfg.minutesPerChakra * 60
    val totalSecs = stageSeconds * sequence.size
    val isBinaural = cfg.audioStyle == ChakraAudioStyle.SOLFEGGIO_BINAURAL
    val beatHz = if (isBinaural) cfg.binauralPreset.beatHz else 0.0
    val leftHz = if (isBinaural) firstFreq.hz - (beatHz / 2.0) else firstFreq.hz.toDouble()
    val rightHz = if (isBinaural) firstFreq.hz + (beatHz / 2.0) else firstFreq.hz.toDouble()
    val phaseLabel =
      when (cfg.audioStyle) {
        ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "${firstFreq.hz} Hz + ${cfg.binauralPreset.label}"
        ChakraAudioStyle.SOLFEGGIO_8D -> "8D ENVOLVENTE • ${firstFreq.hz} Hz"
        ChakraAudioStyle.PURE_SOLFEGGIO -> "TONO PURO • ${firstFreq.hz} Hz"
      }

    therapyStartMs = System.currentTimeMillis()
    therapyLastFrameMs = therapyStartMs
    therapyPhaseAccum = 0.0
    smoothBaseR = firstFreq.rgb[0].toDouble()
    smoothBaseG = firstFreq.rgb[1].toDouble()
    smoothBaseB = firstFreq.rgb[2].toDouble()

    _therapyState.value =
      TherapySessionState(
        isActive = true,
        isPaused = false,
        isTestMode = isTestMode,
        isChakraSession = true,
        isVitalHarmonySession = true,
        vitalJourneyMode = cfg.journeyMode,
        vitalSequence = sequence,
        vitalCurrentIndex = 0,
        vitalStageRemainingSeconds = stageSeconds,
        vitalStageDurationSeconds = stageSeconds,
        chakraFrequency = firstFreq,
        chakraAudioStyle = cfg.audioStyle,
        binauralPreset = cfg.binauralPreset,
        spatial8DSpeed = cfg.spatial8DSpeed,
        spatial8DAngleRad = 0f,
        activeMantra = firstMantra,
        mode = mode,
        totalSeconds = totalSecs,
        remainingSeconds = totalSecs,
        hzActual = if (isBinaural) beatHz else firstFreq.hz.toDouble(),
        leftFreqHz = leftHz,
        rightFreqHz = rightHz,
        phaseName = phaseLabel,
        colorLabel = "Armonización Vital • 1/${sequence.size} · ${firstFreq.bijaMantra}",
        rgbLabel = "RGB ${firstFreq.rgb[0]},${firstFreq.rgb[1]},${firstFreq.rgb[2]}",
        backgroundColor = Color(14, 14, 24),
        isDarkText = false,
        stage = TherapyStage.WELCOME,
        lightMultiplier = 0.05f,
      )

    // Start frequency engine silently (gain = 0.0) so Bienvenida plays completely SOLO
    when (cfg.audioStyle) {
      ChakraAudioStyle.SOLFEGGIO_8D ->
        binauralEngine.startSolfeggio8D(
          firstFreq.hz.toDouble(),
          cfg.spatial8DSpeed.cycleSeconds,
          startSilently = true,
        )
      ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
        binauralEngine.startSolfeggio(firstFreq.hz.toDouble(), beatHz, startSilently = true)
      ChakraAudioStyle.PURE_SOLFEGGIO ->
        binauralEngine.startSolfeggio(firstFreq.hz.toDouble(), 0.0, startSilently = true)
    }

    val introKey = IntroVoiceKey.forChakra(cfg.audioStyle, isVitalJourney = true)
    startChakraFlickerLoop()
    launchUnifiedTreatmentFlow(
      introKey = introKey,
      voiceFile = null,
      voiceRepeatSeconds = 45,
      musicFile = musicFile,
      startCountdownLoop = { startChakraCountdownLoop() },
    )
    return true
  }

  /** Manually jumps to the next Chakra stage during Armonización Vital. */
  fun skipToNextVitalChakra() {
    val state = _therapyState.value
    if (!state.isActive || !state.isVitalHarmonySession) return
    val nextIdx = state.vitalCurrentIndex + 1
    if (nextIdx >= state.vitalSequence.size) return
    val remainingStages = state.vitalSequence.size - nextIdx
    val newTotalRemaining = remainingStages * state.vitalStageDurationSeconds
    transitionToVitalStage(nextIdx, newTotalRemaining)
  }

  private fun transitionToVitalStage(nextIdx: Int, newTotalRemainingSeconds: Int) {
    val state = _therapyState.value
    val nextFreq = state.vitalSequence.getOrNull(nextIdx) ?: return
    val nextMantra = ChakraCatalog.defaultMantraFor(nextFreq)
    val isBinaural = state.chakraAudioStyle == ChakraAudioStyle.SOLFEGGIO_BINAURAL
    val is8D = state.chakraAudioStyle == ChakraAudioStyle.SOLFEGGIO_8D
    val beatHz = if (isBinaural) state.binauralPreset.beatHz else 0.0
    val leftHz = if (isBinaural) nextFreq.hz - (beatHz / 2.0) else nextFreq.hz.toDouble()
    val rightHz = if (isBinaural) nextFreq.hz + (beatHz / 2.0) else nextFreq.hz.toDouble()
    val phaseLabel =
      when (state.chakraAudioStyle) {
        ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "${nextFreq.hz} Hz + ${state.binauralPreset.label}"
        ChakraAudioStyle.SOLFEGGIO_8D -> "8D ENVOLVENTE • ${nextFreq.hz} Hz"
        ChakraAudioStyle.PURE_SOLFEGGIO -> "TONO PURO • ${nextFreq.hz} Hz"
      }

    // Gentle fade-out leaving previous chakra and smooth fade-in entering next chakra
    viewModelScope.launch {
      if (_therapyState.value.stage == TherapyStage.PROGRAM) {
        binauralEngine.fadeOut(750L)
        delayWhileActiveAndNotPaused(750L)
      }
      if (!_therapyState.value.isActive) return@launch
      binauralEngine.updateSolfeggioTarget(
        solfeggioHz = nextFreq.hz.toDouble(),
        binauralBeatHz = beatHz,
        is8D = is8D,
        orbitCycleSeconds = state.spatial8DSpeed.cycleSeconds,
      )
      if (_therapyState.value.stage == TherapyStage.PROGRAM) {
        binauralEngine.fadeIn(850L)
      }
    }

    _therapyState.update {
      it.copy(
        vitalCurrentIndex = nextIdx,
        vitalStageRemainingSeconds = it.vitalStageDurationSeconds,
        remainingSeconds = newTotalRemainingSeconds.coerceAtLeast(1),
        chakraFrequency = nextFreq,
        activeMantra = nextMantra,
        hzActual = if (isBinaural) beatHz else nextFreq.hz.toDouble(),
        leftFreqHz = leftHz,
        rightFreqHz = rightHz,
        phaseName = if (it.isPaused) "⏸ PAUSADO" else phaseLabel,
        colorLabel = "Armonización Vital • ${nextIdx + 1}/${it.vitalSequence.size} · ${nextFreq.bijaMantra}",
      )
    }
  }

  /**
   * Unified smooth treatment lifecycle for ALL treatments (Chakras, Armonización Vital, Tuta Killa):
   * 1) Bienvenida with soft warm light + solo Bienvenida audio (or automatic intro voice) & fade-out.
   * 2) Smooth crossfade into selected program (fade-in); if solo voice/mantra mode is active, loops
   *    [Program for selected repeat interval -> smooth fade-out -> Solo Voice until detected real end
   *     -> smooth crossfade back to Program] until total duration completes.
   * 3) Smooth fade-out of program -> solo Cierre audio -> smooth final light & sound fade-out to zero.
   */
  private fun launchUnifiedTreatmentFlow(
    introKey: IntroVoiceKey,
    voiceFile: File?,
    voiceRepeatSeconds: Int,
    musicFile: File?,
    startCountdownLoop: () -> Unit,
  ) {
    sessionOrchestratorJob?.cancel()
    voiceRepeatJob?.cancel()
    introVoiceJob?.cancel()

    sessionOrchestratorJob =
      viewModelScope.launch {
        // --- 1) BIENVENIDA (Soft warm light + SOLO audio, zero frequencies underneath) ---
        _therapyState.update { it.copy(stage = TherapyStage.WELCOME) }
        rampLightMultiplier(from = 0.05f, to = 0.38f, durationMs = 850L)

        val customWelcome = repository.welcomeAudioFile()
        if (repository.hasWelcomeAudio()) {
          withContext(Dispatchers.IO) { AudioDspProcessor.boostExistingVoiceIfQuiet(customWelcome) }
          sessionExtraPlayer.playFileAndAwaitCompletion(customWelcome, volume = 1.0f)
        } else if (_introVoiceEnabled.value) {
          _introVoiceState.value = IntroVoiceUiState.Preparing
          val preparedRes = introVoiceManager.prepareIntroVoice(introKey)
          if (!_therapyState.value.isActive) {
            _introVoiceState.value = IntroVoiceUiState.Idle
            return@launch
          }
          preparedRes
            .onSuccess { prepared ->
              introVoiceManager.playPreparedAndAwait(
                prepared = prepared,
                volume = 1.0f,
                onStarted = { label -> _introVoiceState.value = IntroVoiceUiState.Speaking(label) },
                onError = { err -> _introVoiceState.value = IntroVoiceUiState.Error(err) },
              )
            }
            .onFailure { err ->
              _introVoiceState.value =
                IntroVoiceUiState.Error(err.message ?: "Voz guía no disponible en este momento.")
            }
          _introVoiceState.value = IntroVoiceUiState.Idle
        } else {
          delayWhileActiveAndNotPaused(750L)
        }

        if (!isActive || !_therapyState.value.isActive) return@launch

        // Smooth fade-out of welcome light to 0 before entering the treatment program
        rampLightMultiplier(from = 0.38f, to = 0.0f, durationMs = 850L)
        delayWhileActiveAndNotPaused(220L)
        if (!isActive || !_therapyState.value.isActive) return@launch

        // --- 2) CROSSFADE TO PROGRAM (Fade-in frequency + light + optional music) ---
        _therapyState.update { it.copy(stage = TherapyStage.CROSSFADE_TO_PROGRAM) }
        therapyStartMs = System.currentTimeMillis()
        therapyLastFrameMs = therapyStartMs

        binauralEngine.fadeIn(1500L)
        if (musicFile != null) {
          sessionExtraPlayer.playFile(file = musicFile, volume = 0f, looping = true)
          launch { sessionExtraPlayer.fadeVolume(from = 0f, to = 0.48f, durationMs = 1500L) }
        }
        rampLightMultiplier(from = 0.0f, to = 1.0f, durationMs = 1500L)
        if (!isActive || !_therapyState.value.isActive) return@launch

        _therapyState.update { it.copy(stage = TherapyStage.PROGRAM) }
        startCountdownLoop()

        // Prefetch natural human closing voice quietly while the program runs (if no custom closing file exists)
        val closingVoiceDeferred =
          if (!repository.hasClosingAudio() && _introVoiceEnabled.value) {
            async { introVoiceManager.prepareIntroVoice(IntroVoiceKey.SESSION_CLOSING).getOrNull() }
          } else {
            null
          }

        // --- 2B) MAIN TREATMENT LOOP ---
        if (voiceFile != null && voiceFile.exists() && voiceFile.length() > 44L) {
          withContext(Dispatchers.IO) { AudioDspProcessor.boostExistingVoiceIfQuiet(voiceFile) }
          val repeatMs = (voiceRepeatSeconds.coerceIn(15, 90)) * 1000L
          while (isActive && _therapyState.value.isActive && _therapyState.value.remainingSeconds > 3) {
            // Run selected program (sound + light) for the user-selected repeat interval
            val keepRunning = delayWhileProgramActive(repeatMs, minRemainingSeconds = 3)
            if (!keepRunning || !isActive || !_therapyState.value.isActive) break

            // Smoothly turn OFF program audio (0.0) and therapy light (0.0) before solo voice
            _therapyState.update { it.copy(stage = TherapyStage.CROSSFADE_TO_VOICE) }
            binauralEngine.fadeOut(1400L)
            rampLightMultiplier(from = 1.0f, to = 0.0f, durationMs = 1400L)
            // Wait for AudioTrack hardware buffer (~200ms) to drain to 100% digital silence
            delayWhileActiveAndNotPaused(260L)
            if (!isActive || !_therapyState.value.isActive || _therapyState.value.remainingSeconds <= 1) {
              break
            }

            // Play trimmed solo voice/mantra completely ALONE (no sound, no light) & WAIT for end
            _therapyState.update { it.copy(stage = TherapyStage.VOICE_SOLO) }
            sessionExtraPlayer.playFileAndAwaitCompletion(voiceFile, volume = 1.0f)
            delayWhileActiveAndNotPaused(220L)
            if (!isActive || !_therapyState.value.isActive || _therapyState.value.remainingSeconds <= 2) {
              break
            }

            // Smoothly turn BACK ON selected program (frequencies -> 1.0, light -> 1.0)
            _therapyState.update { it.copy(stage = TherapyStage.CROSSFADE_TO_PROGRAM) }
            binauralEngine.fadeIn(1400L)
            rampLightMultiplier(from = 0.0f, to = 1.0f, durationMs = 1400L)
            if (!isActive || !_therapyState.value.isActive) break
            _therapyState.update { it.copy(stage = TherapyStage.PROGRAM) }
          }
          // Wait for final remaining seconds if we exited the voice loop near the end
          while (isActive && _therapyState.value.isActive && _therapyState.value.remainingSeconds > 0) {
            delay(150L)
          }
        } else {
          // Screen-only or Music mode: run continuously until countdown reaches 0
          while (isActive && _therapyState.value.isActive && _therapyState.value.remainingSeconds > 0) {
            delay(150L)
          }
        }

        if (!isActive || !_therapyState.value.isActive) return@launch

        // --- 3) CIERRE (Smooth fade-out of program -> SOLO Cierre audio -> final smooth fade-out) ---
        therapySecondsJob?.cancel()
        therapySecondsJob = null

        _therapyState.update { it.copy(stage = TherapyStage.CROSSFADE_TO_CLOSING) }
        binauralEngine.fadeOut(1600L)
        if (musicFile != null) {
          launch { sessionExtraPlayer.fadeVolume(from = 0.48f, to = 0f, durationMs = 1600L) }
        }
        val startClosingLight = _therapyState.value.lightMultiplier
        rampLightMultiplier(from = startClosingLight, to = 0.26f, durationMs = 1600L)
        if (musicFile != null) {
          sessionExtraPlayer.stop()
        }
        // Wait for AudioTrack hardware buffer (~200ms) to drain to 100% silence before Cierre audio
        delayWhileActiveAndNotPaused(260L)
        if (!isActive || !_therapyState.value.isActive) return@launch

        _therapyState.update { it.copy(stage = TherapyStage.CLOSING) }
        val closingFile = repository.closingAudioFile()
        if (repository.hasClosingAudio()) {
          closingVoiceDeferred?.cancel()
          withContext(Dispatchers.IO) { AudioDspProcessor.boostExistingVoiceIfQuiet(closingFile) }
          sessionExtraPlayer.playFileAndAwaitCompletion(closingFile, volume = 1.0f)
          delayWhileActiveAndNotPaused(220L)
        } else if (closingVoiceDeferred != null && _introVoiceEnabled.value) {
          val preparedClosing = closingVoiceDeferred.await()
          if (preparedClosing != null && isActive && _therapyState.value.isActive) {
            _introVoiceState.value = IntroVoiceUiState.Speaking("Cerrando sesión con voz guía...")
            introVoiceManager.playPreparedAndAwait(
              prepared = preparedClosing,
              volume = 1.0f,
              onStarted = { label -> _introVoiceState.value = IntroVoiceUiState.Speaking(label) },
              onError = { err -> _introVoiceState.value = IntroVoiceUiState.Error(err) },
            )
            _introVoiceState.value = IntroVoiceUiState.Idle
            delayWhileActiveAndNotPaused(220L)
          }
        } else {
          closingVoiceDeferred?.cancel()
        }
        if (!isActive || !_therapyState.value.isActive) return@launch

        // Final velvety fade-out of light to total serenity (sound already at 0.0, zero cuts)
        rampLightMultiplier(
          from = _therapyState.value.lightMultiplier,
          to = 0.0f,
          durationMs = 2000L,
        )
        delayWhileActiveAndNotPaused(250L)
        if (_therapyState.value.isActive) {
          stopTherapySession(completedNormally = true)
        }
      }
  }

  private suspend fun delayWhileActiveAndNotPaused(durationMs: Long) {
    var elapsed = 0L
    val tick = 50L
    while (elapsed < durationMs && _therapyState.value.isActive) {
      delay(tick)
      if (!_therapyState.value.isPaused) {
        elapsed += tick
      }
    }
  }

  private suspend fun delayWhileProgramActive(
    durationMs: Long,
    minRemainingSeconds: Int,
  ): Boolean {
    var elapsed = 0L
    val tick = 100L
    while (elapsed < durationMs && _therapyState.value.isActive) {
      if (_therapyState.value.remainingSeconds <= minRemainingSeconds) return false
      delay(tick)
      if (!_therapyState.value.isPaused) {
        elapsed += tick
      }
    }
    return _therapyState.value.isActive && _therapyState.value.remainingSeconds > minRemainingSeconds
  }

  private suspend fun rampLightMultiplier(
    from: Float,
    to: Float,
    durationMs: Long,
  ) {
    val steps = (durationMs / 32L).toInt().coerceAtLeast(1)
    val stepDelay = (durationMs / steps).coerceAtLeast(16L)
    var currentStep = 0
    while (currentStep <= steps && _therapyState.value.isActive) {
      if (!_therapyState.value.isPaused) {
        val rawT = currentStep.toFloat() / steps.toFloat()
        // Smooth cosine easing curve for natural light transitions
        val eased = (0.5 * (1.0 - cos(PI * rawT))).toFloat()
        val value = (from + (to - from) * eased).coerceIn(0f, 1f)
        _therapyState.update { it.copy(lightMultiplier = value) }
        currentStep++
      }
      if (currentStep <= steps) delay(stepDelay)
    }
  }

  private fun startChakraCountdownLoop() {
    therapySecondsJob?.cancel()
    therapySecondsJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          delay(1000L)
          val state = _therapyState.value
          if (state.isPaused) continue
          if (state.stage == TherapyStage.WELCOME ||
            state.stage == TherapyStage.CROSSFADE_TO_CLOSING ||
            state.stage == TherapyStage.CLOSING
          ) {
            continue
          }
          if (state.remainingSeconds <= 1) {
            _therapyState.update { it.copy(remainingSeconds = 0) }
            break
          }
          val nextRemaining = state.remainingSeconds - 1
          if (state.isVitalHarmonySession && state.vitalSequence.isNotEmpty()) {
            val nextStageRem = state.vitalStageRemainingSeconds - 1
            if (nextStageRem <= 0 && state.vitalCurrentIndex + 1 < state.vitalSequence.size) {
              transitionToVitalStage(state.vitalCurrentIndex + 1, nextRemaining)
            } else {
              _therapyState.update {
                it.copy(
                  remainingSeconds = nextRemaining,
                  vitalStageRemainingSeconds = nextStageRem.coerceAtLeast(1),
                )
              }
            }
          } else {
            _therapyState.update { it.copy(remainingSeconds = nextRemaining) }
          }
        }
      }
  }

  private fun startChakraFlickerLoop() {
    therapyFlickerJob?.cancel()
    therapyFlickerJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          val state = _therapyState.value
          val freq = state.chakraFrequency
          if (!state.isPaused && freq != null) {
            val now = System.currentTimeMillis()
            var dt = (now - therapyLastFrameMs) / 1000.0
            if (dt > 0.05 || dt < 0.0) dt = 0.016
            therapyLastFrameMs = now

            // Smoothly cross-fade base RGB across Chakra transitions in Armonización Vital
            val lerpRate = (dt * 1.4).coerceIn(0.02, 0.25)
            smoothBaseR += (freq.rgb[0] - smoothBaseR) * lerpRate
            smoothBaseG += (freq.rgb[1] - smoothBaseG) * lerpRate
            smoothBaseB += (freq.rgb[2] - smoothBaseB) * lerpRate

            val mult = state.lightMultiplier.toDouble().coerceIn(0.0, 1.0)
            var orbitAngleRad = state.spatial8DAngleRad

            val (r, g, b) =
              when (state.stage) {
                TherapyStage.WELCOME, TherapyStage.CLOSING -> {
                  // Soft warm serene non-strobing ambient glow during Welcome & Closing
                  val warmR = (255.0 * 0.72 + smoothBaseR * 0.28) * mult
                  val warmG = (224.0 * 0.72 + smoothBaseG * 0.28) * mult
                  val warmB = (176.0 * 0.72 + smoothBaseB * 0.28) * mult
                  Triple(
                    warmR.roundToInt().coerceIn(0, 255),
                    warmG.roundToInt().coerceIn(0, 255),
                    warmB.roundToInt().coerceIn(0, 255),
                  )
                }
                TherapyStage.VOICE_SOLO -> {
                  // Calm dimmed static chakra hue while patient listens to solo voice
                  Triple(
                    (smoothBaseR * mult).roundToInt().coerceIn(0, 255),
                    (smoothBaseG * mult).roundToInt().coerceIn(0, 255),
                    (smoothBaseB * mult).roundToInt().coerceIn(0, 255),
                  )
                }
                else -> {
                  val factor =
                    when (state.chakraAudioStyle) {
                      ChakraAudioStyle.SOLFEGGIO_BINAURAL -> {
                        val beat = state.binauralPreset.beatHz
                        therapyPhaseAccum += beat * dt
                        val phaseFrac = therapyPhaseAccum % 1.0
                        val isAlpha = beat in 7.5..12.5
                        val depth = if (isAlpha) 0.55 else 0.42
                        val pulse = 0.5 + 0.5 * sin(2.0 * PI * phaseFrac)
                        ((1.0 - depth) + (depth * pulse)).coerceIn(0.42, 1.0)
                      }
                      ChakraAudioStyle.SOLFEGGIO_8D -> {
                        val cycleSecs = state.spatial8DSpeed.cycleSeconds.coerceAtLeast(3.0)
                        therapyPhaseAccum += (1.0 / cycleSecs) * dt
                        val angle = 2.0 * PI * (therapyPhaseAccum % 1.0)
                        orbitAngleRad = angle.toFloat()
                        val depthGlow = 0.5 + 0.5 * cos(angle)
                        (0.70 + (0.30 * depthGlow)).coerceIn(0.65, 1.0)
                      }
                      ChakraAudioStyle.PURE_SOLFEGGIO -> {
                        therapyPhaseAccum += 0.18 * dt
                        val breathe = 0.5 + 0.5 * sin(2.0 * PI * (therapyPhaseAccum % 1.0))
                        0.68 + (0.32 * breathe)
                      }
                    }
                  val totalFactor = factor * mult
                  Triple(
                    (smoothBaseR * totalFactor).roundToInt().coerceIn(0, 255),
                    (smoothBaseG * totalFactor).roundToInt().coerceIn(0, 255),
                    (smoothBaseB * totalFactor).roundToInt().coerceIn(0, 255),
                  )
                }
              }

            val luminance = (0.299 * r + 0.587 * g + 0.114 * b)
            _therapyState.update {
              it.copy(
                backgroundColor = Color(r, g, b),
                isDarkText = luminance > 152.0,
                rgbLabel = "RGB $r,$g,$b",
                spatial8DAngleRad = orbitAngleRad,
              )
            }
          }
          delay(16L)
        }
      }
  }

  /** Short 5-second Solfeggio preview tone for Quick Test / exploration. */
  fun playQuickSolfeggioTone(hz: Int, durationMs: Long = 5000L) {
    stopPreviewPlayback()
    stopQuickTonePreview()
    binauralEngine.startSolfeggio(hz.toDouble(), 0.0)
    quickToneJob =
      viewModelScope.launch {
        delay(durationMs)
        binauralEngine.stop()
      }
  }

  /** Short 8-second Binaural preview tone (carrier Hz + 6 Hz Theta beat) for Quick Test. */
  fun playQuickBinauralTone(
    hz: Int,
    beatHz: Double = 6.0,
    durationMs: Long = 8000L,
  ) {
    stopPreviewPlayback()
    stopQuickTonePreview()
    binauralEngine.startSolfeggio(hz.toDouble(), beatHz)
    quickToneJob =
      viewModelScope.launch {
        delay(durationMs)
        binauralEngine.stop()
      }
  }

  /** Short 8-second 8D Envolvente 360° preview tone for Quick Test (headphones recommended). */
  fun playQuickSolfeggio8D(hz: Int, durationMs: Long = 8000L) {
    stopPreviewPlayback()
    stopQuickTonePreview()
    binauralEngine.startSolfeggio8D(hz.toDouble(), 8.0)
    quickToneJob =
      viewModelScope.launch {
        delay(durationMs)
        binauralEngine.stop()
      }
  }

  fun stopQuickTonePreview() {
    quickToneJob?.cancel()
    quickToneJob = null
    if (!_therapyState.value.isActive) {
      binauralEngine.stop()
    }
  }

  // --- Classic Tuta Killa Sessions & 7-Day Recording Studio (100% Preserved) ---

  fun selectSession(session: SessionType) {
    stopPreviewPlayback()
    _activeSession.value = session
    refreshWeekStatus()
  }

  fun refreshWeekStatus() {
    val session = _activeSession.value
    _voiceDays.value = repository.getVoiceStatusForWeek(session)
    _musicDays.value = repository.getMusicStatusForWeek(session)
  }

  fun openRecordingStudio(dayIndex: Int) {
    if (_studioState.value.phase == StudioPhase.RECORDING) {
      recordingTickerJob?.cancel()
      recordingTickerJob = null
      recorder.stopAndRelease()
      repository.discardTempRecording()
    }
    stopPreviewPlayback()
    val safeDay = dayIndex.coerceIn(0, 6)
    val session = _activeSession.value
    val exists = repository.hasVoice(session, safeDay)
    _studioState.value =
      RecordingStudioState(
        isVisible = true,
        dayIndex = safeDay,
        phase = if (exists) StudioPhase.SAVED else StudioPhase.READY,
        hasExistingRecording = exists,
        statusMessage = if (exists) "Ya tienes una grabación para este día" else null,
      )
  }

  fun closeRecordingStudio() {
    if (_studioState.value.phase == StudioPhase.RECORDING) {
      cancelActiveRecording()
    }
    stopPreviewPlayback()
    _studioState.update { it.copy(isVisible = false, isPlayingPreview = false, errorMessage = null) }
  }

  fun showMicrophonePermissionHelp(permanentlyDenied: Boolean) {
    _studioState.update {
      it.copy(
        phase = StudioPhase.PERMISSION_NEEDED,
        isPermissionPermanentlyDenied = permanentlyDenied,
        errorMessage = null,
      )
    }
  }

  fun dismissPermissionHelp() {
    val day = _studioState.value.dayIndex
    val exists = repository.hasVoice(_activeSession.value, day)
    _studioState.update {
      it.copy(
        phase = if (exists) StudioPhase.SAVED else StudioPhase.READY,
        errorMessage = null,
      )
    }
  }

  fun startInAppRecording() {
    stopPreviewPlayback()
    val tempFile = repository.tempVoiceFile()
    val result = recorder.startRecording(tempFile)
    if (result.isFailure) {
      val msg =
        "No se pudo activar el micrófono en este momento. Puedes volver a intentar o usar \"Subir audio ya grabado\"."
      _studioState.update { it.copy(phase = StudioPhase.READY, errorMessage = msg) }
      return
    }

    val startMs = System.currentTimeMillis()
    _studioState.update {
      it.copy(
        phase = StudioPhase.RECORDING,
        elapsedMs = 0L,
        amplitudes = List(28) { 0.08f },
        errorMessage = null,
        statusMessage = "Habla tranquilo, te estamos grabando...",
      )
    }

    recordingTickerJob?.cancel()
    recordingTickerJob =
      viewModelScope.launch {
        while (isActive && _studioState.value.phase == StudioPhase.RECORDING) {
          val amp = recorder.getNormalizedAmplitude()
          val elapsed = System.currentTimeMillis() - startMs
          _studioState.update { state ->
            state.copy(elapsedMs = elapsed, amplitudes = state.amplitudes.drop(1) + amp)
          }
          delay(65L)
        }
      }
  }

  fun stopAndSaveInAppRecording() {
    if (_studioState.value.phase != StudioPhase.RECORDING) return
    recordingTickerJob?.cancel()
    recordingTickerJob = null

    val stopRes = recorder.stopRecording()
    val dayIndex = _studioState.value.dayIndex
    val session = _activeSession.value

    if (stopRes.isFailure) {
      repository.discardTempRecording()
      _studioState.update {
        it.copy(
          phase = if (repository.hasVoice(session, dayIndex)) StudioPhase.SAVED else StudioPhase.READY,
          errorMessage = "La grabación fue muy corta. Intenta hablar al menos 1 segundo.",
        )
      }
      return
    }

    repository
      .commitTempRecording(session, dayIndex)
      .onSuccess {
        refreshWeekStatus()
        val dayName = TutaKillaAffirmations.forSession(session)[dayIndex].dayName
        val trimSecs =
          recorder.lastTrimResult?.let { " • ${"%.1f".format(it.finalDurationMs / 1000.0)} s" } ?: ""
        _studioState.update {
          it.copy(
            phase = StudioPhase.SAVED,
            hasExistingRecording = true,
            errorMessage = null,
            statusMessage = "✅ ¡Listo! Voz de $dayName guardada y nivelada$trimSecs",
          )
        }
      }
      .onFailure { err ->
        repository.discardTempRecording()
        _studioState.update {
          it.copy(
            phase = if (repository.hasVoice(session, dayIndex)) StudioPhase.SAVED else StudioPhase.READY,
            errorMessage = err.message ?: "No se pudo guardar la grabación.",
          )
        }
      }
  }

  fun cancelActiveRecording() {
    recordingTickerJob?.cancel()
    recordingTickerJob = null
    recorder.stopAndRelease()
    repository.discardTempRecording()
    val dayIndex = _studioState.value.dayIndex
    val exists = repository.hasVoice(_activeSession.value, dayIndex)
    _studioState.update {
      it.copy(phase = if (exists) StudioPhase.SAVED else StudioPhase.READY, elapsedMs = 0L)
    }
  }

  fun toggleStudioPreview() {
    val state = _studioState.value
    if (state.isPlayingPreview) {
      stopPreviewPlayback()
      return
    }
    val file = repository.voiceFile(_activeSession.value, state.dayIndex)
    stopPreviewPlayback()
    _studioState.update { it.copy(isPlayingPreview = true, previewProgress = 0f, errorMessage = null) }
    previewTickerJob?.cancel()
    previewTickerJob =
      viewModelScope.launch {
        withContext(Dispatchers.IO) { AudioDspProcessor.boostExistingVoiceIfQuiet(file) }
        if (!isActive || !_studioState.value.isPlayingPreview) return@launch
        previewPlayer.playFile(
          file = file,
          volume = 1.0f,
          looping = false,
          onCompletion = {
            previewTickerJob?.cancel()
            _studioState.update { it.copy(isPlayingPreview = false, previewProgress = 0f) }
          },
          onError = { err ->
            previewTickerJob?.cancel()
            _studioState.update { it.copy(isPlayingPreview = false, errorMessage = err) }
          },
        )
        while (isActive && _studioState.value.isPlayingPreview) {
          _studioState.update { it.copy(previewProgress = previewPlayer.progressFraction()) }
          delay(100L)
        }
      }
  }

  private fun startStudioPreviewTicker() {
    previewTickerJob?.cancel()
    previewTickerJob =
      viewModelScope.launch {
        while (isActive && _studioState.value.isPlayingPreview) {
          _studioState.update { it.copy(previewProgress = previewPlayer.progressFraction()) }
          delay(100L)
        }
      }
  }

  fun toggleCardPreview(dayIndex: Int, kind: AudioKind) {
    val current = _previewState.value
    if (current.playingDayIndex == dayIndex && current.playingKind == kind) {
      stopPreviewPlayback()
      return
    }
    stopPreviewPlayback()
    val session = _activeSession.value
    val file =
      when (kind) {
        AudioKind.VOICE -> repository.voiceFile(session, dayIndex)
        AudioKind.MUSIC -> repository.musicFile(session, dayIndex)
      }
    _previewState.value = PreviewPlaybackState(playingDayIndex = dayIndex, playingKind = kind, progress = 0f)
    previewTickerJob =
      viewModelScope.launch {
        if (kind == AudioKind.VOICE) {
          withContext(Dispatchers.IO) { AudioDspProcessor.boostExistingVoiceIfQuiet(file) }
          if (!isActive || _previewState.value.playingDayIndex != dayIndex || _previewState.value.playingKind != kind) {
            return@launch
          }
        }
        previewPlayer.playFile(
          file = file,
          volume = if (kind == AudioKind.VOICE) 1.0f else 0.7f,
          looping = false,
          onCompletion = {
            previewTickerJob?.cancel()
            _previewState.value = PreviewPlaybackState()
          },
          onError = { err ->
            previewTickerJob?.cancel()
            _previewState.value = PreviewPlaybackState()
            _userBanner.value = err
          },
        )
        while (isActive && _previewState.value.playingDayIndex == dayIndex) {
          _previewState.update { it.copy(progress = previewPlayer.progressFraction()) }
          delay(100L)
        }
      }
  }

  fun toggleTodayVoicePreview() {
    val today = TutaKillaAffirmations.todayDayIndex()
    if (!repository.hasVoice(_activeSession.value, today)) return
    toggleCardPreview(today, AudioKind.VOICE)
  }

  fun toggleAvailableMusicPreview() {
    val session = _activeSession.value
    val today = TutaKillaAffirmations.todayDayIndex()
    val targetDay =
      if (repository.hasMusic(session, today)) {
        today
      } else {
        (0..6).firstOrNull { repository.hasMusic(session, it) } ?: return
      }
    toggleCardPreview(targetDay, AudioKind.MUSIC)
  }

  fun stopPreviewPlayback() {
    previewTickerJob?.cancel()
    previewTickerJob = null
    previewPlayer.stop()
    _previewState.value = PreviewPlaybackState()
    _studioState.update { it.copy(isPlayingPreview = false, previewProgress = 0f) }
    _mantraStudioState.update { it.copy(isPlayingPreview = false, previewProgress = 0f) }
    _patientVoiceStudioState.update { it.copy(isPlayingPreview = false, previewProgress = 0f) }
    _treatmentAudioState.update { it.copy(previewSlot = null, previewProgress = 0f) }
  }

  fun importAudioForDay(dayIndex: Int, kind: AudioKind, uri: Uri) {
    stopPreviewPlayback()
    val session = _activeSession.value
    viewModelScope.launch {
      repository
        .importAudioFromUri(
          session = session,
          dayIndex = dayIndex,
          isVoice = (kind == AudioKind.VOICE),
          uri = uri,
        )
        .onSuccess {
          refreshWeekStatus()
          val dayName = TutaKillaAffirmations.forSession(session)[dayIndex].dayName
          if (kind == AudioKind.VOICE) {
            _userBanner.value = "✅ Tu voz de $dayName quedó guardada."
            if (_studioState.value.isVisible && _studioState.value.dayIndex == dayIndex) {
              _studioState.update {
                it.copy(
                  phase = StudioPhase.SAVED,
                  hasExistingRecording = true,
                  errorMessage = null,
                  statusMessage = "✅ Audio guardado para $dayName.",
                )
              }
            }
          } else {
            _userBanner.value = "🎵 Música guardada para $dayName."
          }
        }
        .onFailure { err ->
          val msg = err.message ?: "No se pudo importar el audio."
          _userBanner.value = msg
          if (_studioState.value.isVisible) {
            _studioState.update { it.copy(errorMessage = msg) }
          }
        }
    }
  }

  fun deleteAudioForDay(dayIndex: Int, kind: AudioKind) {
    stopPreviewPlayback()
    val session = _activeSession.value
    when (kind) {
      AudioKind.VOICE -> repository.deleteVoice(session, dayIndex)
      AudioKind.MUSIC -> repository.deleteMusic(session, dayIndex)
    }
    refreshWeekStatus()
    if (_studioState.value.isVisible && _studioState.value.dayIndex == dayIndex && kind == AudioKind.VOICE) {
      _studioState.update {
        it.copy(
          phase = StudioPhase.READY,
          hasExistingRecording = false,
          statusMessage = "Grabación borrada. Puedes grabar otra cuando quieras.",
        )
      }
    }
  }

  // --- Classic Tuta Killa Active Therapy Session ---

  fun startTherapySession(
    sessionType: SessionType,
    mode: PlaybackMode,
    isTestMode: Boolean = false,
  ) {
    stopPreviewPlayback()
    stopQuickTonePreview()
    val currentLicense = licenseManager.currentStatus()
    _licenseStatus.value = currentLicense
    if (!currentLicense.canUseSessions) {
      _userBanner.value = "Tu prueba de 7 días terminó. Activa un código para continuar."
      return
    }
    if (mode == PlaybackMode.VOICE && !currentLicense.canUseVoice) {
      _userBanner.value = "Grabar y escuchar tu propia voz es parte del Plan PRO."
      return
    }

    _activeSession.value = sessionType
    val today = TutaKillaAffirmations.todayDayIndex()

    if (mode == PlaybackMode.VOICE && !repository.hasVoice(sessionType, today)) {
      _userBanner.value = "Primero graba tu voz de hoy para usar esta opción."
      return
    }
    val musicFile =
      if (mode == PlaybackMode.MUSIC) repository.availableMusicFile(sessionType, today) else null
    if (mode == PlaybackMode.MUSIC && musicFile == null) {
      _userBanner.value = "Primero sube una música para usar esta opción."
      return
    }

    val totalSecs = if (isTestMode) 60 else sessionType.durationMinutes * 60
    val affirmation = TutaKillaAffirmations.forToday(sessionType)

    therapyStartMs = System.currentTimeMillis()
    therapyLastFrameMs = therapyStartMs
    therapyPhaseAccum = 0.0

    _therapyState.value =
      TherapySessionState(
        isActive = true,
        isPaused = false,
        isTestMode = isTestMode,
        isChakraSession = false,
        sessionType = sessionType,
        chakraFrequency = null,
        activeMantra = null,
        voiceRepeatSeconds = 45,
        mode = mode,
        totalSeconds = totalSecs,
        remainingSeconds = totalSecs,
        hzActual = 14.0,
        leftFreqHz = 200.0,
        rightFreqHz = 214.0,
        phaseName = "BETA - Despierto",
        colorLabel = "BETA - 14.0 Hz",
        rgbLabel = "RGB 255,248,214",
        backgroundColor = Color(14, 14, 24),
        isDarkText = false,
        todayAffirmation = affirmation,
        stage = TherapyStage.WELCOME,
        lightMultiplier = 0.05f,
      )

    // Start binaural engine silently so Bienvenida plays completely SOLO
    binauralEngine.start(14.0, startSilently = true)

    val voiceFile = if (mode == PlaybackMode.VOICE) repository.voiceFile(sessionType, today) else null

    startTutaKillaFlickerLoop()
    launchUnifiedTreatmentFlow(
      introKey = IntroVoiceKey.TUTA_KILLA_BINAURAL,
      voiceFile = voiceFile,
      voiceRepeatSeconds = 45,
      musicFile = musicFile,
      startCountdownLoop = { startTutaKillaCountdownLoop() },
    )
  }

  private fun startTutaKillaCountdownLoop() {
    therapySecondsJob?.cancel()
    therapySecondsJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          delay(1000L)
          val state = _therapyState.value
          if (state.isPaused) continue
          if (state.stage == TherapyStage.WELCOME ||
            state.stage == TherapyStage.CROSSFADE_TO_CLOSING ||
            state.stage == TherapyStage.CLOSING
          ) {
            continue
          }
          if (state.remainingSeconds <= 1) {
            _therapyState.update { it.copy(remainingSeconds = 0) }
            break
          }
          val nextRemaining = state.remainingSeconds - 1
          val prog = 1.0 - (nextRemaining.toDouble() / state.totalSeconds.toDouble())
          val hz = calculateHz(state.sessionType, prog)
          binauralEngine.updateBeatHz(hz)
          val phaseName =
            when {
              hz >= 12.0 -> "BETA - Despierto"
              hz >= 8.0 -> "ALFA - Relajado"
              hz >= 4.0 -> "THETA - Soñando"
              else -> "DELTA - Dormido"
            }
          _therapyState.update {
            it.copy(
              remainingSeconds = nextRemaining,
              hzActual = hz,
              leftFreqHz = 200.0,
              rightFreqHz = 200.0 + hz,
              phaseName = phaseName,
            )
          }
        }
      }
  }

  private fun startTutaKillaFlickerLoop() {
    therapyFlickerJob?.cancel()
    therapyFlickerJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          val state = _therapyState.value
          if (!state.isPaused) {
            val now = System.currentTimeMillis()
            val elapsedSec = (now - therapyStartMs) / 1000.0
            val prog = (elapsedSec / state.totalSeconds.toDouble()).coerceIn(0.0, 1.0)
            val hz = calculateHz(state.sessionType, prog)
            var dt = (now - therapyLastFrameMs) / 1000.0
            if (dt > 0.05 || dt < 0.0) dt = 0.016
            therapyLastFrameMs = now

            val baseRgb = colorForHz(hz)
            val mult = state.lightMultiplier.toDouble().coerceIn(0.0, 1.0)

            val (r, g, b) =
              when (state.stage) {
                TherapyStage.WELCOME, TherapyStage.CLOSING -> {
                  val warmR = (255.0 * 0.75 + baseRgb[0] * 0.25) * mult
                  val warmG = (224.0 * 0.75 + baseRgb[1] * 0.25) * mult
                  val warmB = (176.0 * 0.75 + baseRgb[2] * 0.25) * mult
                  Triple(
                    warmR.roundToInt().coerceIn(0, 255),
                    warmG.roundToInt().coerceIn(0, 255),
                    warmB.roundToInt().coerceIn(0, 255),
                  )
                }
                TherapyStage.VOICE_SOLO -> {
                  Triple(
                    (baseRgb[0] * mult).roundToInt().coerceIn(0, 255),
                    (baseRgb[1] * mult).roundToInt().coerceIn(0, 255),
                    (baseRgb[2] * mult).roundToInt().coerceIn(0, 255),
                  )
                }
                else -> {
                  therapyPhaseAccum += hz * dt
                  val phaseFrac = therapyPhaseAccum % 1.0
                  val isAlphaBand = hz in 7.5..12.5
                  val fuerza = if (isAlphaBand) 0.85 else 0.55
                  val pulsoBajo = if (isAlphaBand) 0.05 else 0.45
                  val pulso = if (phaseFrac < 0.5) 1.0 else pulsoBajo
                  var factor = (1.0 - fuerza) + (fuerza * pulso)
                  if (hz < 7.5 && factor < 0.35) factor = 0.35
                  val totalFactor = factor * mult
                  Triple(
                    (baseRgb[0] * totalFactor).roundToInt().coerceIn(0, 255),
                    (baseRgb[1] * totalFactor).roundToInt().coerceIn(0, 255),
                    (baseRgb[2] * totalFactor).roundToInt().coerceIn(0, 255),
                  )
                }
              }

            val luminance = (0.299 * r + 0.587 * g + 0.114 * b)
            val shortPhase =
              when {
                hz >= 12.0 -> "BETA"
                hz >= 8.0 -> "ALFA"
                hz >= 4.0 -> "THETA"
                else -> "DELTA"
              }

            _therapyState.update {
              it.copy(
                hzActual = hz,
                backgroundColor = Color(r, g, b),
                isDarkText = luminance > 152.0,
                colorLabel = "$shortPhase - ${"%.1f".format(hz)} Hz",
                rgbLabel = "RGB $r,$g,$b",
              )
            }
          }
          delay(16L)
        }
      }
  }

  fun pauseTherapySession() {
    val state = _therapyState.value
    if (!state.isActive || state.isPaused) return
    binauralEngine.pause()
    sessionExtraPlayer.pause()
    introVoiceManager.pause()
    _therapyState.update { it.copy(isPaused = true, phaseName = "⏸ PAUSADO") }
  }

  fun resumeTherapySession() {
    val state = _therapyState.value
    if (!state.isActive || !state.isPaused) return
    val elapsedAlready = state.totalSeconds - state.remainingSeconds
    therapyStartMs = System.currentTimeMillis() - (elapsedAlready * 1000L)
    therapyLastFrameMs = System.currentTimeMillis()
    binauralEngine.resume()
    introVoiceManager.resume()
    if (state.mode == PlaybackMode.MUSIC ||
      state.stage == TherapyStage.WELCOME ||
      state.stage == TherapyStage.VOICE_SOLO ||
      state.stage == TherapyStage.CLOSING
    ) {
      sessionExtraPlayer.resume()
    }
    val resumedPhase =
      if (state.isChakraSession && state.chakraFrequency != null) {
        when (state.chakraAudioStyle) {
          ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
            "${state.chakraFrequency.hz} Hz + ${state.binauralPreset.label}"
          ChakraAudioStyle.SOLFEGGIO_8D ->
            "8D ENVOLVENTE • ${state.chakraFrequency.hz} Hz"
          ChakraAudioStyle.PURE_SOLFEGGIO ->
            "TONO PURO • ${state.chakraFrequency.hz} Hz"
        }
      } else {
        val hz = state.hzActual
        when {
          hz >= 12.0 -> "BETA - Despierto"
          hz >= 8.0 -> "ALFA - Relajado"
          hz >= 4.0 -> "THETA - Soñando"
          else -> "DELTA - Dormido"
        }
      }
    _therapyState.update { it.copy(isPaused = false, phaseName = resumedPhase) }
  }

  fun stopTherapySession(completedNormally: Boolean = false) {
    val stateSnapshot = _therapyState.value
    val wasPatientPlan = activeSessionIsPatientPlan && stateSnapshot.isActive
    activeSessionIsPatientPlan = false

    sessionOrchestratorJob?.cancel()
    therapySecondsJob?.cancel()
    therapyFlickerJob?.cancel()
    voiceRepeatJob?.cancel()
    introVoiceJob?.cancel()
    sessionOrchestratorJob = null
    therapySecondsJob = null
    therapyFlickerJob = null
    voiceRepeatJob = null
    introVoiceJob = null
    introVoiceManager.stop()
    binauralEngine.setDucked(false)
    binauralEngine.stop()
    sessionExtraPlayer.stop()
    _introVoiceState.value = IntroVoiceUiState.Idle
    _therapyState.update {
      it.copy(
        isActive = false,
        isPaused = false,
        stage = TherapyStage.PROGRAM,
        lightMultiplier = 1.0f,
        isPatientPlanSession = false,
        patientPlanDoseLabel = null,
      )
    }

    if (wasPatientPlan && !stateSnapshot.isTestMode) {
      val total = stateSnapshot.totalSeconds.coerceAtLeast(1)
      val doneSecs = (total - stateSnapshot.remainingSeconds).coerceAtLeast(0)
      val fraction = doneSecs.toDouble() / total.toDouble()
      if (completedNormally || fraction >= 0.75) {
        val updated = patientPrescriptionManager.consumeOnePatientDose()
        _patientActivePlan.value = updated
        if (updated != null) {
          _userBanner.value =
            if (updated.dosesRemaining > 0) {
              "✅ ¡Sesión completada! Quedan ${updated.dosesRemaining} de ${updated.prescription.totalDoses}."
            } else {
              "🎉 ¡Completaste todas las sesiones de tu plan diario!"
            }
        }
      } else {
        _userBanner.value = "Sesión detenida antes de completarse: no se descontó tu sesión."
      }
    } else if (stateSnapshot.isActive && !wasPatientPlan && !stateSnapshot.isTestMode) {
      val total = stateSnapshot.totalSeconds.coerceAtLeast(1)
      val doneSecs = (total - stateSnapshot.remainingSeconds).coerceAtLeast(0)
      if (completedNormally || doneSecs >= 30) {
        val doneMinutes = (doneSecs / 60).coerceAtLeast(1)
        val modeLabel =
          when (stateSnapshot.mode) {
            PlaybackMode.VOICE -> "Con voz"
            PlaybackMode.MUSIC -> "Con música"
            PlaybackMode.SCREEN_ONLY -> "Solo luz + Hz"
          }
        val title =
          when {
            stateSnapshot.isVitalHarmonySession ->
              "Armonización Vital (${stateSnapshot.vitalJourneyMode.shortLabel})"
            stateSnapshot.isChakraSession -> {
              val freq = stateSnapshot.chakraFrequency
              if (freq != null) "${freq.orderLabel} (${freq.hz} Hz)"
              else "Sesión Chakras / Solfeggio"
            }
            else -> stateSnapshot.sessionType.title
          }
        val summary =
          buildString {
            append("Centro de sanación • $doneMinutes min • $modeLabel")
            if (stateSnapshot.isChakraSession) {
              append(" • ${stateSnapshot.chakraAudioStyle.title}")
            }
          }
        _pendingClinicSession.value =
          PendingClinicSession(
            title = title,
            summary = summary,
            durationMinutes = doneMinutes,
            createdAtMs = System.currentTimeMillis(),
          )
      }
    }
  }

  fun savePendingClinicSession(clientId: String, note: String) {
    val pending = _pendingClinicSession.value ?: return
    val client = _clients.value.firstOrNull { it.id == clientId } ?: return
    val updated =
      clientRecordStore.appendHistoryEntry(
        clientId,
        ClientHistoryEntry(
          title = pending.title,
          summary = pending.summary,
          note = note.trim(),
          createdAtMs = pending.createdAtMs,
          isQrPrescription = false,
        ),
      )
    _clients.value = updated
    _pendingClinicSession.value = null
    _userBanner.value = "✅ Sesión registrada en el historial de ${client.fullName}"
  }

  fun dismissPendingClinicSession() {
    _pendingClinicSession.value = null
  }

  private fun calculateHz(type: SessionType, prog: Double): Double =
    when (type) {
      SessionType.SUENIO ->
        when {
          prog < 0.25 -> 14.0 - (4.0 * prog / 0.25)
          prog < 0.55 -> 10.0 - (4.0 * (prog - 0.25) / 0.30)
          prog < 0.85 -> 6.0 - (4.0 * (prog - 0.55) / 0.30)
          else -> 2.0
        }
      SessionType.ESTRES ->
        when {
          prog < 0.25 -> 14.0 - (2.0 * prog / 0.25)
          prog < 0.50 -> 12.0 - (3.0 * (prog - 0.25) / 0.25)
          prog < 0.75 -> 9.0 - (3.0 * (prog - 0.50) / 0.25)
          else -> 6.0 + (4.0 * (prog - 0.75) / 0.25)
        }
      SessionType.BIENESTAR ->
        if (prog < 0.7) 12.0 - (3.0 * prog / 0.7) else 9.0 + (1.0 * (prog - 0.7) / 0.3)
    }

  private fun colorForHz(hz: Double): IntArray {
    val puntos =
      listOf(
        14.0 to intArrayOf(255, 248, 214),
        12.0 to intArrayOf(255, 205, 100),
        10.0 to intArrayOf(64, 224, 208),
        8.0 to intArrayOf(102, 187, 106),
        6.0 to intArrayOf(63, 81, 181),
        4.0 to intArrayOf(26, 35, 126),
        2.0 to intArrayOf(5, 8, 40),
      )
    if (hz >= 14.0) return puntos.first().second
    if (hz <= 2.0) return puntos.last().second
    for (i in 0 until puntos.size - 1) {
      val (hzA, colA) = puntos[i]
      val (hzB, colB) = puntos[i + 1]
      if (hz <= hzA && hz >= hzB) {
        val f = (hzA - hz) / (hzA - hzB)
        return intArrayOf(
          (colA[0] + (colB[0] - colA[0]) * f).roundToInt(),
          (colA[1] + (colB[1] - colA[1]) * f).roundToInt(),
          (colA[2] + (colB[2] - colA[2]) * f).roundToInt(),
        )
      }
    }
    return puntos.first().second
  }

  // --- AI Therapist Assistant ---

  fun sendAssistantMessage(rawPrompt: String) {
    val prompt = rawPrompt.trim()
    if (prompt.isEmpty() || _assistantState.value.isLoading) return

    val userMsg =
      AssistantChatMessage(
        id = UUID.randomUUID().toString(),
        isUser = true,
        text = prompt,
      )

    _assistantState.update { state ->
      val cleanedMessages =
        if (state.lastFailedPrompt == prompt) state.messages.filterNot { it.isError }
        else state.messages
      val alreadyEndsWithPrompt = cleanedMessages.lastOrNull()?.let { it.isUser && it.text == prompt } == true
      state.copy(
        messages = if (alreadyEndsWithPrompt) cleanedMessages else cleanedMessages + userMsg,
        isLoading = true,
        lastFailedPrompt = null,
      )
    }

    assistantJob?.cancel()
    assistantJob =
      viewModelScope.launch {
        try {
          val result =
            assistantEngine.sendMessage(
              userPrompt = prompt,
              customMantras = _customMantras.value,
              hasRecordedVoicesCount = _mantraVoiceSet.value.size,
            )
          val aiMsg =
            AssistantChatMessage(
              id = UUID.randomUUID().toString(),
              isUser = false,
              text = result.replyText,
              protocol = result.protocol,
            )
          _assistantState.update { state ->
            state.copy(
              messages = state.messages + aiMsg,
              isLoading = false,
              lastFailedPrompt = null,
            )
          }
        } catch (e: MissingGeminiApiKeyException) {
          Log.w("TutaKillaVM", "Missing GEMINI_API_KEY in BuildConfig", e)
          appendAssistantError(
            prompt = prompt,
            message = e.message ?: "Falta configurar GEMINI_API_KEY en Secrets.",
          )
        } catch (e: GeminiApiException) {
          Log.e("TutaKillaVM", "Gemini API returned HTTP ${e.httpCode}", e)
          appendAssistantError(
            prompt = prompt,
            message = e.message ?: "No se pudo conectar con Gemini (HTTP ${e.httpCode}).",
          )
        } catch (e: TimeoutCancellationException) {
          Log.e("TutaKillaVM", "AI therapist assistant timed out", e)
          appendAssistantError(
            prompt = prompt,
            message = "El servidor de IA tardó demasiado en responder. Toca Reintentar en unos segundos.",
          )
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e("TutaKillaVM", "AI therapist assistant failed", e)
          val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e::class.simpleName.orEmpty()
          appendAssistantError(
            prompt = prompt,
            message = "No se pudo obtener respuesta del Asistente IA: $detail\n\nVerifica tu conexión a internet e intenta de nuevo.",
          )
        }
      }
  }

  private fun appendAssistantError(
    prompt: String,
    message: String,
  ) {
    val errMsg =
      AssistantChatMessage(
        id = UUID.randomUUID().toString(),
        isUser = false,
        text = message,
        isError = true,
      )
    _assistantState.update { state ->
      state.copy(
        messages = state.messages + errMsg,
        isLoading = false,
        lastFailedPrompt = prompt,
      )
    }
  }

  fun resetAssistantChat() {
    assistantJob?.cancel()
    assistantEngine.resetConversation()
    _assistantState.value = TherapistAssistantUiState()
  }

  /**
   * Auto-fills every recommended parameter into the corresponding session screen without starting
   * playback automatically, so the therapist always reviews and presses Start manually.
   */
  fun applyRecommendedProtocol(protocol: RecommendedProtocol): RecommendedProgramType {
    stopPreviewPlayback()
    stopIntroVoice()
    refreshMantraAudioStatus()
    refreshTreatmentAudioStatus()

    when (protocol.programType) {
      RecommendedProgramType.CHAKRA -> {
        val freq = ChakraCatalog.findById(protocol.frequencyId)
        val mantraId =
          protocol.mantraId?.takeIf { id -> allMantras().any { it.id == id } }
            ?: ChakraCatalog.defaultMantraFor(freq).id
        _chakraConfig.value =
          ChakraSessionConfig(
            frequency = freq,
            audioStyle = protocol.audioStyle,
            binauralPreset = protocol.binauralPreset,
            spatial8DSpeed = protocol.spatial8DSpeed,
            durationMinutes = protocol.durationMinutes,
            voiceRepeatSeconds = protocol.voiceRepeatSeconds,
            selectedMantraId = mantraId,
          )
        _userBanner.value =
          "✨ Parámetros cargados (${freq.hz} Hz • ${protocol.durationMinutes} min). Revisa y pulsa Iniciar."
      }
      RecommendedProgramType.VITAL_HARMONY -> {
        _vitalConfig.value =
          VitalHarmonyConfig(
            journeyMode = protocol.vitalJourneyMode,
            minutesPerChakra = protocol.minutesPerChakra,
            audioStyle = protocol.audioStyle,
            binauralPreset = protocol.binauralPreset,
            spatial8DSpeed = protocol.spatial8DSpeed,
          )
        _userBanner.value =
          "✨ Armonización Vital configurada (${protocol.vitalJourneyMode.shortLabel}). Revisa y pulsa Iniciar."
      }
      RecommendedProgramType.TUTA_KILLA -> {
        selectSession(protocol.tutaKillaSession)
        _userBanner.value =
          "✨ ${protocol.tutaKillaSession.title} (${protocol.tutaKillaSession.subtitle}) listo para revisar e iniciar."
      }
    }
    return protocol.programType
  }

  /**
   * Loads one of the 10 pre-programmed 100% offline Quick Treatments into the target
   * configuration screen without starting playback automatically.
   */
  fun applyQuickTreatment(treatment: QuickTreatment): RecommendedProgramType {
    val result = applyRecommendedProtocol(treatment.toRecommendedProtocol())
    _userBanner.value =
      "⚡ Protocolo #${treatment.number} (${treatment.title}) listo. Revisa y pulsa Iniciar."
    return result
  }

  fun notifyAiProRequired() {
    _userBanner.value = "🔒 El Asistente Terapéutico IA es exclusivo del Plan PRO."
  }

  /**
   * Saves (or reuses) the AI-generated mantra for this consultation, links it to the protocol's
   * Solfeggio frequency, pre-configures ChakraConfig, and opens the Recording Studio directly
   * with the AI-suggested mantra text ready to read and record.
   */
  fun prepareAiSuggestedMantraForRecording(protocol: RecommendedProtocol): Boolean {
    stopPreviewPlayback()
    stopIntroVoice()
    refreshLicenseStatus()
    val status = _licenseStatus.value
    if (!status.canUseSessions || !status.canUseVoice) {
      _userBanner.value = "👑 Grabar tu voz con el Asistente IA es parte del Plan PRO."
      return false
    }

    val freq = ChakraCatalog.findById(protocol.frequencyId)
    val suggested = protocol.suggestedMantra
    val targetMantra: MantraItem =
      if (suggested != null && suggested.text.isNotBlank()) {
        val cleanText = suggested.text.trim()
        val existing =
          _customMantras.value.firstOrNull {
            it.text.trim().equals(cleanText, ignoreCase = true)
          }
        if (existing != null) {
          existing
        } else {
          val created =
            MantraItem(
              id = "custom_${System.currentTimeMillis()}",
              title = suggested.title.trim().ifEmpty { "Mantra sugerido IA" },
              bijaOrTag = suggested.tag.trim().ifEmpty { "IA MANTRA" }.uppercase().take(16),
              text = cleanText,
              meaning =
                suggested.meaning.trim().ifEmpty { "Mantra creado para acompañar esta sesión" },
              category = MantraCategory.CUSTOM,
              linkedFrequencyId = freq.id,
              accentColor = freq.color,
            )
          val updated = listOf(created) + _customMantras.value
          _customMantras.value = updated
          repository.saveCustomMantras(updated)
          refreshMantraAudioStatus()
          created
        }
      } else {
        findMantraById(
          protocol.mantraId ?: ChakraCatalog.defaultMantraFor(freq).id
        )
      }

    _chakraConfig.value =
      ChakraSessionConfig(
        frequency = freq,
        audioStyle = protocol.audioStyle,
        binauralPreset = protocol.binauralPreset,
        spatial8DSpeed = protocol.spatial8DSpeed,
        durationMinutes = protocol.durationMinutes,
        voiceRepeatSeconds = protocol.voiceRepeatSeconds,
        selectedMantraId = targetMantra.id,
      )
    openMantraStudio(targetMantra.id)
    return true
  }

  // --- Therapist Patient Plan Generator & Pack Credits ---

  fun refreshTherapistPackSummary() {
    _therapistPackSummary.value =
      patientPrescriptionManager.currentTherapistSummary(_licenseStatus.value.canUseAiAssistant)
  }

  fun notifyPatientPlanProRequired() {
    _userBanner.value = "👑 Enviar planes diarios por QR a usuarios es exclusivo del Plan PRO."
  }

  fun refreshClients() {
    val loaded = clientRecordStore.loadAll()
    _clients.value = loaded
    val currentLinkedId = _selectedClientForPlan.value?.id
    if (currentLinkedId != null) {
      _selectedClientForPlan.value = loaded.firstOrNull { it.id == currentLinkedId }
    }
  }

  fun saveClientRecord(record: ClientRecord) {
    val updated = clientRecordStore.save(record)
    _clients.value = updated
    if (_selectedClientForPlan.value?.id == record.id) {
      _selectedClientForPlan.value = updated.firstOrNull { it.id == record.id }
    }
    _userBanner.value = "✅ Ficha de ${record.fullName.trim()} guardada en este teléfono."
  }

  fun deleteClientRecord(clientId: String) {
    val updated = clientRecordStore.delete(clientId)
    _clients.value = updated
    if (_selectedClientForPlan.value?.id == clientId) {
      _selectedClientForPlan.value = null
    }
    _userBanner.value = "Ficha eliminada."
  }

  fun addClientSessionNote(clientId: String, title: String, note: String) {
    val entry =
      ClientHistoryEntry(
        title = title.ifBlank { "Sesión en consulta" },
        note = note,
        createdAtMs = System.currentTimeMillis(),
        isQrPrescription = false,
      )
    val updated = clientRecordStore.appendHistoryEntry(clientId, entry)
    _clients.value = updated
    if (_selectedClientForPlan.value?.id == clientId) {
      _selectedClientForPlan.value = updated.firstOrNull { it.id == clientId }
    }
    _userBanner.value = "📝 Nota agregada al historial."
  }

  fun selectClientForPlan(client: ClientRecord?) {
    _selectedClientForPlan.value = client
    _draftPrescription.value =
      _draftPrescription.value.copy(
        patientName = client?.fullName.orEmpty(),
      )
  }

  fun clearPatientPlanDraftSelection(keepSelectedClient: Boolean = false) {
    refreshTherapistPackSummary()
    refreshClients()
    if (!keepSelectedClient) {
      _selectedClientForPlan.value = null
    }
    _selectedPrescriptionSource.value = null
  }

  fun preparePatientPlanDraftFromChakra() {
    refreshTherapistPackSummary()
    val cfg = _chakraConfig.value
    val mantra = findMantraById(cfg.selectedMantraId)
    val summary = _therapistPackSummary.value
    _draftPrescription.value =
      PatientPrescription(
        rxId = "DRAFT_${System.currentTimeMillis()}",
        patientName = _selectedClientForPlan.value?.fullName.orEmpty(),
        therapistName = summary.therapistName,
        therapistWhatsapp = summary.therapistWhatsapp,
        title = "${cfg.frequency.hz} Hz • ${cfg.frequency.spanishName}",
        programType = RecommendedProgramType.CHAKRA,
        frequencyId = cfg.frequency.id,
        audioStyle = cfg.audioStyle,
        binauralPreset = cfg.binauralPreset,
        spatial8DSpeed = cfg.spatial8DSpeed,
        durationMinutes = cfg.durationMinutes,
        voiceRepeatSeconds = cfg.voiceRepeatSeconds,
        mantraTitle = mantra.title.take(42),
        mantraText = mantra.text,
        guidanceNote =
          if (cfg.audioStyle == ChakraAudioStyle.PURE_SOLFEGGIO) {
            "Aplicar 1 vez al día en calma con ojos cerrados."
          } else {
            "Aplicar 1 vez al día con audífonos en ambiente tranquilo."
          },
        totalDoses = 5,
        validDays = 0,
      )
    _selectedPrescriptionSource.value = PrescriptionSourceTab.CHAKRAS
  }

  fun preparePatientPlanDraftFromVital() {
    refreshTherapistPackSummary()
    val cfg = _vitalConfig.value
    val summary = _therapistPackSummary.value
    _draftPrescription.value =
      PatientPrescription(
        rxId = "DRAFT_${System.currentTimeMillis()}",
        patientName = _selectedClientForPlan.value?.fullName.orEmpty(),
        therapistName = summary.therapistName,
        therapistWhatsapp = summary.therapistWhatsapp,
        title = "Armonización Vital • ${cfg.journeyMode.shortLabel}",
        programType = RecommendedProgramType.VITAL_HARMONY,
        vitalJourneyMode = cfg.journeyMode,
        audioStyle = cfg.audioStyle,
        binauralPreset = cfg.binauralPreset,
        spatial8DSpeed = cfg.spatial8DSpeed,
        durationMinutes = cfg.minutesPerChakra,
        voiceRepeatSeconds = 45,
        mantraTitle = "Mantra de Armonización Vital",
        mantraText = "Respiro luz, equilibrio y paz en cada centro de mi cuerpo.",
        guidanceNote =
          if (cfg.audioStyle == ChakraAudioStyle.PURE_SOLFEGGIO) {
            "Recibir sentado o recostado 1 vez al día sin interrupciones."
          } else {
            "Recibir con audífonos en calma 1 vez al día."
          },
        totalDoses = 5,
        validDays = 0,
      )
    _selectedPrescriptionSource.value = PrescriptionSourceTab.VITAL_HARMONY
  }

  fun preparePatientPlanDraftFromTutaKilla() {
    refreshTherapistPackSummary()
    val session = _activeSession.value
    val summary = _therapistPackSummary.value
    val aff = TutaKillaAffirmations.forToday(session)
    _draftPrescription.value =
      PatientPrescription(
        rxId = "DRAFT_${System.currentTimeMillis()}",
        patientName = _selectedClientForPlan.value?.fullName.orEmpty(),
        therapistName = summary.therapistName,
        therapistWhatsapp = summary.therapistWhatsapp,
        title = session.title,
        programType = RecommendedProgramType.TUTA_KILLA,
        tutaKillaSession = session,
        audioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
        durationMinutes = session.durationMinutes,
        voiceRepeatSeconds = 45,
        mantraTitle = "Frase guía ${session.labelShort}",
        mantraText = aff.text,
        guidanceNote = "Usar audífonos en habitación oscura al acostarse o descansar.",
        totalDoses = 7,
        validDays = 0,
      )
    _selectedPrescriptionSource.value = PrescriptionSourceTab.TUTA_KILLA
  }

  fun loadQuickTreatmentIntoPrescriptionDraft(qt: QuickTreatment) {
    refreshTherapistPackSummary()
    val summary = _therapistPackSummary.value
    val freq = ChakraCatalog.findById(qt.frequencyId)
    val mantra =
      qt.mantraId?.let { id -> allMantras().firstOrNull { it.id == id } }
        ?: ChakraCatalog.defaultMantraFor(freq)
    _draftPrescription.value =
      PatientPrescription(
        rxId = "DRAFT_${System.currentTimeMillis()}",
        patientName = _draftPrescription.value.patientName,
        therapistName = summary.therapistName,
        therapistWhatsapp = summary.therapistWhatsapp,
        title = qt.title.take(48),
        programType =
          when (qt.programKind) {
            com.example.model.QuickProgramKind.CHAKRA_SOLFEGGIO -> RecommendedProgramType.CHAKRA
            com.example.model.QuickProgramKind.VITAL_HARMONY -> RecommendedProgramType.VITAL_HARMONY
            com.example.model.QuickProgramKind.TUTA_KILLA -> RecommendedProgramType.TUTA_KILLA
          },
        frequencyId = qt.frequencyId,
        vitalJourneyMode = qt.vitalJourneyMode,
        tutaKillaSession = qt.tutaKillaSession,
        audioStyle = qt.audioStyle,
        binauralPreset = qt.binauralPreset,
        spatial8DSpeed = qt.spatial8DSpeed,
        durationMinutes =
          if (qt.programKind == com.example.model.QuickProgramKind.VITAL_HARMONY) qt.minutesPerChakra
          else qt.durationMinutes,
        voiceRepeatSeconds = qt.voiceRepeatSeconds,
        mantraTitle = mantra.title.take(42),
        mantraText = mantra.text,
        guidanceNote = qt.patientGuidance.take(140),
        totalDoses = _draftPrescription.value.totalDoses,
        validDays = _draftPrescription.value.validDays,
      )
    _selectedPrescriptionSource.value = PrescriptionSourceTab.QUICK_BASE
  }

  fun saveTherapistProfile(name: String, whatsapp: String) {
    patientPrescriptionManager.updateTherapistProfile(name, whatsapp)
    refreshTherapistPackSummary()
  }

  fun issuePatientPrescription(draft: PatientPrescription) {
    when (val res = patientPrescriptionManager.issuePrescription(draft)) {
      is IssuePrescriptionResult.Success -> {
        refreshTherapistPackSummary()
        _latestIssuedCode.value = res.encodedCode
        _latestIssuedRecord.value =
          GeneratedPrescriptionRecord(
            rxId = res.prescription.rxId,
            encodedCode = res.encodedCode,
            patientName = res.prescription.patientName.ifBlank { "Consultante" },
            title = res.prescription.title,
            totalDoses = res.prescription.totalDoses,
            validDays = res.prescription.validDays,
            createdAtMs = res.prescription.issuedAtMs,
          )
        _latestIssuedClientPhone.value = _selectedClientForPlan.value?.phone.orEmpty().trim()
        _latestIssuedClientSafetyNote.value = buildClientSafetyNote(_selectedClientForPlan.value)
        _selectedClientForPlan.value?.let { linkedClient ->
          val updated =
            clientRecordStore.appendHistoryEntry(
              linkedClient.id,
              ClientHistoryEntry(
                rxId = res.prescription.rxId,
                title = res.prescription.title,
                summary = res.prescription.technicalSummary,
                totalDoses = res.prescription.totalDoses,
                validDays = res.prescription.validDays,
                note = res.prescription.guidanceNote,
                createdAtMs = res.prescription.issuedAtMs,
                isQrPrescription = true,
              ),
            )
          _clients.value = updated
        }
        _userBanner.value =
          "✅ QR de usuario generado (${res.prescription.totalDoses} sesiones). Saldo: ${res.creditsRemaining}"
      }
      is IssuePrescriptionResult.InsufficientCredits -> {
        _packRechargeFeedback.value = false to res.message
      }
    }
  }

  fun redeemPackCode(rawCode: String) {
    val devCode = _licenseStatus.value.deviceCode
    when (val res = patientPrescriptionManager.redeemPackCode(rawCode, devCode)) {
      is PackRechargeResult.Activated -> {
        refreshTherapistPackSummary()
        _packRechargeFeedback.value = true to res.message
        _userBanner.value = res.message
      }
      is PackRechargeResult.Rejected -> {
        _packRechargeFeedback.value = false to res.message
      }
    }
  }

  fun clearPackRechargeFeedback() {
    _packRechargeFeedback.value = null
  }

  fun selectIssuedHistoryRecord(record: GeneratedPrescriptionRecord) {
    _latestIssuedCode.value = record.encodedCode
    _latestIssuedRecord.value = record
    val matchedClient =
      _clients.value.firstOrNull { client ->
        client.history.any { it.rxId == record.rxId }
      }
        ?: _clients.value.firstOrNull { client ->
          record.patientName.isNotBlank() &&
            !record.patientName.equals("Consultante", ignoreCase = true) &&
            client.fullName.equals(record.patientName.trim(), ignoreCase = true)
        }
    _latestIssuedClientPhone.value = matchedClient?.phone.orEmpty().trim()
    _latestIssuedClientSafetyNote.value = buildClientSafetyNote(matchedClient)
  }

  fun clearIssuedPrescriptionModal(clearSelection: Boolean = true) {
    val hadIssuedCode = _latestIssuedCode.value != null
    _latestIssuedCode.value = null
    _latestIssuedRecord.value = null
    _latestIssuedClientPhone.value = ""
    _latestIssuedClientSafetyNote.value = ""
    if (clearSelection && hadIssuedCode) {
      _selectedClientForPlan.value = null
      _selectedPrescriptionSource.value = null
    }
  }

  private fun buildClientSafetyNote(client: ClientRecord?): String {
    if (client == null) return ""
    val tips = mutableListOf<String>()
    if (client.lightSensitivityEpilepsy) {
      tips += "realizar con los ojos cerrados o solo escuchando el audio suave (sensibilidad a la luz)"
    }
    if (client.audioSensitivityTinnitus) {
      tips += "usar volumen bajo y cómodo"
    }
    if (client.pregnancyOrPacemaker) {
      tips += "mantener intensidad suave sin vibración directa sobre el cuerpo"
    }
    return tips.joinToString("; ")
  }

  // --- Patient Mode State, Voice Mantra Recording & Session Launcher ---

  fun refreshPatientPlanState() {
    val plan = patientPrescriptionManager.currentPatientPlan()
    _patientActivePlan.value = plan
    _isPatientModePreferred.value = patientPrescriptionManager.isPatientModePreferred()
    val hasVoice = plan?.let { repository.hasMantraVoice(it.prescription.voiceStorageKey) } ?: false
    _patientVoiceReady.value = hasVoice
    _patientVoiceStudioState.update {
      it.copy(
        mantraId = plan?.prescription?.voiceStorageKey ?: "",
        phase = if (hasVoice) StudioPhase.SAVED else StudioPhase.READY,
        hasExistingVoice = hasVoice,
        errorMessage = null,
      )
    }
  }

  fun enterPatientMode() {
    stopPreviewPlayback()
    stopIntroVoice()
    patientPrescriptionManager.setPatientModePreferred(true)
    refreshPatientPlanState()
  }

  fun exitPatientModeToTherapist() {
    closePatientVoiceStudioIfActive()
    patientPrescriptionManager.setPatientModePreferred(false)
    _isPatientModePreferred.value = false
  }

  fun activatePatientPrescriptionCode(rawInput: String) {
    when (val res = patientPrescriptionManager.activatePatientPrescription(rawInput)) {
      is ActivatePatientPlanResult.Success -> {
        refreshPatientPlanState()
        _patientActivationFeedback.value = true to res.message
        _userBanner.value = res.message
      }
      is ActivatePatientPlanResult.Rejected -> {
        _patientActivationFeedback.value = false to res.message
        _userBanner.value = res.message
      }
    }
  }

  fun clearPatientActivationFeedback() {
    _patientActivationFeedback.value = null
  }

  fun startPatientVoiceRecording() {
    val plan = _patientActivePlan.value ?: return
    stopPreviewPlayback()
    stopIntroVoice()
    stopQuickTonePreview()
    val storageKey = plan.prescription.voiceStorageKey
    val tempFile = repository.tempVoiceFile()
    val result = recorder.startRecording(tempFile)
    if (result.isFailure) {
      _patientVoiceStudioState.update {
        it.copy(
          phase = if (repository.hasMantraVoice(storageKey)) StudioPhase.SAVED else StudioPhase.READY,
          errorMessage = "No se pudo activar el micrófono. Intenta nuevamente.",
        )
      }
      return
    }

    val startMs = System.currentTimeMillis()
    _patientVoiceStudioState.update {
      it.copy(
        mantraId = storageKey,
        phase = StudioPhase.RECORDING,
        elapsedMs = 0L,
        amplitudes = List(28) { 0.08f },
        errorMessage = null,
        statusMessage = "Lee el mantra en voz tranquila...",
      )
    }

    recordingTickerJob?.cancel()
    recordingTickerJob =
      viewModelScope.launch {
        while (isActive && _patientVoiceStudioState.value.phase == StudioPhase.RECORDING) {
          val amp = recorder.getNormalizedAmplitude()
          val elapsed = System.currentTimeMillis() - startMs
          _patientVoiceStudioState.update { st ->
            st.copy(elapsedMs = elapsed, amplitudes = st.amplitudes.drop(1) + amp)
          }
          delay(65L)
        }
      }
  }

  fun stopAndSavePatientVoiceRecording() {
    if (_patientVoiceStudioState.value.phase != StudioPhase.RECORDING) return
    recordingTickerJob?.cancel()
    recordingTickerJob = null

    val stopRes = recorder.stopRecording()
    val storageKey = _patientActivePlan.value?.prescription?.voiceStorageKey ?: ""
    if (stopRes.isFailure || storageKey.isEmpty()) {
      repository.discardTempRecording()
      val exists = storageKey.isNotEmpty() && repository.hasMantraVoice(storageKey)
      _patientVoiceStudioState.update {
        it.copy(
          phase = if (exists) StudioPhase.SAVED else StudioPhase.READY,
          errorMessage = "La grabación fue muy corta. Intenta hablar al menos 1 segundo.",
        )
      }
      return
    }

    repository
      .commitTempMantraRecording(storageKey)
      .onSuccess {
        _patientVoiceReady.value = true
        _patientVoiceStudioState.update {
          it.copy(
            mantraId = storageKey,
            phase = StudioPhase.SAVED,
            hasExistingVoice = true,
            errorMessage = null,
            statusMessage = "✅ ¡Voz guardada y nivelada en tu teléfono!",
          )
        }
        _userBanner.value = "✅ Tu mantra quedó grabado y nivelado en tu celular."
      }
      .onFailure { err ->
        repository.discardTempRecording()
        val exists = repository.hasMantraVoice(storageKey)
        _patientVoiceStudioState.update {
          it.copy(
            phase = if (exists) StudioPhase.SAVED else StudioPhase.READY,
            errorMessage = err.message ?: "No se pudo guardar la grabación.",
          )
        }
      }
  }

  fun cancelPatientVoiceRecording() {
    recordingTickerJob?.cancel()
    recordingTickerJob = null
    recorder.stopAndRelease()
    repository.discardTempRecording()
    val storageKey = _patientActivePlan.value?.prescription?.voiceStorageKey.orEmpty()
    val exists = storageKey.isNotEmpty() && repository.hasMantraVoice(storageKey)
    _patientVoiceReady.value = exists
    _patientVoiceStudioState.update {
      it.copy(phase = if (exists) StudioPhase.SAVED else StudioPhase.READY, elapsedMs = 0L)
    }
  }

  fun togglePatientVoicePreview() {
    val storageKey = _patientActivePlan.value?.prescription?.voiceStorageKey ?: return
    if (_patientVoiceStudioState.value.isPlayingPreview) {
      stopPreviewPlayback()
      return
    }
    val file = repository.mantraVoiceFile(storageKey)
    if (!file.exists() || file.length() <= 44L) return
    stopPreviewPlayback()
    _patientVoiceStudioState.update { it.copy(isPlayingPreview = true, previewProgress = 0f, errorMessage = null) }
    previewTickerJob =
      viewModelScope.launch {
        withContext(Dispatchers.IO) { AudioDspProcessor.boostExistingVoiceIfQuiet(file) }
        if (!isActive || !_patientVoiceStudioState.value.isPlayingPreview) return@launch
        previewPlayer.playFile(
          file = file,
          volume = 1.0f,
          looping = false,
          onCompletion = {
            previewTickerJob?.cancel()
            _patientVoiceStudioState.update { it.copy(isPlayingPreview = false, previewProgress = 0f) }
          },
          onError = { err ->
            previewTickerJob?.cancel()
            _patientVoiceStudioState.update { it.copy(isPlayingPreview = false, errorMessage = err) }
          },
        )
        while (isActive && _patientVoiceStudioState.value.isPlayingPreview) {
          _patientVoiceStudioState.update { it.copy(previewProgress = previewPlayer.progressFraction()) }
          delay(100L)
        }
      }
  }

  fun showPatientMicPermissionHelp(permanentlyDenied: Boolean) {
    _patientVoiceStudioState.update {
      it.copy(
        phase = StudioPhase.PERMISSION_NEEDED,
        isPermissionPermanentlyDenied = permanentlyDenied,
        errorMessage = null,
      )
    }
  }

  fun dismissPatientMicPermissionHelp() {
    val storageKey = _patientActivePlan.value?.prescription?.voiceStorageKey.orEmpty()
    val exists = storageKey.isNotEmpty() && repository.hasMantraVoice(storageKey)
    _patientVoiceStudioState.update {
      it.copy(phase = if (exists) StudioPhase.SAVED else StudioPhase.READY, errorMessage = null)
    }
  }

  fun closePatientVoiceStudioIfActive() {
    if (_patientVoiceStudioState.value.phase == StudioPhase.RECORDING) {
      cancelPatientVoiceRecording()
    }
    stopPreviewPlayback()
  }

  fun startPatientPlanSession(): Boolean {
    closePatientVoiceStudioIfActive()
    stopQuickTonePreview()
    val plan = patientPrescriptionManager.currentPatientPlan()
    if (plan == null || plan.isLocked()) {
      _patientActivePlan.value = plan
      _userBanner.value = "Tu ciclo de sesiones concluyó. Renueva con tu naturópata para continuar."
      return false
    }

    val rx = plan.prescription
    val voiceKey = rx.voiceStorageKey
    val hasVoice = repository.hasMantraVoice(voiceKey)
    val voiceFile = if (hasVoice) repository.mantraVoiceFile(voiceKey) else null
    val mode = if (hasVoice) PlaybackMode.VOICE else PlaybackMode.SCREEN_ONLY
    val doseLabel = "Sesión #${plan.nextDoseNumber} de ${rx.totalDoses} • ${rx.therapistName}"
    val customMantraObj =
      rx.mantraText.trim().takeIf { it.isNotEmpty() }?.let { text ->
        MantraItem(
          id = voiceKey,
          title = rx.mantraTitle.ifBlank { rx.title },
          bijaOrTag = "MI MANTRA",
          text = text,
          meaning = rx.guidanceNote,
          category = MantraCategory.CUSTOM,
          linkedFrequencyId = rx.frequencyId,
          accentColor = Color(0xFFF5D36F),
        )
      }

    activeSessionIsPatientPlan = true

    when (rx.programType) {
      RecommendedProgramType.CHAKRA -> {
        val freq = ChakraCatalog.findById(rx.frequencyId)
        val totalSecs = rx.durationMinutes.coerceIn(1, 60) * 60
        val isBinaural = rx.audioStyle == ChakraAudioStyle.SOLFEGGIO_BINAURAL
        val beatHz = if (isBinaural) rx.binauralPreset.beatHz else 0.0
        val leftHz = if (isBinaural) freq.hz - (beatHz / 2.0) else freq.hz.toDouble()
        val rightHz = if (isBinaural) freq.hz + (beatHz / 2.0) else freq.hz.toDouble()
        val phaseLabel =
          when (rx.audioStyle) {
            ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "${freq.hz} Hz + ${rx.binauralPreset.label}"
            ChakraAudioStyle.SOLFEGGIO_8D -> "8D ENVOLVENTE • ${freq.hz} Hz"
            ChakraAudioStyle.PURE_SOLFEGGIO -> "TONO PURO • ${freq.hz} Hz"
          }

        therapyStartMs = System.currentTimeMillis()
        therapyLastFrameMs = therapyStartMs
        therapyPhaseAccum = 0.0
        smoothBaseR = freq.rgb[0].toDouble()
        smoothBaseG = freq.rgb[1].toDouble()
        smoothBaseB = freq.rgb[2].toDouble()

        _therapyState.value =
          TherapySessionState(
            isActive = true,
            isPaused = false,
            isTestMode = false,
            isChakraSession = true,
            isVitalHarmonySession = false,
            chakraFrequency = freq,
            chakraAudioStyle = rx.audioStyle,
            binauralPreset = rx.binauralPreset,
            spatial8DSpeed = rx.spatial8DSpeed,
            activeMantra = customMantraObj ?: ChakraCatalog.defaultMantraFor(freq),
            voiceRepeatSeconds = rx.voiceRepeatSeconds,
            mode = mode,
            totalSeconds = totalSecs,
            remainingSeconds = totalSecs,
            hzActual = if (isBinaural) beatHz else freq.hz.toDouble(),
            leftFreqHz = leftHz,
            rightFreqHz = rightHz,
            phaseName = phaseLabel,
            colorLabel = "${freq.orderLabel} · ${freq.bijaMantra}",
            rgbLabel = "RGB ${freq.rgb[0]},${freq.rgb[1]},${freq.rgb[2]}",
            backgroundColor = Color(14, 14, 24),
            isDarkText = false,
            stage = TherapyStage.WELCOME,
            lightMultiplier = 0.05f,
            isPatientPlanSession = true,
            patientPlanDoseLabel = doseLabel,
          )

        when (rx.audioStyle) {
          ChakraAudioStyle.SOLFEGGIO_8D ->
            binauralEngine.startSolfeggio8D(
              freq.hz.toDouble(),
              rx.spatial8DSpeed.cycleSeconds,
              startSilently = true,
            )
          ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
            binauralEngine.startSolfeggio(freq.hz.toDouble(), beatHz, startSilently = true)
          ChakraAudioStyle.PURE_SOLFEGGIO ->
            binauralEngine.startSolfeggio(freq.hz.toDouble(), 0.0, startSilently = true)
        }

        startChakraFlickerLoop()
        launchUnifiedTreatmentFlow(
          introKey = IntroVoiceKey.forChakra(rx.audioStyle, isVitalJourney = false),
          voiceFile = voiceFile,
          voiceRepeatSeconds = rx.voiceRepeatSeconds,
          musicFile = null,
          startCountdownLoop = { startChakraCountdownLoop() },
        )
        return true
      }

      RecommendedProgramType.VITAL_HARMONY -> {
        val sequence = rx.vitalJourneyMode.sequence()
        if (sequence.isEmpty()) {
          activeSessionIsPatientPlan = false
          return false
        }
        val firstFreq = sequence.first()
        val stageSeconds = rx.durationMinutes.coerceIn(1, 5) * 60
        val totalSecs = stageSeconds * sequence.size
        val isBinaural = rx.audioStyle == ChakraAudioStyle.SOLFEGGIO_BINAURAL
        val beatHz = if (isBinaural) rx.binauralPreset.beatHz else 0.0
        val leftHz = if (isBinaural) firstFreq.hz - (beatHz / 2.0) else firstFreq.hz.toDouble()
        val rightHz = if (isBinaural) firstFreq.hz + (beatHz / 2.0) else firstFreq.hz.toDouble()
        val phaseLabel =
          when (rx.audioStyle) {
            ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "${firstFreq.hz} Hz + ${rx.binauralPreset.label}"
            ChakraAudioStyle.SOLFEGGIO_8D -> "8D ENVOLVENTE • ${firstFreq.hz} Hz"
            ChakraAudioStyle.PURE_SOLFEGGIO -> "TONO PURO • ${firstFreq.hz} Hz"
          }

        therapyStartMs = System.currentTimeMillis()
        therapyLastFrameMs = therapyStartMs
        therapyPhaseAccum = 0.0
        smoothBaseR = firstFreq.rgb[0].toDouble()
        smoothBaseG = firstFreq.rgb[1].toDouble()
        smoothBaseB = firstFreq.rgb[2].toDouble()

        _therapyState.value =
          TherapySessionState(
            isActive = true,
            isPaused = false,
            isTestMode = false,
            isChakraSession = true,
            isVitalHarmonySession = true,
            vitalJourneyMode = rx.vitalJourneyMode,
            vitalSequence = sequence,
            vitalCurrentIndex = 0,
            vitalStageRemainingSeconds = stageSeconds,
            vitalStageDurationSeconds = stageSeconds,
            chakraFrequency = firstFreq,
            chakraAudioStyle = rx.audioStyle,
            binauralPreset = rx.binauralPreset,
            spatial8DSpeed = rx.spatial8DSpeed,
            activeMantra = customMantraObj ?: ChakraCatalog.defaultMantraFor(firstFreq),
            voiceRepeatSeconds = rx.voiceRepeatSeconds,
            mode = mode,
            totalSeconds = totalSecs,
            remainingSeconds = totalSecs,
            hzActual = if (isBinaural) beatHz else firstFreq.hz.toDouble(),
            leftFreqHz = leftHz,
            rightFreqHz = rightHz,
            phaseName = phaseLabel,
            colorLabel = "Armonización Vital • 1/${sequence.size} · ${firstFreq.bijaMantra}",
            rgbLabel = "RGB ${firstFreq.rgb[0]},${firstFreq.rgb[1]},${firstFreq.rgb[2]}",
            backgroundColor = Color(14, 14, 24),
            isDarkText = false,
            stage = TherapyStage.WELCOME,
            lightMultiplier = 0.05f,
            isPatientPlanSession = true,
            patientPlanDoseLabel = doseLabel,
          )

        when (rx.audioStyle) {
          ChakraAudioStyle.SOLFEGGIO_8D ->
            binauralEngine.startSolfeggio8D(
              firstFreq.hz.toDouble(),
              rx.spatial8DSpeed.cycleSeconds,
              startSilently = true,
            )
          ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
            binauralEngine.startSolfeggio(firstFreq.hz.toDouble(), beatHz, startSilently = true)
          ChakraAudioStyle.PURE_SOLFEGGIO ->
            binauralEngine.startSolfeggio(firstFreq.hz.toDouble(), 0.0, startSilently = true)
        }

        startChakraFlickerLoop()
        launchUnifiedTreatmentFlow(
          introKey = IntroVoiceKey.forChakra(rx.audioStyle, isVitalJourney = true),
          voiceFile = voiceFile,
          voiceRepeatSeconds = rx.voiceRepeatSeconds,
          musicFile = null,
          startCountdownLoop = { startChakraCountdownLoop() },
        )
        return true
      }

      RecommendedProgramType.TUTA_KILLA -> {
        val totalSecs = rx.tutaKillaSession.durationMinutes * 60
        val affirmation = TutaKillaAffirmations.forToday(rx.tutaKillaSession)
        therapyStartMs = System.currentTimeMillis()
        therapyLastFrameMs = therapyStartMs
        therapyPhaseAccum = 0.0

        _therapyState.value =
          TherapySessionState(
            isActive = true,
            isPaused = false,
            isTestMode = false,
            isChakraSession = false,
            sessionType = rx.tutaKillaSession,
            activeMantra = customMantraObj,
            voiceRepeatSeconds = rx.voiceRepeatSeconds,
            mode = mode,
            totalSeconds = totalSecs,
            remainingSeconds = totalSecs,
            hzActual = 14.0,
            leftFreqHz = 200.0,
            rightFreqHz = 214.0,
            phaseName = "BETA - Despierto",
            colorLabel = "BETA - 14.0 Hz",
            rgbLabel = "RGB 255,248,214",
            backgroundColor = Color(14, 14, 24),
            isDarkText = false,
            todayAffirmation = affirmation,
            stage = TherapyStage.WELCOME,
            lightMultiplier = 0.05f,
            isPatientPlanSession = true,
            patientPlanDoseLabel = doseLabel,
          )

        binauralEngine.start(14.0, startSilently = true)
        startTutaKillaFlickerLoop()
        launchUnifiedTreatmentFlow(
          introKey = IntroVoiceKey.TUTA_KILLA_BINAURAL,
          voiceFile = voiceFile,
          voiceRepeatSeconds = rx.voiceRepeatSeconds,
          musicFile = null,
          startCountdownLoop = { startTutaKillaCountdownLoop() },
        )
        return true
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    assistantJob?.cancel()
    sessionOrchestratorJob?.cancel()
    recordingTickerJob?.cancel()
    previewTickerJob?.cancel()
    therapySecondsJob?.cancel()
    therapyFlickerJob?.cancel()
    voiceRepeatJob?.cancel()
    quickToneJob?.cancel()
    introVoiceJob?.cancel()
    recorder.stopAndRelease()
    previewPlayer.stop()
    sessionExtraPlayer.stop()
    introVoiceManager.release()
    binauralEngine.release()
  }
}
