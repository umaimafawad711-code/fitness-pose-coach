package com.umaimafawad711.fitnessposecoach.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.util.Size
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.umaimafawad711.fitnessposecoach.R
import com.umaimafawad711.fitnessposecoach.analysis.CoachCue
import com.umaimafawad711.fitnessposecoach.analysis.CoachScript
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseGuide
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseKind
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseStateMachine
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseType
import com.umaimafawad711.fitnessposecoach.analysis.Feedback
import com.umaimafawad711.fitnessposecoach.analysis.FormScoreTracker
import com.umaimafawad711.fitnessposecoach.analysis.FormValidator
import com.umaimafawad711.fitnessposecoach.analysis.MovementPhase
import com.umaimafawad711.fitnessposecoach.analysis.Severity
import com.umaimafawad711.fitnessposecoach.data.SessionResult
import com.umaimafawad711.fitnessposecoach.databinding.FragmentCameraBinding
import com.umaimafawad711.fitnessposecoach.pose.PoseEstimator
import com.umaimafawad711.fitnessposecoach.pose.PoseResult
import com.umaimafawad711.fitnessposecoach.ui.WorkoutViewModel
import com.umaimafawad711.fitnessposecoach.util.formatDuration
import com.umaimafawad711.fitnessposecoach.voice.VoiceCoach
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraScreen : Fragment(R.layout.fragment_camera) {

    private enum class SessionState { READY, GET_READY, RUNNING, PAUSED, FINISHED }

    private val viewModel: WorkoutViewModel by activityViewModels()

    private var _binding: FragmentCameraBinding? = null
    private val binding get() = checkNotNull(_binding)

    private lateinit var appContext: Context
    private lateinit var analysisExecutor: ExecutorService
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var exercise: ExerciseType
    private lateinit var stateMachine: ExerciseStateMachine
    private lateinit var validator: FormValidator
    private val scoreTracker = FormScoreTracker()
    private var stickyFeedback: Feedback? = null
    private var stickyUntilMs = 0L
    private var poseEstimator: PoseEstimator? = null
    private var voiceCoach: VoiceCoach? = null

    @Volatile
    private var sessionState = SessionState.READY

    @Volatile
    private var readyEndsAtMs = 0L
    private var countdownSpoken = false
    private var startedAtMs = 0L
    private var accumulatedMs = 0L
    private var runningSinceMs = 0L

    private var cameraProvider: ProcessCameraProvider? = null
    private var lensFacing = CameraSelector.LENS_FACING_FRONT
    private var permissionRequested = false

    private var frameCount = 0
    private var fps = 0
    private var windowStartMs = SystemClock.elapsedRealtime()

    private val ticker = object : Runnable {
        override fun run() {
            if (_binding != null) {
                if (sessionState == SessionState.GET_READY) tickCountdown()
                binding.tvTimer.text = if (sessionState == SessionState.GET_READY) {
                    "Go in ${secondsUntilStart()}s"
                } else {
                    formatDuration((elapsedMs() / 1000).toInt())
                }
            }
            mainHandler.postDelayed(this, TICK_MS)
        }
    }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            _binding?.permissionGroup?.isVisible = !granted
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentCameraBinding.bind(view)
        appContext = requireContext().applicationContext
        analysisExecutor = Executors.newSingleThreadExecutor()
        voiceCoach = VoiceCoach(appContext)
        voiceCoach?.enabled = viewModel.prefs.voiceEnabled

        exercise = viewModel.selectedExercise
        stateMachine = ExerciseStateMachine(exercise)
        validator = FormValidator(exercise)

        lensFacing = if (exercise.isLying) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT
        binding.tvGuide.text = ExerciseGuide.placement(exercise)

        sessionState = SessionState.READY
        accumulatedMs = 0L
        updateUi()
        mainHandler.post(ticker)

        binding.btnFlip.setOnClickListener {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                CameraSelector.LENS_FACING_BACK
            } else {
                CameraSelector.LENS_FACING_FRONT
            }
            bindUseCases()
        }

        binding.btnStartPause.setOnClickListener {
            when (sessionState) {
                SessionState.READY -> beginSession()
                SessionState.GET_READY -> cancelCountdown()
                SessionState.RUNNING -> pauseClock()
                SessionState.PAUSED -> resumeClock()
                SessionState.FINISHED -> Unit
            }
        }

        binding.btnFinish.setOnClickListener { finishSession() }

        binding.btnGrant.setOnClickListener {
            if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            } else {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", requireContext().packageName, null)
                    )
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        when {
            hasCameraPermission() -> {
                binding.permissionGroup.isVisible = false
                if (cameraProvider == null) startCamera()
            }
            !permissionRequested -> {
                permissionRequested = true
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
            else -> binding.permissionGroup.isVisible = true
        }
    }

    override fun onPause() {
        when (sessionState) {
            SessionState.RUNNING -> pauseClock()
            SessionState.GET_READY -> cancelCountdown()
            else -> Unit
        }
        super.onPause()
    }

    private fun elapsedMs(): Long =
        accumulatedMs + if (sessionState == SessionState.RUNNING) {
            SystemClock.elapsedRealtime() - runningSinceMs
        } else {
            0L
        }

    private fun secondsUntilStart(): Int =
        ((readyEndsAtMs - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)

    private fun beginSession() {
        startedAtMs = System.currentTimeMillis()
        if (exercise.isLying) {
            readyEndsAtMs = SystemClock.elapsedRealtime() + ExerciseGuide.SETUP_DELAY_SECONDS * 1000L
            countdownSpoken = false
            sessionState = SessionState.GET_READY
            voiceCoach?.speakInstruction(ExerciseGuide.placementSpoken(exercise))
            updateUi()
        } else {
            // FIXED: Claude Phase 10
            voiceCoach?.speakInstruction(CoachScript.line(exercise, CoachCue.START) ?: "")
            resumeClock()
        }
    }

    private fun tickCountdown() {
        val remainingMs = readyEndsAtMs - SystemClock.elapsedRealtime()
        if (remainingMs <= 0L) {
            resumeClock()
            return
        }
        if (remainingMs <= COUNT_IN_MS && !countdownSpoken) {
            countdownSpoken = true
            voiceCoach?.speakInstruction(ExerciseGuide.goLine(exercise))
        }
    }

    private fun cancelCountdown() {
        voiceCoach?.stopSpeaking()
        sessionState = SessionState.READY
        updateUi()
    }

    private fun resumeClock() {
        runningSinceMs = SystemClock.elapsedRealtime()
        sessionState = SessionState.RUNNING
        updateUi()
    }

    private fun pauseClock() {
        accumulatedMs += SystemClock.elapsedRealtime() - runningSinceMs
        sessionState = SessionState.PAUSED
        voiceCoach?.stopSpeaking()
        updateUi()
    }

    private fun updateUi() {
        val b = _binding ?: return
        b.btnStartPause.text = when (sessionState) {
            SessionState.READY -> "Start"
            SessionState.GET_READY -> "Cancel"
            SessionState.RUNNING -> "Pause"
            SessionState.PAUSED -> "Resume"
            SessionState.FINISHED -> "Saving…"
        }
        val active = sessionState != SessionState.FINISHED
        b.btnStartPause.isEnabled = active
        b.btnFinish.isEnabled = active
        b.tvGuide.isVisible = sessionState == SessionState.READY || sessionState == SessionState.GET_READY
    }

    private fun finishSession() {
        when (sessionState) {
            SessionState.FINISHED -> return
            SessionState.READY, SessionState.GET_READY -> {
                findNavController().popBackStack()
                return
            }
            SessionState.RUNNING -> pauseClock()
            SessionState.PAUSED -> Unit
        }
        sessionState = SessionState.FINISHED
        updateUi()

        val sharedViewModel = viewModel
        val exerciseType = exercise
        val started = startedAtMs
        val durationSec = (accumulatedMs / 1000).toInt()

        analysisExecutor.execute {
            val result = SessionResult(
                exercise = exerciseType,
                startedAtMs = started,
                durationSec = durationSec,
                reps = stateMachine.reps,
                formScore = if (exerciseType.kind == ExerciseKind.HOLD) {
                    scoreTracker.wholeSessionScore
                } else {
                    scoreTracker.averageScore
                }
            )
            mainHandler.post {
                sharedViewModel.finishSession(result)
                if (_binding != null) {
                    findNavController().navigate(R.id.action_camera_to_summary)
                }
            }
        }
    }

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(requireContext())
        future.addListener({
            if (_binding == null) return@addListener
            cameraProvider = future.get()
            bindUseCases()
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun bindUseCases() {
        val provider = cameraProvider ?: return
        val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        val aspect = AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY

        val preview = Preview.Builder()
            .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(aspect).build())
            .build()
            .also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }

        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(aspect)
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                        )
                    )
                    .build()
            )
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also { it.setAnalyzer(analysisExecutor) { image -> analyze(image) } }

        binding.overlay.mirrored = lensFacing == CameraSelector.LENS_FACING_FRONT

        try {
            require(provider.hasCamera(selector)) { "No camera for lens facing $lensFacing" }
            provider.unbindAll()
            provider.bindToLifecycle(viewLifecycleOwner, selector, preview, analysis)
        } catch (e: Exception) {
            Log.e(TAG, "Camera bind failed", e)
            Toast.makeText(requireContext(), "Camera not available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun analyze(image: ImageProxy) {
        try {
            val estimator = poseEstimator ?: PoseEstimator(appContext).also { poseEstimator = it }
            handleResult(estimator.estimate(image))
        } catch (e: Exception) {
            Log.e(TAG, "Pose estimation failed", e)
        } finally {
            image.close()
        }
    }

    private fun handleResult(result: PoseResult) {
        val nowMs = SystemClock.elapsedRealtime()
        val state = sessionState
        val running = state == SessionState.RUNNING
        val live = validator.validate(result)

        val snapshot = if (running) stateMachine.update(result, nowMs) else null
        if (snapshot != null) {
            scoreTracker.onFrame(live)
            if (snapshot.repCompleted) {
                val depthIssue = validator.evaluateRep(snapshot.lastRepMinAngle)
                scoreTracker.onRepCompleted(depthOk = depthIssue == null)

                // FIXED: Claude Phase 10 (needs exercise parameter)
                voiceCoach?.announceRep(snapshot.reps, exercise)

                if (depthIssue != null) {
                    stickyFeedback = depthIssue
                    stickyUntilMs = nowMs + STICKY_MS
                }
            }
            if (snapshot.phaseChanged) {
                cueFor(snapshot.phase)?.let { voiceCoach?.speakCue(exercise, it, snapshot.reps) }
            }

            // FIXED: Claude Phase 10 (replaced announcePlankSecond with announceHold)
            if (exercise.kind == ExerciseKind.HOLD) voiceCoach?.announceHold(snapshot.reps)
        }

        val shown = when (state) {
            SessionState.RUNNING -> {
                val sticky = stickyFeedback
                if (live.severity == Severity.INFO && sticky != null && nowMs < stickyUntilMs) sticky else live
            }
            SessionState.READY -> Feedback(MSG_READY, Severity.INFO)
            SessionState.GET_READY -> Feedback("Get into position… ${secondsUntilStart()}", Severity.INFO)
            SessionState.PAUSED -> Feedback(MSG_PAUSED, Severity.INFO)
            SessionState.FINISHED -> Feedback(MSG_SAVING, Severity.INFO)
        }

        // FIXED: Claude Phase 10 (replaced announceFormError with speakFeedback)
        if (running) voiceCoach?.speakFeedback(shown)

        _binding?.overlay?.update(result, if (running) live.faultyParts else emptySet())

        frameCount++
        if (nowMs - windowStartMs >= 1000) {
            fps = frameCount
            frameCount = 0
            windowStartMs = nowMs
        }
        val angleText = snapshot?.angle?.let { "${it.toInt()}°" } ?: "--"
        val debugText = "FPS $fps | ${result.latencyMs} ms | ${exercise.displayName}" +
                " | angle $angleText | ${stateMachine.state}"
        val repsText = "${stateMachine.reps} ${exercise.unitLabel}"
        val feedbackText = shown.message
        val feedbackColor = severityColor(shown.severity)

        _binding?.root?.post {
            _binding?.tvDebug?.text = debugText
            _binding?.tvReps?.text = repsText
            _binding?.tvFeedback?.let {
                it.text = feedbackText
                it.setTextColor(feedbackColor)
            }
        }
    }

    private fun severityColor(severity: Severity): Int = when (severity) {
        Severity.INFO -> Color.parseColor("#2ECC71")
        Severity.WARNING -> Color.parseColor("#F5A623")
        Severity.ERROR -> Color.parseColor("#E74C3C")
    }

    private fun cueFor(phase: MovementPhase): CoachCue? = when (phase) {
        MovementPhase.TOP -> null
        MovementPhase.GOING_DOWN -> CoachCue.GOING_DOWN
        MovementPhase.BOTTOM -> CoachCue.BOTTOM
        MovementPhase.GOING_UP -> CoachCue.GOING_UP
    }

    override fun onDestroyView() {
        mainHandler.removeCallbacks(ticker)
        cameraProvider?.unbindAll()
        cameraProvider = null
        voiceCoach?.shutdown()
        voiceCoach = null
        analysisExecutor.execute {
            poseEstimator?.close()
            poseEstimator = null
        }
        analysisExecutor.shutdown()
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val TAG = "CameraScreen"
        const val STICKY_MS = 2_000L
        const val TICK_MS = 250L
        const val COUNT_IN_MS = 3_000L
        const val MSG_READY = "Get in position, then press Start"
        const val MSG_PAUSED = "Paused"
        const val MSG_SAVING = "Saving workout…"
    }
}