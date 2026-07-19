package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: KhaufViewModel by viewModels()
    private var ttsManager: TtsManager? = null
    private val audioSynthManager = AudioSynthManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize TextToSpeech with callback to automatically progress to next scene or stop
        ttsManager = TtsManager(this) {
            runOnUiThread {
                val screenplay = viewModel.activeScreenplay.value
                val currentIndex = viewModel.selectedSceneIndex.value
                if (screenplay != null && viewModel.isPlaying.value) {
                    if (currentIndex < screenplay.scenes.size - 1) {
                        viewModel.selectScene(currentIndex + 1)
                        // Trigger voice and sound for the next scene
                        val nextScene = screenplay.scenes[currentIndex + 1]
                        speakScene(nextScene)
                    } else {
                        viewModel.togglePlayback(false)
                        audioSynthManager.stopSynth()
                        Toast.makeText(this, "Story playback completed", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF050505))
                            .padding(innerPadding)
                    ) {
                        MainNavigationContainer(
                            viewModel = viewModel,
                            audioSynthManager = audioSynthManager,
                            onSpeakScene = { scene -> speakScene(scene) },
                            onStopAudio = {
                                ttsManager?.stop()
                                audioSynthManager.stopSynth()
                            }
                        )
                    }
                }
            }
        }
    }

    private fun speakScene(scene: Scene) {
        val screenplay = viewModel.activeScreenplay.value ?: return
        val isUrdu = viewModel.selectedLanguage.value.contains("Urdu", ignoreCase = true)
        
        // 1. Play Background Music Synth
        audioSynthManager.setBgmType(scene.bgmTrack)
        
        // 2. Trigger instant Sound Effect Synth
        audioSynthManager.triggerSfx(scene.sfxTrack)
        
        // 3. Play Spooky Narration Text-To-Speech
        ttsManager?.speak(
            text = scene.narratorText,
            voiceName = viewModel.selectedNarratorVoice.value,
            isUrdu = isUrdu
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsManager?.shutDown()
        audioSynthManager.stopSynth()
    }
}

