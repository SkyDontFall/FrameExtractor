package com.tailgunnerx.frameextractor

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tailgunnerx.frameextractor.ui.theme.FrameExtractorTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.DurationUnit
import kotlin.time.toDuration

// Custom UI Icons built directly so you don't have to download external Google ML/Icon packages!
val PauseIcon = ImageVector.Builder("Pause", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(6f, 19f); horizontalLineToRelative(4f); verticalLineTo(5f); horizontalLineTo(6f); verticalLineToRelative(14f); close()
        moveTo(14f, 5f); verticalLineToRelative(14f); horizontalLineToRelative(4f); verticalLineTo(5f); horizontalLineToRelative(-4f); close()
    }
}.build()

val SkipNextIcon = ImageVector.Builder("SkipNext", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(6f, 18f); lineToRelative(8.5f, -6f); lineTo(6f, 6f); verticalLineToRelative(12f); close()
        moveTo(16f, 6f); verticalLineToRelative(12f); horizontalLineToRelative(2f); verticalLineTo(6f); horizontalLineToRelative(-2f); close()
    }
}.build()

val SkipPreviousIcon = ImageVector.Builder("SkipPrevious", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(6f, 6f); horizontalLineToRelative(2f); verticalLineToRelative(12f); horizontalLineTo(6f); close()
        moveTo(8.5f, 12f); lineTo(17f, 18f); verticalLineTo(6f); lineToRelative(-8.5f, 6f); close()
    }
}.build()

val PlayIcon = ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(8f, 5f); verticalLineToRelative(14f); lineToRelative(11f, -7f); close()
    }
}.build()

val AddIcon = ImageVector.Builder("Add", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(19f, 13f); horizontalLineToRelative(-6f); verticalLineToRelative(6f); horizontalLineToRelative(-2f); verticalLineToRelative(-6f); horizontalLineTo(5f); verticalLineToRelative(-2f); horizontalLineToRelative(6f); verticalLineTo(5f); horizontalLineToRelative(2f); verticalLineToRelative(6f); horizontalLineToRelative(6f); verticalLineToRelative(2f); close()
    }
}.build()

val RemoveIcon = ImageVector.Builder("Remove", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(19f, 13f); horizontalLineTo(5f); verticalLineToRelative(-2f); horizontalLineToRelative(14f); verticalLineToRelative(2f); close()
    }
}.build()

val CloseIcon = ImageVector.Builder("Close", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(19f, 6.41f); lineTo(17.59f, 5f); lineTo(12f, 10.59f); lineTo(6.41f, 5f); lineTo(5f, 6.41f); lineTo(10.59f, 12f); lineTo(5f, 17.59f); lineTo(6.41f, 19f); lineTo(12f, 13.41f); lineTo(17.59f, 19f); lineTo(19f, 17.59f); lineTo(13.41f, 12f); lineTo(19f, 6.41f); close()
    }
}.build()

val SaveIcon = ImageVector.Builder("Save", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(12f, 16f); lineTo(7f, 11f); horizontalLineToRelative(4f); verticalLineTo(4f); horizontalLineToRelative(2f); verticalLineToRelative(7f); horizontalLineToRelative(4f); lineTo(12f, 16f); close()
        moveTo(5f, 18f); horizontalLineToRelative(14f); verticalLineToRelative(2f); horizontalLineTo(5f); close()
    }
}.build()

