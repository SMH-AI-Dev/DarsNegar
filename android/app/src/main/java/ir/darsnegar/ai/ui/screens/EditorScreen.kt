package ir.darsnegar.ai.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.core.fa
import ir.darsnegar.ai.core.formatFileSize
import ir.darsnegar.ai.core.formatDuration
import ir.darsnegar.ai.core.formatDurationMs
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.Resolution
import ir.darsnegar.ai.data.model.Scene
import ir.darsnegar.ai.data.model.VisualKind
import ir.darsnegar.ai.ui.EditorUiState
import ir.darsnegar.ai.ui.EditorViewModel
import ir.darsnegar.ai.voice.VoiceRecorder
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.ExoVideoPlayer
import ir.darsnegar.ai.ui.components.InfoBanner
import ir.darsnegar.ai.ui.components.Pill
import ir.darsnegar.ai.ui.components.ScreenHeader
import ir.darsnegar.ai.ui.components.SectionHeader
import ir.darsnegar.ai.ui.components.StoryboardPlayer
import ir.darsnegar.ai.ui.components.BannerTone

private val editorTabs = listOf("سناریو", "پیش‌نمایش", "تلفظ", "ارزشیابی", "خروجی")

@Composable
fun EditorScreen(
    container: AppContainer,
    projectId: String,
    onBack: () -> Unit,
    onOpenAssets: () -> Unit,
) {
    val vm: EditorViewModel = viewModel(
        key = "editor-$projectId",
        factory = EditorViewModel.factory(container, projectId),
    )
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }

    if (state.loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val project = state.project
    if (project == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader("پروژه", onBack = onBack)
            InfoBanner(
                modifier = Modifier.padding(20.dp),
                text = state.error ?: "پروژه پیدا نشد.",
                tone = BannerTone.WARN,
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = project.title,
            subtitle = "${project.bookTitle} • ${project.lessonTitle}",
            onBack = onBack,
            actions = {
                if (state.saving) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = { vm.save() }) {
                        Icon(Icons.Filled.Save, contentDescription = "ذخیره")
                    }
                }
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (project.approved) Pill("تأییدشده", color = Teal, filled = true) else Pill("پیش‌نویس", color = Amber, filled = true)
            Spacer(Modifier.width(8.dp))
            Pill("${project.plan.scenes.size} صحنه", color = Teal)
            Spacer(Modifier.width(6.dp))
            Pill(project.settings.aspect.label, color = Amber)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = vm::approve) {
                Text(if (project.approved) "لغو تأیید" else "تأیید نهایی")
            }
        }

        ScrollableTabRow(
            selectedTabIndex = tab,
            edgePadding = 12.dp,
            containerColor = Color.Transparent,
            contentColor = Teal,
        ) {
            editorTabs.forEachIndexed { index, title ->
                Tab(
                    selected = tab == index,
                    onClick = { tab = index },
                    text = { Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = if (tab == index) FontWeight.Bold else FontWeight.Normal) },
                )
            }
        }

        (state.message ?: state.error)?.let { msg ->
            InfoBanner(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                text = msg,
                tone = if (state.error != null) BannerTone.WARN else BannerTone.SUCCESS,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
        ) {
            when (tab) {
                0 -> ScriptTab(state, vm)
                1 -> PreviewTab(state, vm)
                2 -> PronunciationTab(state, vm)
                3 -> AssessmentTab(state, vm)
                else -> ExportTab(state, vm, container, onOpenAssets)
            }
        }
    }
}