@Composable
fun MainNavigationContainer(
    viewModel: KhaufViewModel,
    audioSynthManager: AudioSynthManager,
    onSpeakScene: (Scene) -> Unit,
    onStopAudio: () -> Unit
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val generationMessage by viewModel.generationMessage.collectAsState()
    val isExporting by viewModel.isExporting.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header (Visible on top of pages)
            KhaufHeader(viewModel = viewModel)

            // Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (currentScreen) {
                    ActiveScreen.Dashboard -> DashboardScreen(viewModel = viewModel)
                    ActiveScreen.Editor -> EditorScreen(
                        viewModel = viewModel,
                        audioSynthManager = audioSynthManager,
                        onSpeakScene = onSpeakScene,
                        onStopAudio = onStopAudio
                    )
                    ActiveScreen.SavedProjects -> SavedProjectsScreen(viewModel = viewModel)
                    ActiveScreen.Cloning -> VoiceCloningScreen(viewModel = viewModel)
                }
            }

            // Bottom Navigation
            KhaufBottomNavigation(
                currentScreen = currentScreen,
                onScreenSelected = { screen ->
                    onStopAudio()
                    viewModel.togglePlayback(false)
                    viewModel.setScreen(screen)
                }
            )
        }

        // Ambient overlay when generating
        if (isGenerating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFFDC2626),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "KHAUF AI ENGINE",
                        color = Color(0xFFDC2626),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 4.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = generationMessage,
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Crafting horror screenplay nodes...",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Export MP4 Progress Overlay
        if (isExporting) {
            val exportProgress by viewModel.exportProgress.collectAsState()
            val exportStatus by viewModel.exportStatus.collectAsState()
            val exportedFilePath by viewModel.exportedFilePath.collectAsState()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.95f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .border(1.dp, Color(0xFF450A0A), RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F0F)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MovieFilter,
                            contentDescription = "Exporting",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "COMPILING MP4 CONTAINER",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Resolution: Full HD 1080p • 60 FPS",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        LinearProgressIndicator(
                            progress = exportProgress,
                            color = Color(0xFFDC2626),
                            trackColor = Color(0xFF221111),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = exportStatus,
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(exportProgress * 100).toInt()}%",
                                color = Color(0xFFDC2626),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }

                        if (exportedFilePath != null) {
                            Spacer(modifier = Modifier.height(24.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1E1E1E), RoundedCornerShape(12.dp))
                                    .border(1.dp, Color(0xFF2E2E2E), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Saved",
                                        tint = Color.Green,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Saved to Movies folder:",
                                            color = Color.Gray,
                                            fontSize = 10.sp
                                        )
                                        Text(
                                            text = exportedFilePath ?: "",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { viewModel.dismissExport() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dismiss_export_button")
                            ) {
                                Text("CLOSE STUDIO STUDIO", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KhaufHeader(viewModel: KhaufViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050505))
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "KHAUF",
                    color = Color(0xFFDC2626),
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "AI",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp
                )
            }
            Text(
                text = "CINEMA HORROR STUDIO",
                color = Color.Gray,
                fontSize = 9.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Logo icon / image with deep glow
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFF121212))
                .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_khauf_logo_1784360161922),
                contentDescription = "Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun KhaufBottomNavigation(currentScreen: ActiveScreen, onScreenSelected: (ActiveScreen) -> Unit) {
    NavigationBar(
        containerColor = Color(0xFF050505),
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, Color(0xFF121212), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
    ) {
        NavigationBarItem(
            selected = currentScreen == ActiveScreen.Dashboard,
            onClick = { onScreenSelected(ActiveScreen.Dashboard) },
            icon = { Icon(Icons.Default.Movie, contentDescription = "Studio") },
            label = { Text("Studio", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFFDC2626),
                selectedTextColor = Color(0xFFDC2626),
                unselectedIconColor = Color(0xFF555555),
                unselectedTextColor = Color(0xFF555555),
                indicatorColor = Color(0xFF1F0505)
            ),
            modifier = Modifier.testTag("nav_studio")
        )
        NavigationBarItem(
            selected = currentScreen == ActiveScreen.Editor,
            onClick = { onScreenSelected(ActiveScreen.Editor) },
            icon = { Icon(Icons.Default.EditCalendar, contentDescription = "Timeline") },
            label = { Text("Editor", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFFDC2626),
                selectedTextColor = Color(0xFFDC2626),
                unselectedIconColor = Color(0xFF555555),
                unselectedTextColor = Color(0xFF555555),
                indicatorColor = Color(0xFF1F0505)
            ),
            modifier = Modifier.testTag("nav_editor")
        )
        NavigationBarItem(
            selected = currentScreen == ActiveScreen.Cloning,
            onClick = { onScreenSelected(ActiveScreen.Cloning) },
            icon = { Icon(Icons.Default.MicExternalOn, contentDescription = "Cloning") },
            label = { Text("Cloning", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFFDC2626),
                selectedTextColor = Color(0xFFDC2626),
                unselectedIconColor = Color(0xFF555555),
                unselectedTextColor = Color(0xFF555555),
                indicatorColor = Color(0xFF1F0505)
            ),
            modifier = Modifier.testTag("nav_cloning")
        )
        NavigationBarItem(
            selected = currentScreen == ActiveScreen.SavedProjects,
            onClick = { onScreenSelected(ActiveScreen.SavedProjects) },
            icon = { Icon(Icons.Default.Folder, contentDescription = "Saved") },
            label = { Text("Library", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFFDC2626),
                selectedTextColor = Color(0xFFDC2626),
                unselectedIconColor = Color(0xFF555555),
                unselectedTextColor = Color(0xFF555555),
                indicatorColor = Color(0xFF1F0505)
            ),
            modifier = Modifier.testTag("nav_library")
        )
    }
}