val SettingsIcon = ImageVector.Builder("Settings", 24.dp, 24.dp, 24f, 24f).apply {
    path(
        fill = SolidColor(Color.White),
        pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
    ) {
        moveTo(19.14f, 12.94f)
        curveToRelative(0.04f, -0.3f, 0.06f, -0.61f, 0.06f, -0.94f)
        curveToRelative(0f, -0.32f, -0.02f, -0.64f, -0.07f, -0.94f)
        lineToRelative(2.03f, -1.58f)
        curveToRelative(0.18f, -0.14f, 0.23f, -0.41f, 0.12f, -0.61f)
        lineToRelative(-1.92f, -3.32f)
        curveToRelative(-0.12f, -0.22f, -0.37f, -0.29f, -0.59f, -0.22f)
        lineToRelative(-2.39f, 0.96f)
        curveToRelative(-0.5f, -0.38f, -1.03f, -0.7f, -1.62f, -0.94f)
        lineToRelative(-0.36f, -2.54f)
        curveToRelative(-0.04f, -0.24f, -0.24f, -0.41f, -0.48f, -0.41f)
        horizontalLineToRelative(-3.84f)
        curveToRelative(-0.24f, 0f, -0.43f, 0.17f, -0.47f, 0.41f)
        lineToRelative(-0.36f, 2.54f)
        curveToRelative(-0.59f, 0.24f, -1.13f, 0.57f, -1.62f, 0.94f)
        lineToRelative(-2.39f, -0.96f)
        curveToRelative(-0.22f, -0.08f, -0.47f, 0f, -0.59f, 0.22f)
        lineToRelative(-1.92f, 3.32f)
        curveToRelative(-0.12f, 0.21f, -0.07f, 0.47f, 0.12f, 0.61f)
        lineToRelative(2.03f, 1.58f)
        curveToRelative(-0.05f, 0.3f, -0.09f, 0.63f, -0.09f, 0.94f)
        curveToRelative(0f, 0.31f, 0.02f, 0.64f, 0.07f, 0.94f)
        lineToRelative(-2.03f, 1.58f)
        curveToRelative(-0.18f, 0.14f, -0.23f, 0.41f, -0.12f, 0.61f)
        lineToRelative(1.92f, 3.32f)
        curveToRelative(0.12f, 0.22f, 0.37f, 0.29f, 0.59f, 0.22f)
        lineToRelative(2.39f, -0.96f)
        curveToRelative(0.5f, 0.38f, 1.03f, 0.7f, 1.62f, 0.94f)
        lineToRelative(0.36f, 2.54f)
        curveToRelative(0.05f, 0.24f, 0.24f, 0.41f, 0.48f, 0.41f)
        horizontalLineToRelative(3.84f)
        curveToRelative(0.24f, 0f, 0.44f, -0.17f, 0.47f, -0.41f)
        lineToRelative(0.36f, -2.54f)
        curveToRelative(0.59f, -0.24f, 1.13f, -0.56f, 1.62f, -0.94f)
        lineToRelative(2.39f, 0.96f)
        curveToRelative(0.22f, 0.08f, 0.47f, 0f, 0.59f, -0.22f)
        lineToRelative(1.92f, -3.32f)
        curveToRelative(0.12f, -0.22f, 0.07f, -0.47f, -0.12f, -0.61f)
        lineToRelative(-2.01f, -1.58f)
        close()
        moveTo(12f, 15.6f)
        curveToRelative(-1.98f, 0f, -3.6f, -1.62f, -3.6f, -3.6f)
        reflectiveCurveToRelative(1.62f, -3.6f, 3.6f, -3.6f)
        reflectiveCurveToRelative(3.6f, 1.62f, 3.6f, 3.6f)
        reflectiveCurveToRelative(-1.62f, 3.6f, -3.6f, 3.6f)
        close()
    }
}.build()

val OpenInNewIcon = ImageVector.Builder("OpenInNew", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(19f, 19f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineToRelative(7f); verticalLineTo(3f); horizontalLineTo(5f)
        curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f)
        curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(14f)
        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineToRelative(-7f); horizontalLineToRelative(-2f); verticalLineToRelative(7f); close()
        moveTo(14f, 3f); verticalLineToRelative(2f); horizontalLineToRelative(3.59f); lineToRelative(-9.83f, 9.83f); lineToRelative(1.41f, 1.41f); lineTo(19f, 6.41f); verticalLineTo(10f); horizontalLineToRelative(2f); verticalLineTo(3f); horizontalLineToRelative(-7f); close()
    }
}.build()

