package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayerManager
import com.example.audio.BinauralEngine
import com.example.audio.IntroVoiceUiState
import com.example.audio.SessionIntroVoiceManager
import com.example.audio.VoiceRecorderManager
import com.example.data.AudioRepository
import com.example.licensing.ActivationResult
import com.example.licensing.LicenseManager
import com.example.licensing.LicenseStatus
import com.example.licensing.UpdateCheckResult
import com.example.licensing.UpdateChecker
import com.example.model.BinauralWavePreset
import com.example.model.ChakraAudioStyle
import com.example.model.ChakraCatalog
import com.example.model.ChakraFrequency
import com.example.model.DailyAffirmation
import com.example.model.IntroVoiceKey
import com.example.model.MantraCategory
import com.example.model.MantraItem
import com.example.model.PlaybackMode
import com.example.model.SessionType
import com.example.model.Spatial8DSpeed
import com.example.model.TutaKillaAffirmations
import com.example.model.VitalJourneyMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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

  private val _licenseStatus = MutableStateFlow(licenseManager.currentStatus())
  val licenseStatus: StateFlow<LicenseStatus> = _licenseStatus.asStateFlow()

  private val _activationFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
  val activationFeedback: StateFlow<Pair<Boolean, String>?> = _activationFeedback.asStateFlow()

  private val _updateResult = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
  val updateResult: StateFlow<UpdateCheckResult> = _updateResult.asStateFlow()

  private val _qrTestUrl =
    MutableStateFlow(
      prefs.getString("qr_test_url", null)?.takeIf { it.isNotBlank() }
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

  // --- Shared Audio Preview, Recording Studio & Active Session State ---
  private val _previewState = MutableStateFlow(PreviewPlaybackState())
  val previewState: StateFlow<PreviewPlaybackState> = _previewState.asStateFlow()

  private val _studioState = MutableStateFlow(RecordingStudioState())
  val studioState: StateFlow<RecordingStudioState> = _studioState.asStateFlow()

  private val _therapyState = MutableStateFlow(TherapySessionState())
  val therapyState: StateFlow<TherapySessionState> = _therapyState.asStateFlow()

  private val _userBanner = MutableStateFlow<String?>(null)
  val userBanner: StateFlow<String?> = _userBanner.asStateFlow()

  private var recordingTickerJob: Job? = null
  private var previewTickerJob: Job? = null
  private var therapyFlickerJob: Job? = null
  private var therapySecondsJob: Job? = null
  private var voiceRepeatJob: Job? = null
  private var quickToneJob: Job? = null
  private var introVoiceJob: Job? = null

  private var therapyStartMs: Long = 0L
  private var therapyPhaseAccum: Double = 0.0
  private var therapyLastFrameMs: Long = 0L
  private var smoothBaseR: Double = 255.0
  private var smoothBaseG: Double = 216.0
  private var smoothBaseB: Double = 53.0

  init {
    refreshMantraAudioStatus()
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

  fun updateQrTestUrl(url: String) {
    _qrTestUrl.value = url
    prefs.edit().putString("qr_test_url", url).apply()
  }

  fun clearBanner() {
    _userBanner.value = null
  }

  fun refreshLicenseStatus() {
    _licenseStatus.value = licenseManager.currentStatus()
  }

  fun activateLicenseCode(rawCode: String) {
    when (val res = licenseManager.activateCode(rawCode)) {
      is ActivationResult.Activated -> {
        _licenseStatus.value = res.status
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
        _mantraStudioState.update {
          it.copy(
            phase = StudioPhase.SAVED,
            hasExistingVoice = true,
            errorMessage = null,
            statusMessage = "✅ ¡Listo! Tu voz del mantra quedó guardada.",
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
    previewTickerJob =
      viewModelScope.launch {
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
        backgroundColor = freq.color,
        isDarkText = freq.isLightColor,
      )

    when (cfg.audioStyle) {
      ChakraAudioStyle.SOLFEGGIO_8D ->
        binauralEngine.startSolfeggio8D(freq.hz.toDouble(), cfg.spatial8DSpeed.cycleSeconds)
      ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
        binauralEngine.startSolfeggio(freq.hz.toDouble(), beatHz)
      ChakraAudioStyle.PURE_SOLFEGGIO ->
        binauralEngine.startSolfeggio(freq.hz.toDouble(), 0.0)
    }

    if (mode == PlaybackMode.MUSIC && musicFile != null) {
      sessionExtraPlayer.playFile(file = musicFile, volume = 0.50f, looping = true)
    }

    val introKey = IntroVoiceKey.forChakra(cfg.audioStyle, isVitalJourney = false)
    launchSessionIntroVoice(key = introKey) {
      if (mode == PlaybackMode.VOICE && _therapyState.value.isActive) {
        startMantraVoiceRepetitionLoop(mantra.id, cfg.voiceRepeatSeconds)
      }
    }

    startChakraTherapyLoops()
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
        backgroundColor = firstFreq.color,
        isDarkText = firstFreq.isLightColor,
      )

    when (cfg.audioStyle) {
      ChakraAudioStyle.SOLFEGGIO_8D ->
        binauralEngine.startSolfeggio8D(firstFreq.hz.toDouble(), cfg.spatial8DSpeed.cycleSeconds)
      ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
        binauralEngine.startSolfeggio(firstFreq.hz.toDouble(), beatHz)
      ChakraAudioStyle.PURE_SOLFEGGIO ->
        binauralEngine.startSolfeggio(firstFreq.hz.toDouble(), 0.0)
    }

    if (mode == PlaybackMode.MUSIC && musicFile != null) {
      sessionExtraPlayer.playFile(file = musicFile, volume = 0.48f, looping = true)
    }

    val introKey = IntroVoiceKey.forChakra(cfg.audioStyle, isVitalJourney = true)
    launchSessionIntroVoice(key = introKey)

    startChakraTherapyLoops()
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

    binauralEngine.updateSolfeggioTarget(
      solfeggioHz = nextFreq.hz.toDouble(),
      binauralBeatHz = beatHz,
      is8D = is8D,
      orbitCycleSeconds = state.spatial8DSpeed.cycleSeconds,
    )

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

  private fun startMantraVoiceRepetitionLoop(mantraId: String, repeatSeconds: Int) {
    voiceRepeatJob?.cancel()
    val voiceFile = repository.mantraVoiceFile(mantraId)
    val intervalMs = (repeatSeconds.coerceIn(15, 90)) * 1000L
    voiceRepeatJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          if (!_therapyState.value.isPaused) {
            sessionExtraPlayer.playFile(file = voiceFile, volume = 1.0f, looping = false)
          }
          delay(intervalMs)
        }
      }
  }

  private fun startChakraTherapyLoops() {
    therapySecondsJob?.cancel()
    therapySecondsJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          delay(1000L)
          val state = _therapyState.value
          if (state.isPaused) continue
          if (state.remainingSeconds <= 1) {
            stopTherapySession()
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

            var orbitAngleRad = state.spatial8DAngleRad
            val factor =
              when (state.chakraAudioStyle) {
                ChakraAudioStyle.SOLFEGGIO_BINAURAL -> {
                  // Synchronized gentle light pulse matching the active binaural beat Hz
                  val beat = state.binauralPreset.beatHz
                  therapyPhaseAccum += beat * dt
                  val phaseFrac = therapyPhaseAccum % 1.0
                  val isAlpha = beat in 7.5..12.5
                  val depth = if (isAlpha) 0.55 else 0.42
                  val pulse = 0.5 + 0.5 * sin(2.0 * PI * phaseFrac)
                  ((1.0 - depth) + (depth * pulse)).coerceIn(0.42, 1.0)
                }
                ChakraAudioStyle.SOLFEGGIO_8D -> {
                  // Synchronized 360° spatial orbit glow matching the 8D rotation cycle
                  val cycleSecs = state.spatial8DSpeed.cycleSeconds.coerceAtLeast(3.0)
                  therapyPhaseAccum += (1.0 / cycleSecs) * dt
                  val angle = 2.0 * PI * (therapyPhaseAccum % 1.0)
                  orbitAngleRad = angle.toFloat()
                  val depthGlow = 0.5 + 0.5 * cos(angle)
                  (0.70 + (0.30 * depthGlow)).coerceIn(0.65, 1.0)
                }
                ChakraAudioStyle.PURE_SOLFEGGIO -> {
                  // Calm meditative breathing glow (~5.5 second cycle) for Pure Solfeggio tone
                  therapyPhaseAccum += 0.18 * dt
                  val breathe = 0.5 + 0.5 * sin(2.0 * PI * (therapyPhaseAccum % 1.0))
                  0.68 + (0.32 * breathe)
                }
              }

            val r = (smoothBaseR * factor).roundToInt().coerceIn(0, 255)
            val g = (smoothBaseG * factor).roundToInt().coerceIn(0, 255)
            val b = (smoothBaseB * factor).roundToInt().coerceIn(0, 255)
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
        _studioState.update {
          it.copy(
            phase = StudioPhase.SAVED,
            hasExistingRecording = true,
            errorMessage = null,
            statusMessage = "✅ ¡Listo! Tu voz de $dayName quedó guardada.",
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
    startStudioPreviewTicker()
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
    previewTickerJob =
      viewModelScope.launch {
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
        backgroundColor = Color(0xFFFFF8D6),
        isDarkText = true,
        todayAffirmation = affirmation,
      )

    binauralEngine.start(14.0)

    if (mode == PlaybackMode.MUSIC && musicFile != null) {
      sessionExtraPlayer.playFile(file = musicFile, volume = 0.5f, looping = true)
    }

    launchSessionIntroVoice(key = IntroVoiceKey.TUTA_KILLA_BINAURAL) {
      if (mode == PlaybackMode.VOICE && _therapyState.value.isActive) {
        startVoiceRepetitionLoop(sessionType, today)
      }
    }

    startTherapyLoops()
  }

  private fun startVoiceRepetitionLoop(sessionType: SessionType, dayIndex: Int) {
    voiceRepeatJob?.cancel()
    val voiceFile = repository.voiceFile(sessionType, dayIndex)
    voiceRepeatJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          if (!_therapyState.value.isPaused) {
            sessionExtraPlayer.playFile(file = voiceFile, volume = 1.0f, looping = false)
          }
          delay(45_000L)
        }
      }
  }

  private fun startTherapyLoops() {
    therapySecondsJob?.cancel()
    therapySecondsJob =
      viewModelScope.launch {
        while (isActive && _therapyState.value.isActive) {
          delay(1000L)
          val state = _therapyState.value
          if (state.isPaused) continue
          if (state.remainingSeconds <= 1) {
            stopTherapySession()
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
            therapyPhaseAccum += hz * dt
            val phaseFrac = therapyPhaseAccum % 1.0
            val isAlphaBand = hz in 7.5..12.5
            val fuerza = if (isAlphaBand) 0.85 else 0.55
            val pulsoBajo = if (isAlphaBand) 0.05 else 0.45
            val pulso = if (phaseFrac < 0.5) 1.0 else pulsoBajo
            val baseRgb = colorForHz(hz)
            var factor = (1.0 - fuerza) + (fuerza * pulso)
            if (hz < 7.5 && factor < 0.35) factor = 0.35

            val r = (baseRgb[0] * factor).roundToInt().coerceIn(0, 255)
            val g = (baseRgb[1] * factor).roundToInt().coerceIn(0, 255)
            val b = (baseRgb[2] * factor).roundToInt().coerceIn(0, 255)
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
                isDarkText = hz >= 8.0,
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
    if (state.mode == PlaybackMode.MUSIC) {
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

  fun stopTherapySession() {
    therapySecondsJob?.cancel()
    therapyFlickerJob?.cancel()
    voiceRepeatJob?.cancel()
    introVoiceJob?.cancel()
    therapySecondsJob = null
    therapyFlickerJob = null
    voiceRepeatJob = null
    introVoiceJob = null
    introVoiceManager.stop()
    binauralEngine.setDucked(false)
    binauralEngine.stop()
    sessionExtraPlayer.stop()
    _introVoiceState.value = IntroVoiceUiState.Idle
    _therapyState.update { it.copy(isActive = false, isPaused = false) }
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

  override fun onCleared() {
    super.onCleared()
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