@Composable
fun DashboardScreen(viewModel: KhaufViewModel) {
    val promptText by viewModel.prompt.collectAsState()
    val language by viewModel.selectedLanguage.collectAsState()
    val duration by viewModel.selectedDuration.collectAsState()
    val aspectRatio by viewModel.selectedAspectRatio.collectAsState()
    val visualStyle by viewModel.selectedVisualStyle.collectAsState()
    val narratorVoice by viewModel.selectedNarratorVoice.collectAsState()
    val characterVoice by viewModel.selectedCharacterVoice.collectAsState()
    val clonedVoices by viewModel.clonedVoicesList.collectAsState()

    var showLangDropdown by remember { mutableStateOf(false) }
    var showDurationDropdown by remember { mutableStateOf(false) }
    var showAspectDropdown by remember { mutableStateOf(false) }
    var showStyleDropdown by remember { mutableStateOf(false) }
    var showNarratorDropdown by remember { mutableStateOf(false) }
    var showCharacterDropdown by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Hero Visual Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.2f), RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_khauf_logo_1784360161922),
                    contentDescription = "Hero Image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "NEW CINEMATIC VENTURE",
                        color = Color(0xFFDC2626),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "Write a Prompt. Weave Urdu/Hindi Terror.",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // Prompt Input Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "STORY PROMPT",
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
                TextField(
                    value = promptText,
                    onValueChange = { viewModel.prompt.value = it },
                    placeholder = {
                        Text(
                            "Enter horror concept... e.g. A haunted haveli in Lucknow where clocks run backwards...",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
                        .testTag("prompt_input_field"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF121212),
                        unfocusedContainerColor = Color(0xFF121212),
                        disabledContainerColor = Color(0xFF121212),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        // Configuration Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "STUDIO CONFIGURATION",
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Language selection
                    Box(modifier = Modifier.weight(1f)) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLangDropdown = true },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Language", color = Color.Gray, fontSize = 9.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(language, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Default.Language, contentDescription = "Lang", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = showLangDropdown,
                            onDismissRequest = { showLangDropdown = false },
                            modifier = Modifier.background(Color(0xFF121212))
                        ) {
                            listOf("Urdu", "Hindi").forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang, color = Color.White) },
                                    onClick = {
                                        viewModel.selectedLanguage.value = lang
                                        showLangDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Duration Selection
                    Box(modifier = Modifier.weight(1f)) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDurationDropdown = true },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Video Duration", color = Color.Gray, fontSize = 9.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(duration, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Default.Timer, contentDescription = "Dur", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = showDurationDropdown,
                            onDismissRequest = { showDurationDropdown = false },
                            modifier = Modifier.background(Color(0xFF121212))
                        ) {
                            listOf("5 Minutes", "15 Minutes", "30 Minutes", "60+ Minutes").forEach { d ->
                                DropdownMenuItem(
                                    text = { Text(d, color = Color.White) },
                                    onClick = {
                                        viewModel.selectedDuration.value = d
                                        showDurationDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Aspect ratio selection
                    Box(modifier = Modifier.weight(1f)) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAspectDropdown = true },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Aspect Ratio", color = Color.Gray, fontSize = 9.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(aspectRatio, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Default.AspectRatio, contentDescription = "Aspect", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = showAspectDropdown,
                            onDismissRequest = { showAspectDropdown = false },
                            modifier = Modifier.background(Color(0xFF121212))
                        ) {
                            listOf("16:9 Landscape", "9:16 Portrait", "1:1 Square").forEach { aspect ->
                                DropdownMenuItem(
                                    text = { Text(aspect, color = Color.White) },
                                    onClick = {
                                        viewModel.selectedAspectRatio.value = aspect
                                        showAspectDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Visual Style selection
                    Box(modifier = Modifier.weight(1f)) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showStyleDropdown = true },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Visual Engine", color = Color.Gray, fontSize = 9.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(visualStyle, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Default.MovieFilter, contentDescription = "Style", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = showStyleDropdown,
                            onDismissRequest = { showStyleDropdown = false },
                            modifier = Modifier.background(Color(0xFF121212))
                        ) {
                            listOf("3D Cinematic", "Retro VHS", "Cinematic Unreal", "Dark Sketch").forEach { style ->
                                DropdownMenuItem(
                                    text = { Text(style, color = Color.White) },
                                    onClick = {
                                        viewModel.selectedVisualStyle.value = style
                                        showStyleDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Narrator voice selection
                    Box(modifier = Modifier.weight(1f)) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showNarratorDropdown = true },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Narrator Voice", color = Color.Gray, fontSize = 9.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        narratorVoice.substringBefore(" "),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Default.RecordVoiceOver, contentDescription = "Narrator", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = showNarratorDropdown,
                            onDismissRequest = { showNarratorDropdown = false },
                            modifier = Modifier.background(Color(0xFF121212))
                        ) {
                            val voices = listOf("Kabir (Deep Urdu)", "Aisha (Soft Urdu)", "Raj (Mysterious Hindi)", "Priya (Dramatic Hindi)") + clonedVoices
                            voices.forEach { v ->
                                DropdownMenuItem(
                                    text = { Text(v, color = Color.White) },
                                    onClick = {
                                        viewModel.selectedNarratorVoice.value = v
                                        showNarratorDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Character voice selection
                    Box(modifier = Modifier.weight(1f)) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCharacterDropdown = true },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF1E293B))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Character Accent", color = Color.Gray, fontSize = 9.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        characterVoice.substringBefore(" "),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Default.VolumeUp, contentDescription = "Character", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = showCharacterDropdown,
                            onDismissRequest = { showCharacterDropdown = false },
                            modifier = Modifier.background(Color(0xFF121212))
                        ) {
                            val charVoices = listOf("Zameer (Raspy)", "Farah (Whispering)") + clonedVoices
                            charVoices.forEach { cv ->
                                DropdownMenuItem(
                                    text = { Text(cv, color = Color.White) },
                                    onClick = {
                                        viewModel.selectedCharacterVoice.value = cv
                                        showCharacterDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Action Button: CREATE VIDEO
        item {
            Button(
                onClick = { viewModel.generateVideoProject() },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("create_video_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Spark", tint = Color.White)
                    Text(
                        text = "CREATE VIDEO STORY",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 2.sp
                    )
                }
            }
        }
    }
}

@Composable
fun EditorScreen(
    viewModel: KhaufViewModel,
    audioSynthManager: AudioSynthManager,
    onSpeakScene: (Scene) -> Unit,
    onStopAudio: () -> Unit
) {
    val screenplay by viewModel.activeScreenplay.collectAsState()
    val selectedSceneIndex by viewModel.selectedSceneIndex.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playbackProgress by viewModel.playbackProgress.collectAsState()

    if (screenplay == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Default.Movie, contentDescription = "Empty", tint = Color.DarkGray, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("No active screenplays. Go to Studio to generate!", color = Color.Gray, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { viewModel.setScreen(ActiveScreen.Dashboard) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Go to Studio")
                }
            }
        }
        return
    }

    val activeScene = screenplay!!.scenes.getOrNull(selectedSceneIndex) ?: screenplay!!.scenes.first()

    // Map scene index to resource images beautifully
    val sceneImageRes = when (selectedSceneIndex) {
        0 -> R.drawable.img_horror_cabin_1784360218987
        1 -> R.drawable.img_horror_corridor_1784360183058
        2 -> R.drawable.img_horror_entity_1784360201439
        else -> R.drawable.img_khauf_logo_1784360161922
    }

    // Interactive Ken Burns and flickers in Compose using animation
    val infiniteTransition = rememberInfiniteTransition(label = "HorrorFx")
    val ambientFlicker by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientFlicker"
    )

    // Ken burns slow zoom
    val imageScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.25f else 1.05f,
        animationSpec = tween(7000, easing = LinearEasing),
        label = "KenBurns"
    )

    // Setup simulated progress bar when playing
    LaunchedEffect(isPlaying, selectedSceneIndex) {
        if (isPlaying) {
            onSpeakScene(activeScene)
            val durationSecs = 7
            val steps = 70
            for (i in 1..steps) {
                if (!isPlaying) break
                delay(100)
                viewModel.setPlaybackProgress(i.toFloat() / steps)
            }
            // Auto progression is handled by the TextToSpeech callback!
        } else {
            onStopAudio()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Video Preview Card Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                .testTag("video_player_card")
        ) {
            // Scene Render Visual with Ken Burns effect
            Image(
                painter = painterResource(id = sceneImageRes),
                contentDescription = "Scene Visual",
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(
                    androidx.compose.ui.graphics.ColorMatrix().apply {
                        setToScale(ambientFlicker, ambientFlicker * 0.85f, ambientFlicker * 0.8f, 1.0f) // Ambient red/green horror cast
                    }
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        // Cinematic vignette
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                                radius = size.minDimension * 0.9f
                            )
                        )
                    }
            )

            // Analog VHS scanlines overlay effect
            Canvas(modifier = Modifier.fillMaxSize()) {
                val linesCount = 40
                val heightStep = size.height / linesCount
                for (i in 0 until linesCount) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.12f),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, i * heightStep),
                        size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())
                    )
                }
            }

            // Top overlay showing HUD details
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(if (isPlaying) Color.Red else Color.Gray, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "PLAYING SCENE ${activeScene.sceneNumber}" else "PREVIEW PAUSED",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = "HD 1080P",
                    color = Color.Gray,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Screen subtitles overlay centered at bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = activeScene.narratorText,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Playback Action bar under player
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF1E293B))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.togglePlayback(!isPlaying) },
                        modifier = Modifier
                            .background(Color(0xFFDC2626), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "PlayPause",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Progress track
                    Slider(
                        value = playbackProgress,
                        onValueChange = { viewModel.setPlaybackProgress(it) },
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFDC2626),
                            activeTrackColor = Color(0xFFDC2626),
                            inactiveTrackColor = Color(0xFF221111)
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    // Trigger SFX sound preview manually
                    IconButton(
                        onClick = { audioSynthManager.triggerSfx("Sudden Screech") },
                        modifier = Modifier
                            .background(Color(0xFF450A0A), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationImportant,
                            contentDescription = "Jump Scare Synth",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Timeline scrolling nodes
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STORYTIMELINE",
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Edit Active Nodes",
                    color = Color(0xFFDC2626),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(screenplay!!.scenes) { index, scene ->
                    val isSelected = index == selectedSceneIndex
                    Card(
                        modifier = Modifier
                            .width(130.dp)
                            .clickable {
                                onStopAudio()
                                viewModel.togglePlayback(false)
                                viewModel.selectScene(index)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color(0xFF221111) else Color(0xFF121212)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isSelected) Color(0xFFDC2626) else Color(0xFF1E293B))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SCENE ${scene.sceneNumber}",
                                    color = if (isSelected) Color(0xFFDC2626) else Color.Gray,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = if (scene.bgmTrack.contains("Violin")) Icons.Default.MusicNote else Icons.Default.Sms,
                                    contentDescription = "Bgm",
                                    tint = if (isSelected) Color(0xFFDC2626) else Color.DarkGray,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = scene.title,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = scene.narratorText,
                                color = Color.Gray,
                                fontSize = 9.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Active Scene Timeline Settings and Editing Form
        var narratorTextEdit by remember(activeScene) { mutableStateOf(activeScene.narratorText) }
        var dialogueTextEdit by remember(activeScene) { mutableStateOf(activeScene.characterDialogue ?: "") }
        var selectedBgm by remember(activeScene) { mutableStateOf(activeScene.bgmTrack) }
        var selectedSfx by remember(activeScene) { mutableStateOf(activeScene.sfxTrack) }

        var bgmExpanded by remember { mutableStateOf(false) }
        var sfxExpanded by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F0F)),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "EDIT TIMELINE SCRIPT",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Button(
                                onClick = { viewModel.regenerateSceneVisual(selectedSceneIndex) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F1F1F)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Regen", tint = Color(0xFFDC2626), modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Regen Visual", color = Color.White, fontSize = 9.sp)
                                }
                            }
                        }

                        // Narrator Subtitles Edit
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Subtitles / Narrator Speech (Hindi/Urdu)", color = Color.Gray, fontSize = 9.sp)
                            TextField(
                                value = narratorTextEdit,
                                onValueChange = {
                                    narratorTextEdit = it
                                    viewModel.updateActiveSceneText(narratorTextEdit, dialogueTextEdit, selectedBgm, selectedSfx)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("narrator_text_field"),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFF121212),
                                    unfocusedContainerColor = Color(0xFF121212),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                        }

                        // Character dialogue edit
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Character Scream/Dialogue", color = Color.Gray, fontSize = 9.sp)
                            TextField(
                                value = dialogueTextEdit,
                                onValueChange = {
                                    dialogueTextEdit = it
                                    viewModel.updateActiveSceneText(narratorTextEdit, dialogueTextEdit, selectedBgm, selectedSfx)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dialogue_text_field"),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFF121212),
                                    unfocusedContainerColor = Color(0xFF121212),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                        }

                        // Background Score Track selection
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { bgmExpanded = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color(0xFF1E293B))
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(selectedBgm, fontSize = 10.sp, maxLines = 1)
                                        Icon(Icons.Default.MusicNote, contentDescription = "Bgm", tint = Color(0xFFDC2626), modifier = Modifier.size(12.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = bgmExpanded,
                                    onDismissRequest = { bgmExpanded = false },
                                    modifier = Modifier.background(Color(0xFF121212))
                                ) {
                                    listOf("Eerie Drone", "Heartbeat Tension", "Spooky Violins").forEach { bgm ->
                                        DropdownMenuItem(
                                            text = { Text(bgm, color = Color.White, fontSize = 11.sp) },
                                            onClick = {
                                                selectedBgm = bgm
                                                viewModel.updateActiveSceneText(narratorTextEdit, dialogueTextEdit, selectedBgm, selectedSfx)
                                                bgmExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Sound Effects selection
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { sfxExpanded = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color(0xFF1E293B))
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(selectedSfx, fontSize = 10.sp, maxLines = 1)
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Sfx", tint = Color(0xFFDC2626), modifier = Modifier.size(12.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = sfxExpanded,
                                    onDismissRequest = { sfxExpanded = false },
                                    modifier = Modifier.background(Color(0xFF121212))
                                ) {
                                    listOf("Wind Howl", "Door Creak", "Sudden Screech", "Whispers").forEach { sfx ->
                                        DropdownMenuItem(
                                            text = { Text(sfx, color = Color.White, fontSize = 11.sp) },
                                            onClick = {
                                                selectedSfx = sfx
                                                viewModel.updateActiveSceneText(narratorTextEdit, dialogueTextEdit, selectedBgm, selectedSfx)
                                                sfxExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export Action Row
            item {
                Button(
                    onClick = { viewModel.startMp4Export() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("export_video_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Export")
                        Text("EXPORT CINEMATIC VIDEO (MP4)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SavedProjectsScreen(viewModel: KhaufViewModel) {
    val projectsList by viewModel.savedProjects.collectAsState()

    if (projectsList.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Default.FolderOpen, contentDescription = "Library", tint = Color.DarkGray, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("No horror screenplays stored in Library. Generate one!", color = Color.Gray, textAlign = TextAlign.Center)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Text(
                text = "SAVED HORROR SCREENPLAYS",
                color = Color.Gray,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        items(projectsList) { project ->
            val formattedDate = remember(project.createdAt) {
                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(project.createdAt))
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.loadProject(project) }
                    .testTag("saved_project_card_${project.id}"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = project.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.deleteProject(project.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Concept: ${project.prompt}",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF221111), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(project.language, color = Color(0xFFDC2626), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF1F1F1F), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(project.duration, color = Color.Gray, fontSize = 9.sp)
                            }
                        }
                        Text(
                            text = formattedDate,
                            color = Color.DarkGray,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceCloningScreen(viewModel: KhaufViewModel) {
    val cloneVoiceName by viewModel.cloneVoiceName.collectAsState()
    val hasConsent by viewModel.hasCloningConsent.collectAsState()
    val isRecording by viewModel.isRecordingVoice.collectAsState()
    val voiceSampleRecorded by viewModel.voiceSampleRecorded.collectAsState()
    val cloningProgress by viewModel.cloningProgress.collectAsState()

    // Simulate animated waveform bars during voice cloning simulation
    val infiniteTransition = rememberInfiniteTransition(label = "Waves")
    val waveHeightMultiplier by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "waveHeight"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Text(
                text = "SECURE VOICE CLONING",
                color = Color.Gray,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // Mandatory ethical notice card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A0A0A)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF991B1B).copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Consent",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ETHICAL CLONING DECLARATION",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                    Text(
                        text = "This application strictly requires authorized user voice consent. Exact digital synthesis of unauthorised third-party voices or public figures is forbidden to prevent synthetic identity theft.",
                        color = Color.LightGray,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Setup cloning profile fields
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Voice Alias / Name", color = Color.Gray, fontSize = 10.sp)
                        TextField(
                            value = cloneVoiceName,
                            onValueChange = { viewModel.cloneVoiceName.value = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clone_voice_name_field"),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF1C1C1C),
                                unfocusedContainerColor = Color(0xFF1C1C1C),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                    }

                    // Recording sample capture
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F0F0F), RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Extract Voice Signature (Speak for 5 seconds)", color = Color.LightGray, fontSize = 11.sp)

                        if (isRecording) {
                            // Animated audio waveform
                            Row(
                                modifier = Modifier
                                    .height(40.dp)
                                    .fillMaxWidth(0.6f),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(8) { idx ->
                                    val h = remember(idx) { (15..40).random() }
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height((h * waveHeightMultiplier).dp)
                                            .background(Color(0xFFDC2626), RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                            Text("Recording mic feed... Speak clearly", color = Color(0xFFDC2626), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        } else if (voiceSampleRecorded) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Done", tint = Color.Green, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Voice sample captured successfully!", color = Color.Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(Color.Gray, CircleShape)
                            )
                            Text("Mic Idle • Click record to begin speak", color = Color.Gray, fontSize = 10.sp)
                        }

                        Button(
                            onClick = {
                                if (isRecording) viewModel.stopVoiceRecording() else viewModel.startVoiceRecording()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) Color.DarkGray else Color(0xFFDC2626)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("record_sample_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = "Mic")
                                Text(if (isRecording) "Stop Capture" else "Record Voice Sample", fontSize = 11.sp)
                            }
                        }
                    }

                    // Ethical consent checkbox
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.hasCloningConsent.value = !hasConsent },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = hasConsent,
                            onCheckedChange = { viewModel.hasCloningConsent.value = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color(0xFFDC2626),
                                uncheckedColor = Color.Gray,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier.testTag("voice_clone_consent_checkbox")
                        )
                        Text(
                            text = "I declare that I am the owner of this voice and consent to local AI synthesis operations.",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (cloningProgress > 0f) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = cloningProgress,
                                color = Color(0xFFDC2626),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Analyzing speech signatures... ${(cloningProgress * 100).toInt()}%", color = Color.Gray, fontSize = 10.sp)
                        }
                    }

                    // Action trigger
                    Button(
                        onClick = { viewModel.createVoiceClone() },
                        enabled = hasConsent && voiceSampleRecorded && cloningProgress == 0f,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDC2626),
                            disabledContainerColor = Color(0xFF1E1E1E)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_clone_button")
                    ) {
                        Text("EXTRACT & CLONE SECURE VOICE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