class MainActivity : ComponentActivity() {
    private var incomingVideoUri by mutableStateOf<Uri?>(null)
    override fun onCreate(savedInstanceState: Bundle?) {
        // Issue #2: Edge-to-edge full screen with transparent status/navigation bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) incomingVideoUri = extractVideoUri(intent)
        setContent {
            // Issue #3: Material You Dynamic Color Theme (dark mode for video studio canvas)
            FrameExtractorTheme(darkTheme = true, dynamicColor = false) {
                FrameExtractorApp(incomingVideoUri) { incomingVideoUri = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val uri = extractVideoUri(intent)
        if (uri != null) incomingVideoUri = uri
        else Toast.makeText(this, "No video was provided", Toast.LENGTH_LONG).show()
    }
}

private fun extractVideoUri(intent: Intent?): Uri? = when (intent?.action) {
    Intent.ACTION_VIEW -> intent.data
    Intent.ACTION_SEND -> if (android.os.Build.VERSION.SDK_INT >= 33) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else @Suppress("DEPRECATION") { intent.getParcelableExtra(Intent.EXTRA_STREAM) }
    else -> null
}

@Composable
fun FrameExtractorApp(incomingVideoUri: Uri? = null, onIncomingVideoConsumed: () -> Unit = {}) {
    val context = LocalContext.current
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var currentPositionUs by remember { mutableLongStateOf(0L) }
    val currentPositionMs = currentPositionUs / 1000L
    var fineTunePositionCenter by remember { mutableLongStateOf(0L) }
    var fineTunePositionOffset by remember { mutableLongStateOf(0L) }

    var videoDurationMs by remember { mutableStateOf(0L) }
    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }
    var totalFrameCount by remember { mutableIntStateOf(0) }
    var isExtracting by remember { mutableStateOf(false) }

    var videoResolution by remember { mutableStateOf("") }
    var videoFps by remember { mutableFloatStateOf(30f) }
    var msPerFrame by remember { mutableLongStateOf(33L) }

    var isPlaying by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var playSpeedFps by remember { mutableFloatStateOf(5f) }

    val prefs = remember { context.getSharedPreferences("frame_extractor_prefs", android.content.Context.MODE_PRIVATE) }
    var showFineSelection by remember { mutableStateOf(prefs.getBoolean("show_fine_selection", false)) }
    var useVideoNameAndFrameNumber by remember { mutableStateOf(prefs.getBoolean("use_video_name_and_frame_number", false)) }
    var videoFileNameBase by remember { mutableStateOf<String?>(null) }
    var showSettingsMenu by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    var savedFileName by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var recentUris by remember {
        mutableStateOf(prefs.getString("recent_videos", "").orEmpty().split('\n').filter { it.isNotBlank() }.mapNotNull {
            try { Uri.parse(it) } catch (_: Exception) { null }
        })
    }

    // Exact frame presentation timestamps (in microseconds) indexed for instant frame stepping
    var frameTimestampsUs by remember { mutableStateOf<LongArray?>(null) }

    val scope = rememberCoroutineScope()
    val retriever = remember { MediaMetadataRetriever() }

    DisposableEffect(Unit) {
        onDispose {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }

    fun resetFineTuneSlider() {
        fineTunePositionCenter = currentPositionUs / 1000L
        fineTunePositionOffset = 0
    }

    // Snap or step to exact frame timestamp if indexed, falling back to msPerFrame math
    fun findClosestFrameIndex(tsList: LongArray, targetUs: Long): Int {
        val searchIdx = tsList.binarySearch(targetUs)
        if (searchIdx >= 0) return searchIdx
        val insertPos = (-searchIdx - 1).coerceIn(0, tsList.size)
        return when {
            insertPos == 0 -> 0
            insertPos >= tsList.size -> tsList.lastIndex
            else -> {
                val prevDiff = targetUs - tsList[insertPos - 1]
                val nextDiff = tsList[insertPos] - targetUs
                if (prevDiff <= nextDiff) insertPos - 1 else insertPos
            }
        }
    }

    fun stepFrame(deltaFrames: Int) {
        val tsList = frameTimestampsUs
        if (tsList != null && tsList.isNotEmpty()) {
            val idx = findClosestFrameIndex(tsList, currentPositionUs)
            val nextIdx = (idx + deltaFrames).coerceIn(0, tsList.lastIndex)
            currentPositionUs = tsList[nextIdx].coerceIn(0L, videoDurationMs * 1000L)
        } else {
            val nextMs = ((currentPositionUs / 1000L) + deltaFrames * msPerFrame).coerceIn(0L, videoDurationMs)
            currentPositionUs = nextMs * 1000L
        }
        resetFineTuneSlider()
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (!isGranted) {
            Toast.makeText(context, "Storage permission required to save frames", Toast.LENGTH_LONG).show()
        }
    }

    fun loadVideo(uri: Uri, persistPickerAccess: Boolean = false) {
            try {
                if (persistPickerAccess) {
                    try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
                }
                retriever.setDataSource(context, uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Unable to open video: ${e.message}", Toast.LENGTH_LONG).show()
                return
            }
            videoUri = uri
            videoFileNameBase = getVideoFileNameBase(context, uri)
            recentUris = (listOf(uri) + recentUris.filterNot { it == uri }).take(12)
            prefs.edit().putString("recent_videos", recentUris.joinToString("\n")).apply()
            currentPositionUs = 0L
            currentBitmap = null
            resetFineTuneSlider()
            isPlaying = false
            frameTimestampsUs = null

            videoDurationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L

            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                videoWidth = rawH
                videoHeight = rawW
            } else {
                videoWidth = rawW
                videoHeight = rawH
            }
            videoResolution = if (videoWidth > 0 && videoHeight > 0) "${videoWidth}x${videoHeight}" else "Unknown"

            val frameCount = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)?.toIntOrNull() ?: 0
            totalFrameCount = frameCount
            if (frameCount > 0 && videoDurationMs > 0) {
                videoFps = frameCount.toFloat() / (videoDurationMs.toFloat() / 1000f)
            } else {
                videoFps = 30f
            }
            msPerFrame = (1000f / videoFps).roundToLong().coerceAtLeast(1L)

            // Index exact frame timestamps in background using MediaExtractor for fast & exact frame stepping
            scope.launch(Dispatchers.IO) {
                val timestamps = extractVideoFrameTimestampsUs(context, uri)
                if (timestamps != null && timestamps.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        if (videoUri == uri) {
                            frameTimestampsUs = timestamps
                            if (totalFrameCount <= 0) {
                                totalFrameCount = timestamps.size
                            }
                        }
                    }
                }
            }
    }

    LaunchedEffect(incomingVideoUri) {
        val uri = incomingVideoUri ?: return@LaunchedEffect
        loadVideo(uri)
        onIncomingVideoConsumed()
    }

    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) loadVideo(uri, persistPickerAccess = true)
    }

    val prevInteractionSource = remember { MutableInteractionSource() }
    val isPrevPressed by prevInteractionSource.collectIsPressedAsState()

    val nextInteractionSource = remember { MutableInteractionSource() }
    val isNextPressed by nextInteractionSource.collectIsPressedAsState()

    // Reactive, lock-free frame decoder (Issue #5 fix: scaled preview during playback/scrubbing + full-res settle)
    LaunchedEffect(videoUri) {
        val activeUri = videoUri ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val workerRetriever = MediaMetadataRetriever()
            try {
                workerRetriever.setDataSource(context, activeUri)
                var lastDecodedUs = -1L
                var lastDecodedFullRes = false

                while (isActive) {
                    val targetUs = currentPositionUs
                    val fastMode = isPlaying || isScrubbing || isPrevPressed || isNextPressed
                    val wantFullRes = !fastMode

                    if (targetUs != lastDecodedUs || (wantFullRes && !lastDecodedFullRes)) {
                        val frame = decodePreviewFrame(
                            retriever = workerRetriever,
                            timeUs = targetUs,
                            videoWidth = videoWidth,
                            videoHeight = videoHeight,
                            fastPreview = fastMode,
                            totalFrames = totalFrameCount,
                            frameTimestampsUs = frameTimestampsUs
                        )
                        if (frame != null) {
                            withContext(Dispatchers.Main) {
                                currentBitmap = frame
                            }
                            lastDecodedUs = targetUs
                            lastDecodedFullRes = wantFullRes
                        }
                    }
                    delay(4)
                }
            } finally {
                try {
                    workerRetriever.release()
                } catch (_: Exception) {}
            }
        }
    }

    // Playback loop synchronized with decoding so pause is instant and frames don't queue up
    LaunchedEffect(isPlaying, playSpeedFps) {
        if (isPlaying) {
            while (isActive && isPlaying) {
                val frameStartMs = SystemClock.elapsedRealtime()
                val targetDelayMs = (1000f / playSpeedFps).toLong().coerceAtLeast(16L)

                val beforeUs = currentPositionUs
                stepFrame(1)
                if (currentPositionUs == beforeUs || (currentPositionUs / 1000L) >= videoDurationMs) {
                    isPlaying = false
                    break
                }

                val elapsed = SystemClock.elapsedRealtime() - frameStartMs
                delay(max(4L, targetDelayMs - elapsed))
            }
        }
    }

    LaunchedEffect(isPrevPressed) {
        if (isPrevPressed && !isPlaying) {
            delay(350)
            while (isActive && isPrevPressed) {
                stepFrame(-1)
                delay((1000f / playSpeedFps).toLong().coerceAtLeast(16L))
            }
        }
    }

    LaunchedEffect(isNextPressed) {
        if (isNextPressed && !isPlaying) {
            delay(350)
            while (isActive && isNextPressed) {
                stepFrame(1)
                delay((1000f / playSpeedFps).toLong().coerceAtLeast(16L))
            }
        }
    }

    var scale by remember(videoUri) { mutableFloatStateOf(1f) }
    var offsetX by remember(videoUri) { mutableFloatStateOf(0f) }
    var offsetY by remember(videoUri) { mutableFloatStateOf(0f) }
    val tsList = frameTimestampsUs
    val currentFrame = if (tsList != null && tsList.isNotEmpty()) {
        (findClosestFrameIndex(tsList, currentPositionUs) + 1).coerceIn(1, tsList.size)
    } else (currentPositionMs / msPerFrame).toInt() + 1
    val totalFrames = if (tsList != null && tsList.isNotEmpty()) tsList.size
        else if (totalFrameCount > 0) totalFrameCount else (videoDurationMs / msPerFrame).toInt() + 1
    val timeFormatter = { value: Long ->
        val seconds = value / 1000
        String.format(Locale.US, "%02d:%02d.%03d", seconds / 60, seconds % 60, value % 1000)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (videoUri == null) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("YOUR LIBRARY", color = Color(0xFF85858D), style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp)
                    Text("Your moments", color = Color(0xFFF5F5F7), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { showSettingsMenu = true }) {
                    Icon(SettingsIcon, "Settings", tint = Color(0xFF9C9CA4))
                }
            }
            Button(
                onClick = { pickerLauncher.launch(arrayOf("video/*")) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp).heightIn(min = 62.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1769E8))
            ) {
                Icon(AddIcon, null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text("Choose a video", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent videos", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("ON THIS DEVICE", color = Color(0xFF77777F), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
            }
            if (recentUris.isEmpty()) {
                Column(Modifier.fillMaxWidth().weight(1f).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(76.dp).background(Color(0xFF111113), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(AddIcon, null, tint = Color(0xFF1769E8), modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("Start with a video", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("Choose a clip to find and save the perfect frame.", color = Color(0xFF85858D), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentUris, key = { it.toString() }) { uri ->
                        val name = getVideoFileNameBase(context, uri) ?: "Video"
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF111113)).border(1.dp, Color(0xFF1D1D20), RoundedCornerShape(18.dp))
                                .clickable { loadVideo(uri, persistPickerAccess = true) }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(width = 104.dp, height = 76.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF97ADA5), Color(0xFF28433F), Color(0xFF142421)))), contentAlignment = Alignment.Center) {
                                Text("▶", color = Color.White.copy(alpha = .85f), style = MaterialTheme.typography.titleLarge)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                Text(name, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(5.dp))
                                Text("Tap to continue", color = Color(0xFF85858D), style = MaterialTheme.typography.bodySmall)
                            }
                            Text("›", color = Color(0xFF77777F), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 8.dp))
                        }
                    }
                }
            }
            Text("Your videos stay on your device.", color = Color(0xFF77777F), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 14.dp))
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { isPlaying = false; videoUri = null; currentBitmap = null }) { Text("‹  Library", color = Color(0xFFB8B8BF)) }
                Text(videoFileNameBase ?: "Video", color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = { showSettingsMenu = true }) { Icon(SettingsIcon, "Settings", tint = Color(0xFF9C9CA4)) }
            }
            Text("FIND YOUR FRAME", color = Color(0xFF85858D), style = MaterialTheme.typography.labelMedium, letterSpacing = 1.7.sp, modifier = Modifier.align(Alignment.Start).padding(start = 22.dp, bottom = 10.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF111113)).pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 5f)
                    val panLimit = (scale - 1f) * 800f
                    offsetX = (offsetX + pan.x).coerceIn(-panLimit, panLimit)
                    offsetY = (offsetY + pan.y).coerceIn(-panLimit, panLimit)
                }
            }, contentAlignment = Alignment.Center) {
                if (currentBitmap != null) Image(currentBitmap!!.asImageBitmap(), "Current video frame", Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offsetX; translationY = offsetY }, contentScale = ContentScale.Fit)
                else CircularProgressIndicator(color = Color(0xFF1769E8))
                Surface(Modifier.align(Alignment.TopStart).padding(12.dp), color = Color.Black.copy(alpha = .62f), shape = RoundedCornerShape(9.dp)) {
                    Text("$videoResolution  ·  ${String.format(Locale.US, "%.1f", videoFps)} FPS", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
            Column(Modifier.fillMaxWidth().background(Color.Black).padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(timeFormatter(currentPositionMs), color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold)
                    Text("of ${timeFormatter(videoDurationMs)}", color = Color(0xFF85858D), style = MaterialTheme.typography.bodyMedium)
                }
                Slider(
                    value = currentPositionMs.toFloat().coerceIn(0f, if (videoDurationMs > 0) videoDurationMs.toFloat() else 100f),
                    onValueChange = { value ->
                        isScrubbing = true; isPlaying = false
                        val ms = value.toLong().coerceIn(0L, videoDurationMs)
                        currentPositionUs = if (tsList != null && tsList.isNotEmpty()) tsList[findClosestFrameIndex(tsList, ms * 1000)] else ms * 1000
                        resetFineTuneSlider()
                    }, onValueChangeFinished = { isScrubbing = false },
                    valueRange = 0f..(if (videoDurationMs > 0) videoDurationMs.toFloat() else 100f),
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF1769E8), activeTrackColor = Color(0xFF1769E8), inactiveTrackColor = Color(0xFF29292D)),
                    modifier = Modifier.fillMaxWidth().height(32.dp)
                )
                Row(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF111113)), verticalAlignment = Alignment.CenterVertically) {
                    repeat(11) { index ->
                        Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 1.dp, vertical = 5.dp).clip(RoundedCornerShape(3.dp)).background(if (index % 3 == 0) Color(0xFF3A514A) else Color(0xFF253A35)))
                    }
                    Box(Modifier.width(2.dp).fillMaxHeight(.82f).background(Color(0xFF1769E8)))
                }
                if (showFineSelection) {
                    Text("Frame $currentFrame of $totalFrames  ·  ±10 sec", color = Color(0xFF85858D), style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.Start).padding(top = 7.dp))
                    Slider(value = fineTunePositionOffset.toFloat(), onValueChange = { value ->
                        isScrubbing = true; isPlaying = false
                        fineTunePositionOffset = (value / msPerFrame).roundToLong() * msPerFrame
                        val ms = (fineTunePositionCenter + fineTunePositionOffset).coerceIn(0L, videoDurationMs)
                        currentPositionUs = tsList?.takeIf { it.isNotEmpty() }?.let { timestamps -> timestamps[findClosestFrameIndex(timestamps, ms * 1000)] } ?: ms * 1000
                    }, onValueChangeFinished = { isScrubbing = false; resetFineTuneSlider() }, valueRange = -10000f..10000f, modifier = Modifier.fillMaxWidth().height(32.dp))
                }
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isPlaying = false; stepFrame(-1) }, interactionSource = prevInteractionSource, modifier = Modifier.size(54.dp)) { Icon(SkipPreviousIcon, "Previous frame", tint = Color.White, modifier = Modifier.size(30.dp)) }
                    Spacer(Modifier.width(20.dp))
                    FloatingActionButton(onClick = { isPlaying = !isPlaying }, containerColor = Color(0xFF1769E8), contentColor = Color.White, modifier = Modifier.size(54.dp), shape = CircleShape) {
                        Icon(if (isPlaying) PauseIcon else PlayIcon, if (isPlaying) "Pause" else "Play", modifier = Modifier.size(27.dp))
                    }
                    Spacer(Modifier.width(20.dp))
                    IconButton(onClick = { isPlaying = false; stepFrame(1) }, interactionSource = nextInteractionSource, modifier = Modifier.size(54.dp)) { Icon(SkipNextIcon, "Next frame", tint = Color.White, modifier = Modifier.size(30.dp)) }
                }
                Button(
                    onClick = {
                        if (isExtracting || currentBitmap == null) return@Button
                        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P && context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            permissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE); return@Button
                        }
                        isExtracting = true; isPlaying = false
                        val targetUs = currentPositionUs; val targetMs = currentPositionMs
                        val fileName = if (useVideoNameAndFrameNumber) "${videoFileNameBase ?: "ExtractedFrame"}_frame${currentFrame}.png" else "ExtractedFrame_${targetMs}ms.png"
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    val bitmap = decodePreviewFrame(retriever, targetUs, videoWidth, videoHeight, false, totalFrameCount, frameTimestampsUs) ?: currentBitmap!!
                                    saveBitmapToPictures(context, bitmap, fileName)
                                }
                                savedFileName = fileName
                            } catch (e: Exception) { saveError = e.message ?: "Please try saving the frame again." }
                            finally { isExtracting = false }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 5.dp),
                    shape = RoundedCornerShape(17.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1769E8)), enabled = !isExtracting
                ) {
                    if (isExtracting) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    else { Icon(SaveIcon, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(9.dp)); Text("Save frame", fontWeight = FontWeight.SemiBold) }
                }
                Text("Saved in Pictures · FrameExtractor", color = Color(0xFF77777F), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 7.dp, bottom = 2.dp))
            }
        }
    }

    if (showSettingsMenu) AlertDialog(
        onDismissRequest = { showSettingsMenu = false }, title = { Text("Settings") },
        text = { Column {
            Row(Modifier.fillMaxWidth().clickable { showFineSelection = !showFineSelection; prefs.edit().putBoolean("show_fine_selection", showFineSelection).apply(); resetFineTuneSlider() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Fine selection"); Text("Show precision slider and frame count", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Switch(showFineSelection, onCheckedChange = { showFineSelection = it; prefs.edit().putBoolean("show_fine_selection", it).apply(); resetFineTuneSlider() })
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth().clickable { useVideoNameAndFrameNumber = !useVideoNameAndFrameNumber; prefs.edit().putBoolean("use_video_name_and_frame_number", useVideoNameAndFrameNumber).apply() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Name by video and frame"); Text("Use the clip name in saved PNG files", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Switch(useVideoNameAndFrameNumber, onCheckedChange = { useVideoNameAndFrameNumber = it; prefs.edit().putBoolean("use_video_name_and_frame_number", it).apply() })
            }
            HorizontalDivider()
            TextButton(onClick = { showSettingsMenu = false; showChangelogDialog = true }) { Text("Changelog") }
            TextButton(onClick = { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse("https://github.com/tailgunnerx/FrameExtractor"))) }) { Text("GitHub repository") }
        } }, confirmButton = { TextButton(onClick = { showSettingsMenu = false }) { Text("Done") } }
    )
    if (showChangelogDialog) AlertDialog(onDismissRequest = { showChangelogDialog = false }, title = { Text("Frame Extractor") }, text = { Text("Version 1.3\n\nFrame extraction, precise frame stepping, and local PNG saves.") }, confirmButton = { TextButton(onClick = { showChangelogDialog = false }) { Text("Done") } })
    if (savedFileName != null) AlertDialog(
        onDismissRequest = { savedFileName = null }, title = { Text("Frame saved", color = Color(0xFF70C995)) },
        text = { Column { Text(savedFileName!!); Spacer(Modifier.height(6.dp)); Text("Pictures / FrameExtractor", color = MaterialTheme.colorScheme.onSurfaceVariant) } },
        confirmButton = { TextButton(onClick = { savedFileName = null }) { Text("Done") } },
        dismissButton = { TextButton(onClick = { savedFileName = null; videoUri = null; currentBitmap = null }) { Text("Extract another") } }
    )
    if (saveError != null) AlertDialog(
        onDismissRequest = { saveError = null }, title = { Text("Couldn’t save frame") },
        text = { Text(saveError!!) },
        confirmButton = { TextButton(onClick = { saveError = null }) { Text("Done") } },
        dismissButton = { TextButton(onClick = { saveError = null }) { Text("Close") } }
    )
}