@Composable
private fun ScriptTab(state: EditorUiState, vm: EditorViewModel) {
    val project = state.project ?: return
    val scene = project.plan.scenes.getOrNull(state.selectedScene)

    SectionHeader("صحنه‌های سناریو", "برای ویرایش، هر صحنه را انتخاب کنید")
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        OutlinedButton(onClick = vm::regenerateVariation, modifier = Modifier.fillMaxWidth()) {
            Text("🎲 تنوع تازه بساز — موشن‌گرافی و سبک جدید")
        }
        Text(
            "متن صحنه‌هایی که ویرایش کرده‌اید حفظ می‌شود؛ فقط ترکیب موشن‌گرافی، سبک و گذارها از نو ساخته می‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(project.plan.scenes.size) { index ->
            val s = project.plan.scenes[index]
            val selected = index == state.selectedScene
            Column(
                modifier = Modifier
                    .width(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) Teal.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable { vm.selectScene(index) }
                    .padding(11.dp),
            ) {
                Text(
                    "صحنهٔ ${(index + 1).fa()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    s.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${s.durationSec.toInt().fa()} ثانیه • ${s.visual.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        item {
            Column(
                modifier = Modifier
                    .width(90.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Teal.copy(alpha = 0.10f))
                    .clickable { vm.addScene() }
                    .padding(11.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Teal)
                Text("صحنهٔ نو", style = MaterialTheme.typography.labelSmall, color = Teal)
            }
        }
    }

    if (scene != null) {
        SectionHeader("ویرایش صحنهٔ ${(state.selectedScene + 1).fa()}")
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(
                    value = scene.title,
                    onValueChange = { value -> vm.updateScene(state.selectedScene) { it.copy(title = value) } },
                    label = { Text("عنوان صحنه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = scene.narration,
                    onValueChange = { value -> vm.updateScene(state.selectedScene) { it.copy(narration = value) } },
                    label = { Text("متن روایت (برای گفتار و زیرنویس)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text("نکته‌های نمایش‌داده‌شده", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                scene.bullets.forEachIndexed { bulletIndex, bullet ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = bullet,
                            onValueChange = { value ->
                                vm.updateScene(state.selectedScene) { s ->
                                    val list = s.bullets.toMutableList()
                                    if (bulletIndex in list.indices) list[bulletIndex] = value
                                    s.copy(bullets = list)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                        )
                        IconButton(onClick = {
                            vm.updateScene(state.selectedScene) { s ->
                                s.copy(bullets = s.bullets.filterIndexed { i, _ -> i != bulletIndex })
                            }
                        }) { Icon(Icons.Filled.Close, contentDescription = "حذف نکته", tint = MaterialTheme.colorScheme.outline) }
                    }
                }
                TextButton(onClick = {
                    vm.updateScene(state.selectedScene) { it.copy(bullets = it.bullets + "نکتهٔ تازه") }
                }) { Text("+ افزودن نکته") }

                Spacer(Modifier.height(6.dp))
                Text(
                    "مدت صحنه: ${scene.durationSec.toInt().fa()} ثانیه",
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = scene.durationSec,
                    onValueChange = { value -> vm.updateScene(state.selectedScene) { it.copy(durationSec = value) } },
                    valueRange = 3f..30f,
                    steps = 26,
                )

                Text("نوع نمایش دیداری", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(VisualKind.entries) { kind ->
                        val selected = scene.visual == kind
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Teal.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .clickable { vm.updateScene(state.selectedScene) { it.copy(visual = kind) } }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                kind.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { vm.moveScene(state.selectedScene, -1) }) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("بالا")
                    }
                    OutlinedButton(onClick = { vm.moveScene(state.selectedScene, 1) }) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("پایین")
                    }
                    OutlinedButton(onClick = { vm.previewSceneAudio(state.selectedScene) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("شنیدن")
                    }
                    OutlinedButton(onClick = { vm.deleteScene(state.selectedScene) }) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("حذف")
                    }
                }
            }
        }

        SectionHeader("گویندهٔ این پروژه")
        VoicePicker(state, vm)
    }
}

@Composable
private fun VoicePicker(state: EditorUiState, vm: EditorViewModel) {
    if (state.voices.isEmpty()) {
        InfoBanner(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = if (state.persianAvailable) "هیچ صدای فارسی فعالی پیدا نشد." else
                "موتور گفتار فارسی روی دستگاه در دسترس نیست؛ خروجی با زیرنویس ساخته می‌شود.",
            tone = BannerTone.WARN,
        )
    }
    state.voices.forEach { voice ->
        val selected = state.voiceId == voice.id
        ElevatedCardContainer(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
            onClick = { vm.setVoice(voice.id) },
        ) {
            Row(
                modifier = Modifier
                    .background(if (selected) Teal.copy(alpha = 0.10f) else Color.Transparent)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null, tint = Teal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(voice.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${voice.style} • ${voice.model}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Teal, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PreviewTab(state: EditorUiState, vm: EditorViewModel) {
    val project = state.project ?: return
    val scene = project.plan.scenes.getOrNull(state.selectedScene)
    SectionHeader("پیش‌نمایش زنده", "همان موتور رندر که خروجی MP4 را می‌سازد")
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        StoryboardPlayer(
            scenes = project.plan.scenes,
            style = project.settings.style,
            aspect = project.settings.aspect,
            title = project.lessonTitle,
            playing = state.playing,
            startScene = state.selectedScene,
            captions = project.settings.captions,
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = vm::togglePlay) {
            Icon(if (state.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (state.playing) "توقف" else "پخش سناریو")
        }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = vm::stopAudio) { Text("قطع صدا") }
    }

    if (scene != null) {
        SectionHeader("صحنهٔ انتخاب‌شده")
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(scene.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    scene.narration,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(scene.visual.name, color = Teal, filled = true)
                    Pill("${scene.durationSec.toInt().fa()} ثانیه", color = Amber)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { vm.previewSceneAudio(state.selectedScene) }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("شنیدن روایت این صحنه")
                }
            }
        }
    }

    SectionHeader("سبک و قاب")
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(AnimationStyle.entries) { style ->
            val selected = project.settings.style == style
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) Teal.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .clickable { vm.updateSettings(style = style) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    style.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PronunciationTab(state: EditorUiState, vm: EditorViewModel) {
    val project = state.project ?: return
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val recorder = remember { VoiceRecorder() }
    var wrong by rememberSaveable { mutableStateOf("") }
    var correct by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf("scene") }
    var recording by remember { mutableStateOf(false) }
    var recordError by remember { mutableStateOf<String?>(null) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.release()
            player?.release()
        }
    }

    fun togglePlay(path: String) {
        if (playingPath == path) {
            runCatching { player?.stop() }
            player?.release()
            player = null
            playingPath = null
            return
        }
        player?.release()
        val mp = MediaPlayer()
        try {
            mp.setDataSource(path)
            mp.prepare()
            mp.setOnCompletionListener { playingPath = null }
            mp.start()
            player = mp
            playingPath = path
        } catch (e: Exception) {
            mp.release()
            recordError = "پخش ضبط ممکن نشد."
        }
    }

    fun startOrStopRecording() {
        if (recording) {
            recorder.stop()
            return
        }
        scope = "scene"
        coroutineScope.launch {
            recording = true
            recordError = null
            val scene = project.plan.scenes.getOrNull(state.selectedScene)
            val dir = File(context.filesDir, "pronunciation").apply { mkdirs() }
            val out = File(dir, "${UUID.randomUUID()}.wav")
            val pcm = recorder.record(out, maxSeconds = 30)
            recording = false
            if (pcm != null && out.exists() && out.length() > 0) {
                vm.addOverride(
                    sceneIndex = state.selectedScene,
                    wrong = wrong.ifBlank { scene?.narration?.take(80) ?: "تلفظ" },
                    correct = correct.ifBlank { scene?.narration?.take(80) ?: "تلفظ صحیح" },
                    scope = "scene",
                    audioPath = out.absolutePath,
                )
                wrong = ""
                correct = ""
            } else {
                out.delete()
                recordError = "ضبط نشد؛ دسترسی میکروفون را بررسی کنید و دوباره تلاش کنید."
            }
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startOrStopRecording()
        else recordError = "دسترسی میکروفون داده نشد؛ ضبط تلفظ ممکن نیست."
    }
    val onRecordClick: () -> Unit = {
        if (recording ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startOrStopRecording()
        } else {
            recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    InfoBanner(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        text = "دو راه دارید: شکل درست واژه را بنویسید تا گفتار دستگاه همان را بخواند، یا جملهٔ درست را با صدای خودتان ضبط کنید. " +
            "در حالت ضبط، صدای ضبط‌شدهٔ شما در ساخت ویدیو جایگزین گفتار همان صحنه می‌شود و بقیهٔ ویدیو دست نمی‌خورد.",
        tone = BannerTone.INFO,
    )
    recordError?.let { msg ->
        InfoBanner(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            text = msg,
            tone = BannerTone.WARN,
        )
    }

    SectionHeader("اصلاح تازه")
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            OutlinedTextField(
                value = wrong,
                onValueChange = { wrong = it },
                label = { Text("عبارت اشتباه گوینده") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = correct,
                onValueChange = { correct = it },
                label = { Text("شکل درست (مثلاً با اِعراب یا املای آوایی)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("scene" to "همین صحنه", "global" to "کل پروژه").forEach { (key, label) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (scope == key) Teal.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable { scope = key }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (scope == key) Teal else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRecordClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    if (recording) Icons.Filled.Close else Icons.Filled.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (recording) "توقف ضبط و ثبت تلفظ" else "🎙 ضبط تلفظ صحیح با صدای من (همین صحنه)")
            }
            if (recording) {
                Text(
                    "حالا جملهٔ درست را بلند و واضح بخوانید… حداکثر ۳۰ ثانیه.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    vm.addOverride(state.selectedScene, wrong, correct, scope)
                    wrong = ""
                    correct = ""
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("ثبت اصلاح متنی (بدون ضبط)") }
        }
    }

    SectionHeader("اصلاح‌های ثبت‌شده", "${state.overrides.size} مورد")
    if (state.overrides.isEmpty()) {
        Text(
            "هنوز اصلاحی ثبت نشده است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
    state.overrides.forEach { override ->
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("«${override.originalText}» ← «${override.replacementText}»", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (override.scope == "global") "کل پروژه" else "صحنهٔ ${project.plan.scenes.indexOfFirst { it.id == override.sceneId } + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!override.audioPath.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Pill("🎙 ضبط معلم — در ویدیو جایگزین می‌شود", color = Teal)
                    }
                }
                if (!override.audioPath.isNullOrBlank()) {
                    IconButton(onClick = { togglePlay(override.audioPath!!) }) {
                        Icon(
                            if (playingPath == override.audioPath) Icons.Filled.Close else Icons.Filled.PlayArrow,
                            contentDescription = "پخش ضبط",
                            tint = Teal,
                        )
                    }
                }
                IconButton(onClick = { vm.deleteOverride(override.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف اصلاح", tint = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
private fun AssessmentTab(state: EditorUiState, vm: EditorViewModel) {
    val context = LocalContext.current
    InfoBanner(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        text = "ارزشیابی از سؤال‌های درس و هدف‌های سناریو ساخته می‌شود. سؤال‌های تولیدشده «پیش‌نویس» هستند و پیش از استفادهٔ کلاسی باید توسط معلم بازبینی شوند.",
        tone = BannerTone.INFO,
    )
    Button(
        onClick = vm::generateAssessment,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) { Text("تولید ارزشیابی از این درس") }

    if (state.assessment.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${state.assessment.size} مورد", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                val text = buildString {
                    appendLine("ارزشیابی درس")
                    appendLine()
                    state.assessment.forEachIndexed { index, item ->
                        appendLine("${index + 1}. ${item.question}")
                        item.options.forEachIndexed { i, option ->
                            val prefix = if (i == item.answerIndex) "✓" else "•"
                            appendLine("   $prefix $option")
                        }
                        if (item.explanation.isNotBlank()) appendLine("   توضیح: ${item.explanation}")
                        appendLine()
                    }
                }
                runCatching {
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "ارزشیابی درس")
                                putExtra(Intent.EXTRA_TEXT, text)
                            },
                            "اشتراک ارزشیابی",
                        )
                    )
                }
            }) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("اشتراک")
            }
        }
        state.assessment.forEachIndexed { index, item ->
            ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)) {
                Column(modifier = Modifier.padding(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pill(
                            when (item.kind) {
                                "short_answer" -> "پاسخ کوتاه"
                                "flashcard" -> "کارت مرور"
                                else -> "چندگزینه‌ای"
                            },
                            color = Teal,
                            filled = true,
                        )
                        Spacer(Modifier.weight(1f))
                        if (item.approved) Pill("تأییدشده", color = Teal) else Pill("پیش‌نویس", color = Amber)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("${index + 1}. ${item.question}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    item.options.forEachIndexed { i, option ->
                        Row(modifier = Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (i == item.answerIndex) Icons.Filled.Check else Icons.Filled.Close,
                                contentDescription = null,
                                tint = if (i == item.answerIndex) Teal else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(option, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (item.explanation.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(item.explanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { vm.toggleAssessmentApproved(item.id) }) {
                        Text(if (item.approved) "برداشتن تأیید" else "تأیید این سؤال")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportTab(
    state: EditorUiState,
    vm: EditorViewModel,
    container: AppContainer,
    onOpenAssets: () -> Unit,
) {
    val project = state.project ?: return
    val context = LocalContext.current
    var playingUri by remember { mutableStateOf<String?>(null) }

    InfoBanner(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        text = "ویدیو با رمزگذار H.264 و صدای AAC روی همین دستگاه ساخته می‌شود. اگر صدای انتخاب‌شده در دسترس نباشد، " +
            "خروجی با زیرنویس و موسیقی ساخته می‌شود و همین موضوع در گزارش خروجی نوشته می‌شود.",
        tone = BannerTone.INFO,
    )

    SectionHeader("تنظیمات خروجی")
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AspectRatio.entries.forEach { ratio ->
            SelectChip(
                title = ratio.label,
                selected = project.settings.aspect == ratio,
                modifier = Modifier.weight(1f),
                onClick = { vm.updateSettings(aspect = ratio) },
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Resolution.entries.forEach { res ->
            SelectChip(
                title = res.label,
                selected = project.settings.resolution == res,
                modifier = Modifier.weight(1f),
                onClick = { vm.updateSettings(resolution = res) },
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    ToggleLine("زیرنویس", project.settings.captions) { vm.updateSettings(captions = it) }
    ToggleLine("موسیقی پس‌زمینه", project.settings.music) { vm.updateSettings(music = it) }
    ToggleLine("نشان درس‌نگار", project.settings.watermark) { vm.updateSettings(watermark = it) }

    SectionHeader("مدت زمان ویدیو")
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                "مدت زمان تولیدی: ${formatDuration(project.settings.durationSec.toFloat())} • حداقل ۱ دقیقه • حداکثر ۶۰ دقیقه",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            Slider(
                value = project.settings.durationSec.toFloat(),
                onValueChange = { vm.updateSettings(durationSec = it.toInt()) },
                valueRange = 60f..3600f,
            )
        }
    }

    SectionHeader("ساخت ویدیو")
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Movie, contentDescription = null, tint = Teal)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${project.plan.scenes.size} صحنه", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${project.settings.aspect.label} • ${project.settings.resolution.label} • ${project.settings.style.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!state.exporting) {
                    Button(onClick = vm::export) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ساخت MP4")
                    }
                }
            }
            if (state.exporting) {
                Spacer(Modifier.height(12.dp))
                val progress = state.exportProgress
                LinearProgressIndicator(
                    progress = { progress?.fraction ?: 0f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${progress?.stage ?: "در حال آماده‌سازی"} ${progress?.detail?.takeIf { it.isNotBlank() } ?: ""}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("%${((progress?.fraction ?: 0f) * 100).toInt().fa()}", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = vm::cancelExport) { Text("لغو ساخت") }
            }
        }
    }

    if (state.lastExport != null) {
        val info = state.lastExport
        SectionHeader("آخرین خروجی")
        InfoBanner(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = "فایل ساخته شد: ${info.path.substringAfterLast('/')} • ${formatFileSize(info.sizeBytes)} • " +
                (if (info.hasAudio) "با صدا" else "بدون صدا") +
                if (info.note.isNotBlank()) "\n${info.note}" else "",
            tone = if (info.note.isBlank()) BannerTone.SUCCESS else BannerTone.WARN,
        )
        Spacer(Modifier.height(6.dp))
        ExoVideoPlayer(
            uri = Uri.parse(info.uri),
            modifier = Modifier.padding(horizontal = 16.dp),
            aspectRatio = project.settings.aspect.width.toFloat() / project.settings.aspect.height.toFloat(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = {
                runCatching {
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(info.uri))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            },
                            "اشتراک ویدیو",
                        )
                    )
                }
            }) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("اشتراک")
            }
            OutlinedButton(onClick = onOpenAssets) {
                Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("همهٔ ویدیوها")
            }
        }
    }

    SectionHeader("تاریخچهٔ خروجی", "${state.renders.size} فایل")
    if (state.renders.isEmpty()) {
        Text(
            "هنوز ویدیویی ساخته نشده است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
    state.renders.forEach { render ->
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Movie, contentDescription = null, tint = Teal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            render.path.substringAfterLast('/'),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${formatDurationMs(render.durationMs)} • ${formatFileSize(render.sizeBytes)} • ${render.aspect}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { playingUri = if (playingUri == render.uri) null else render.uri }) {
                        Text(if (playingUri == render.uri) "بستن" else "پخش")
                    }
                    IconButton(onClick = { vm.deleteRender(render.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                    }
                }
                if (playingUri == render.uri) {
                    Spacer(Modifier.height(6.dp))
                    ExoVideoPlayer(uri = Uri.parse(render.uri), autoPlay = true)
                }
                if (render.note.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(render.note, style = MaterialTheme.typography.labelSmall, color = Amber)
                }
            }
        }
    }
}

@Composable
private fun SelectChip(title: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Teal.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ToggleLine(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
