package com.example.ui.components

import android.annotation.SuppressLint
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ClipWaveApp
import com.example.data.ai.GeneratedImageResult
import com.example.data.ai.GeneratedMusicResult
import com.example.data.ai.GeneratedVideoResult
import com.example.data.ai.GroundedTrendResult
import com.example.data.ai.LiveVoiceMessage
import com.example.data.ai.MusicGenMode
import com.example.data.ai.VideoAspectRatio
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.ClipWaveAccent
import com.example.ui.theme.ClipWaveAmber
import com.example.ui.theme.ClipWaveCyan
import com.example.ui.theme.ClipWavePink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class StudioTab {
    VIDEO_AI,
    IMAGE_AI,
    VOICE_LIVE,
    MUSIC_AI,
    SEARCH_AI,
    SCENE_3D
}

@Composable
fun AiStudioScreen(
    strings: AppStrings,
    canAddToTimeline: Boolean,
    onInsertImageToTimeline: (filePath: String, label: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as ClipWaveApp).aiStudioRepository
    }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(StudioTab.VIDEO_AI) }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_studio_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                }
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = ClipWaveAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.aiStudio,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Tab Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioTabChip(StudioTab.VIDEO_AI, activeTab, strings.tabVideoAi, Icons.Filled.Movie) {
                    activeTab = StudioTab.VIDEO_AI
                }
                StudioTabChip(StudioTab.IMAGE_AI, activeTab, strings.tabImageAi, Icons.Filled.Image) {
                    activeTab = StudioTab.IMAGE_AI
                }
                StudioTabChip(StudioTab.VOICE_LIVE, activeTab, strings.tabVoiceLive, Icons.Filled.GraphicEq) {
                    activeTab = StudioTab.VOICE_LIVE
                }
                StudioTabChip(StudioTab.MUSIC_AI, activeTab, strings.tabMusicAi, Icons.Filled.MusicNote) {
                    activeTab = StudioTab.MUSIC_AI
                }
                StudioTabChip(StudioTab.SEARCH_AI, activeTab, strings.tabSearchAi, Icons.Filled.Search) {
                    activeTab = StudioTab.SEARCH_AI
                }
                StudioTabChip(StudioTab.SCENE_3D, activeTab, strings.tab3dStudio, Icons.Filled.ViewInAr) {
                    activeTab = StudioTab.SCENE_3D
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (activeTab != StudioTab.SCENE_3D) {
                FirebaseRequiredNoticeBanner(
                    title = strings.firebaseRequiredBannerTitle,
                    body = strings.firebaseRequiredBannerBody,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    StudioTab.VIDEO_AI -> VideoAiTab(
                        strings = strings,
                        canAddToTimeline = canAddToTimeline,
                        onGenerate = { prompt, uri, ratio ->
                            repository.generateVideo(context, prompt, uri, ratio)
                        },
                        onAddPosterToTimeline = { path, label ->
                            onInsertImageToTimeline(path, label)
                            scope.launch { snackbarHostState.showSnackbar(strings.addedToTimelineToast) }
                        }
                    )

                    StudioTab.IMAGE_AI -> ImageAiTab(
                        strings = strings,
                        canAddToTimeline = canAddToTimeline,
                        onGenerate = { prompt, uri ->
                            repository.generateOrEditImage(context, prompt, uri)
                        },
                        onAddToTimeline = { path, label ->
                            onInsertImageToTimeline(path, label)
                            scope.launch { snackbarHostState.showSnackbar(strings.addedToTimelineToast) }
                        }
                    )

                    StudioTab.VOICE_LIVE -> VoiceLiveTab(
                        strings = strings,
                        onSendTurn = { msg -> repository.sendLiveVoiceTurn(msg) }
                    )

                    StudioTab.MUSIC_AI -> MusicAiTab(
                        strings = strings,
                        onGenerate = { prompt, mode -> repository.generateMusic(prompt, mode) }
                    )

                    StudioTab.SEARCH_AI -> SearchGroundingTab(
                        strings = strings,
                        onSearch = { query -> repository.searchGroundedTrends(query) }
                    )

                    StudioTab.SCENE_3D -> Scene3dTab(
                        strings = strings,
                        canAddToTimeline = canAddToTimeline,
                        onSnapshotSaved = { path ->
                            onInsertImageToTimeline(path, "3D Studio Frame")
                            scope.launch { snackbarHostState.showSnackbar(strings.addedToTimelineToast) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioTabChip(
    tab: StudioTab,
    active: StudioTab,
    label: String,
    icon: ImageVector,
    onSelect: () -> Unit
) {
    FilterChip(
        selected = tab == active,
        onClick = onSelect,
        leadingIcon = {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        label = { Text(label) },
        modifier = Modifier.testTag("studio_tab_${tab.name}")
    )
}

@Composable
private fun FirebaseRequiredNoticeBanner(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ClipWaveAmber.copy(alpha = 0.14f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, ClipWaveAmber.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .testTag("firebase_required_notice")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = ClipWaveAmber,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VideoAiTab(
    strings: AppStrings,
    canAddToTimeline: Boolean,
    onGenerate: suspend (String, String?, VideoAspectRatio) -> GeneratedVideoResult,
    onAddPosterToTimeline: (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var attachedPhotoUri by remember { mutableStateOf<String?>(null) }
    var ratio by remember { mutableStateOf(VideoAspectRatio.PORTRAIT_9_16) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GeneratedVideoResult?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> attachedPhotoUri = uri?.toString() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            placeholder = { Text(strings.promptHint) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (attachedPhotoUri == null) strings.pickReferencePhoto else "Photo Attached")
            }
            if (attachedPhotoUri != null) {
                IconButton(onClick = { attachedPhotoUri = null }) {
                    Icon(Icons.Filled.Close, contentDescription = strings.clearPhoto)
                }
            }
        }

        Text(text = strings.aspectRatioLabel, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VideoAspectRatio.entries.forEach { option ->
                FilterChip(
                    selected = ratio == option,
                    onClick = { ratio = option },
                    label = { Text(option.label) }
                )
            }
        }

        Button(
            onClick = {
                scope.launch {
                    loading = true
                    result = onGenerate(prompt, attachedPhotoUri, ratio)
                    loading = false
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                Text("${strings.generateBtn} (gemini-omni-1.2-flash)")
            }
        }

        result?.let { res ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(res.modelLabel, style = MaterialTheme.typography.labelMedium, color = ClipWaveCyan)
                    AsyncImage(
                        model = File(res.posterPath),
                        contentDescription = res.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (res.aspectRatio == VideoAspectRatio.LANDSCAPE_16_9) 16f / 9f else 9f / 16f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text(res.previewSummary, style = MaterialTheme.typography.bodyMedium)
                    if (canAddToTimeline) {
                        OutlinedButton(
                            onClick = { onAddPosterToTimeline(res.posterPath, res.title.take(20)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.addToTimeline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageAiTab(
    strings: AppStrings,
    canAddToTimeline: Boolean,
    onGenerate: suspend (String, String?) -> GeneratedImageResult,
    onAddToTimeline: (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var sourceUri by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GeneratedImageResult?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> sourceUri = uri?.toString() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            placeholder = { Text(strings.promptHint) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (sourceUri == null) strings.pickReferencePhoto else "Photo Attached (Edit Mode)")
            }
            if (sourceUri != null) {
                IconButton(onClick = { sourceUri = null }) {
                    Icon(Icons.Filled.Close, contentDescription = strings.clearPhoto)
                }
            }
        }

        Button(
            onClick = {
                scope.launch {
                    loading = true
                    result = onGenerate(prompt, sourceUri)
                    loading = false
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                Text("${strings.generateBtn} (gemini-nano-banana-2.1)")
            }
        }

        result?.let { res ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(res.modelLabel, style = MaterialTheme.typography.labelMedium, color = ClipWaveCyan)
                    AsyncImage(
                        model = File(res.imagePath),
                        contentDescription = res.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (canAddToTimeline) {
                        Button(
                            onClick = { onAddToTimeline(res.imagePath, res.title.take(20)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.addToTimeline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceLiveTab(
    strings: AppStrings,
    onSendTurn: suspend (String) -> LiveVoiceMessage
) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var messages by remember {
        mutableStateOf(
            listOf(
                LiveVoiceMessage(
                    isUser = false,
                    text = "[Sample Live Session — Firebase Required] Ready to brainstorm cuts, pacing, or hooks with gemini-3.8-live.",
                    timestampLabel = "gemini-3.8-live"
                )
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            messages.forEach { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (msg.isUser) ClipWaveAccent.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (msg.isUser) ClipWaveAccent.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (msg.isUser) "You" else msg.timestampLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (msg.isUser) ClipWaveAccent else ClipWaveCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(strings.askVoiceHint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val userText = input.trim().ifBlank { "Suggest pacing for a travel reel" }
                    input = ""
                    messages = messages + LiveVoiceMessage(true, userText, "Now")
                    scope.launch {
                        loading = true
                        val reply = onSendTurn(userText)
                        messages = messages + reply
                        loading = false
                    }
                },
                enabled = !loading,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ClipWaveAccent)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sendVoiceTurn, tint = Color.White)
            }
        }
    }
}

@Composable
private fun MusicAiTab(
    strings: AppStrings,
    onGenerate: suspend (String, MusicGenMode) -> GeneratedMusicResult
) {
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(MusicGenMode.CLIP_30S) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GeneratedMusicResult?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            placeholder = { Text(strings.promptHint) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == MusicGenMode.CLIP_30S,
                onClick = { mode = MusicGenMode.CLIP_30S },
                label = { Text(strings.musicClip30s) }
            )
            FilterChip(
                selected = mode == MusicGenMode.PRO_FULL,
                onClick = { mode = MusicGenMode.PRO_FULL },
                label = { Text(strings.musicProFull) }
            )
        }

        Button(
            onClick = {
                scope.launch {
                    loading = true
                    result = onGenerate(prompt, mode)
                    loading = false
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                Text("${strings.generateBtn} (${mode.modelId})")
            }
        }

        result?.let { track ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(track.modelLabel, style = MaterialTheme.typography.labelMedium, color = ClipWaveCyan)
                    Text(track.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${track.durationSec}s • ${track.bpm} BPM • ${track.moodTags.joinToString(" • ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchGroundingTab(
    strings: AppStrings,
    onSearch: suspend (String) -> GroundedTrendResult
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GroundedTrendResult?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.searchTrendsHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                scope.launch {
                    loading = true
                    result = onSearch(query)
                    loading = false
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                Text("${strings.searchBtn} (gemini-4-hydrogen)")
            }
        }

        result?.let { res ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(res.summary, style = MaterialTheme.typography.bodyLarge)
                    res.sources.forEach { src ->
                        Text(
                            text = "• $src",
                            style = MaterialTheme.typography.labelMedium,
                            color = ClipWaveCyan
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Scene3dTab(
    strings: AppStrings,
    canAddToTimeline: Boolean,
    onSnapshotSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onSnapshotCaptured(dataUrl: String) {
                                val base64Data = dataUrl.substringAfter("base64,", "")
                                if (base64Data.isBlank()) return
                                scope.launch(Dispatchers.IO) {
                                    val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                                    val dir = File(ctx.cacheDir, "studio_3d").apply { mkdirs() }
                                    val out = File(dir, "3d_${UUID.randomUUID()}.png")
                                    FileOutputStream(out).use { it.write(bytes) }
                                    withContext(Dispatchers.Main) {
                                        onSnapshotSaved(out.absolutePath)
                                    }
                                }
                            }
                        },
                        "AndroidBridge"
                    )
                    loadUrl("file:///android_asset/clipwave_3d_studio.html")
                    webViewRef = this
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("scene_3d_webview")
        )

        if (canAddToTimeline) {
            Button(
                onClick = {
                    webViewRef?.evaluateJavascript("window.captureClipWaveSnapshot();", null)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .testTag("capture_3d_snapshot_button")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.capture3dSnapshot)
            }
        }
    }
}