/**
 * Decodes a frame optimized for smooth previewing on high-resolution videos (like 4K@60fps in Issue #5).
 * Uses getFrameAtIndex on API 28+ when exact frame indices are known, or scaled preview decoding during active playback/scrubbing.
 */
private fun decodePreviewFrame(
    retriever: MediaMetadataRetriever,
    timeUs: Long,
    videoWidth: Int,
    videoHeight: Int,
    fastPreview: Boolean,
    totalFrames: Int,
    frameTimestampsUs: LongArray?
): Bitmap? {
    try {
        // When paused on a High-Res video, or when video is <= 1080p, decode full quality
        val maxDim = max(videoWidth, videoHeight)
        if (fastPreview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && maxDim > 1280) {
            val scale = 1280f / maxDim.toFloat()
            val dstW = (videoWidth * scale).roundToInt().coerceAtLeast(1)
            val dstH = (videoHeight * scale).roundToInt().coerceAtLeast(1)
            return retriever.getScaledFrameAtTime(
                timeUs,
                MediaMetadataRetriever.OPTION_CLOSEST,
                dstW,
                dstH
            )
        }

        // Use exact hardware frame index lookup on API 28+ when paused if timestamp table is ready
        if (!fastPreview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && frameTimestampsUs != null && frameTimestampsUs.isNotEmpty()) {
            val searchIdx = frameTimestampsUs.binarySearch(timeUs)
            val idx = if (searchIdx >= 0) {
                searchIdx
            } else {
                val insertPos = (-searchIdx - 1).coerceIn(0, frameTimestampsUs.size)
                when {
                    insertPos == 0 -> 0
                    insertPos >= frameTimestampsUs.size -> frameTimestampsUs.lastIndex
                    else -> {
                        val prevDiff = timeUs - frameTimestampsUs[insertPos - 1]
                        val nextDiff = frameTimestampsUs[insertPos] - timeUs
                        if (prevDiff <= nextDiff) insertPos - 1 else insertPos
                    }
                }
            }
            if (totalFrames <= 0 || idx < totalFrames) {
                val indexedBitmap = try {
                    retriever.getFrameAtIndex(idx)
                } catch (_: Exception) {
                    null
                }
                if (indexedBitmap != null) return indexedBitmap
            }
        }

        return retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
    } catch (_: Exception) {
        return null
    }
}

/**
 * Extracts all video sample presentation timestamps (in microseconds) in the background using MediaExtractor.
 * Very fast (~15-30ms for a 60s 60fps video) because it only reads the MP4 sample table without decoding video frames.
 */
private fun extractVideoFrameTimestampsUs(context: android.content.Context, uri: Uri): LongArray? {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(context, uri, null)
        var videoTrackIndex = -1
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("video/")) {
                videoTrackIndex = i
                break
            }
        }
        if (videoTrackIndex == -1) return null
        extractor.selectTrack(videoTrackIndex)

        val timestamps = ArrayList<Long>(4096)
        val maxFramesToIndex = 100_000 // Safety cap (~27 mins @ 60fps)
        while (timestamps.size < maxFramesToIndex) {
            val sampleTime = extractor.sampleTime
            if (sampleTime < 0) break
            timestamps.add(sampleTime)
            if (!extractor.advance()) break
        }
        val array = timestamps.toLongArray()
        array.sort() // Ensure PTS order (since B-frames can be stored in DTS order in container)
        return array
    } catch (_: Exception) {
        return null
    } finally {
        try {
            extractor.release()
        } catch (_: Exception) {}
    }
}

private fun getVideoFileNameBase(context: android.content.Context, uri: Uri): String? {
    val rawName = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
        }
    } catch (_: Exception) {
        null
    } ?: uri.lastPathSegment

    val fileName = rawName?.substringAfterLast('/')?.trim() ?: return null
    if (fileName.isBlank()) return null

    val dotIndex = fileName.lastIndexOf('.')
    val base = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
    val sanitized = base.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
    return sanitized.takeIf { it.isNotBlank() }
}

private fun saveBitmapToPictures(context: android.content.Context, bitmap: Bitmap, fileName: String) {
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/FrameExtractor")
        }
    }

    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        ?: throw Exception("Failed to create MediaStore entry")

    try {
        resolver.openOutputStream(uri)?.use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw Exception("Failed to compress bitmap")
            }
        } ?: throw Exception("Failed to open output stream")

        // Force the gallery to see the file immediately
        android.media.MediaScannerConnection.scanFile(
            context,
            arrayOf(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath + "/FrameExtractor/" + fileName),
            arrayOf("image/png"),
            null
        )
    } catch (e: Exception) {
        // Clean up the empty MediaStore entry if writing failed
        resolver.delete(uri, null, null)
        throw e
    }
}
