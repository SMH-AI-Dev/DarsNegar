package ir.darsnegar.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.core.fa
import ir.darsnegar.ai.core.formatDurationMs
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.ui.VoiceStudioViewModel
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.InfoBanner
import ir.darsnegar.ai.ui.components.Pill
import ir.darsnegar.ai.ui.components.ScreenHeader
import ir.darsnegar.ai.ui.components.SectionHeader
import ir.darsnegar.ai.ui.components.BannerTone
import ir.darsnegar.ai.voice.toReport

@Composable
fun VoiceStudioScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val vm: VoiceStudioViewModel = viewModel(factory = VoiceStudioViewModel.factory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.startRecording(context)
        else vm.stopRecording()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
    ) {
        ScreenHeader(
            title = "استودیوی صدا",
            subtitle = "صداهای واقعی دستگاه، ضبط نمونه و کاتالوگ گویندگان",
            onBack = onBack,
        )

        // ------------------------------ TTS status ------------------------------
        SectionHeader("موتور گفتار دستگاه")
        when {
            state.loading -> LoadingRow("در حال بررسی موتور گفتار…")
            state.persianAvailable -> InfoBanner(
                modifier = Modifier.padding(horizontal = 16.dp),
                text = "صدای فارسی روی این دستگاه فعال است و ${state.systemVoices.size.fa()} گزینهٔ صدای قابل استفاده پیدا شد. " +
                    "این صداها همان چیزی هستند که در ساخت ویدیو واقعاً پخش و ضبط می‌شوند.",
                tone = BannerTone.SUCCESS,
            )
            else -> InfoBanner(
                modifier = Modifier.padding(horizontal = 16.dp),
                text = "موتور گفتار فارسی دستگاه در دسترس نیست. برای ساخت ویدیوی گفتاری، از تنظیمات اندروید یک موتور TTS فارسی نصب و فعال کنید. " +
                    "تا آن زمان خروجی فقط زیرنویس و موسیقی خواهد داشت.",
                tone = BannerTone.WARN,
            )
        }

        // ------------------------------ Preview ------------------------------
        SectionHeader("شنیدن نمونه")
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(
                    value = state.previewText,
                    onValueChange = vm::setPreviewText,
                    label = { Text("متن نمونه") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = vm::speakPreview, enabled = state.persianAvailable && !state.speaking) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("پخش با صدای انتخاب‌شده")
                    }
                    OutlinedButton(onClick = vm::stopSpeaking) { Text("توقف") }
                }
            }
        }

        state.systemVoices.forEach { voice ->
            VoiceCard(voice = voice, selected = state.selectedVoiceId == voice.id, onClick = { vm.selectVoice(voice.id) })
        }

        // ------------------------------ Recording ------------------------------
        SectionHeader("ضبط نمونهٔ صدای معلم", "برای تحلیل کیفیت و آرشیو پروفایل")
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!state.recording && state.recordedMetrics == null) {
                    Text(
                        "یک متن ۱۰ تا ۱۵ ثانیه‌ای را با صدای طبیعی بخوانید. محیط ساکت بهترین نتیجه را می‌دهد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (state.recording) {
                    Text(
                        "${state.recordSeconds / 60}:${(state.recordSeconds % 60).toString().padStart(2, '0')}".let { it },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Teal,
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.recordLevel },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
                        color = if (state.recordLevel > 0.95f) Amber else Teal,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (state.recordLevel > 0.95f) "صدا اشباع شده؛ کمی دورتر صحبت کنید." else "سطح صدا",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.recordLevel > 0.95f) Amber else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = vm::stopRecording) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("پایان ضبط")
                    }
                } else {
                    val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    Button(
                        onClick = {
                            if (state.recordedMetrics != null) {
                                vm.startRecording(context)
                            } else if (hasPermission) {
                                vm.startRecording(context)
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.recordedMetrics != null) "ضبط دوباره" else "شروع ضبط نمونه")
                    }
                }

                state.recordedMetrics?.let { metrics ->
                    Spacer(Modifier.height(14.dp))
                    val report = metrics.toReport()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Metric("مدت", formatDurationMs(metrics.durationMs))
                        Metric("امتیاز", "${report.score.fa()} از ۱۰۰")
                        Metric("اوج صدا", "${(metrics.peak * 100).toInt().fa()}%")
                    }
                    Spacer(Modifier.height(8.dp))
                    InfoBanner(
                        text = report.notes.joinToString("\n"),
                        tone = if (report.score >= 70) BannerTone.SUCCESS else BannerTone.WARN,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.profileName,
                        onValueChange = vm::setProfileName,
                        label = { Text("نام پروفایل صدا") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("زن", "مرد", "نامشخص").forEach { gender ->
                            ChoiceChip(gender, state.profileGender == gender) { vm.setGender(gender) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("معلم مهربان", "گوینده شفاف", "قصه‌گو", "گوینده علمی")) { style ->
                            ChoiceChip(style, state.profileStyle == style) { vm.setStyle(style) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = state.consent, onCheckedChange = vm::setConsent)
                        Text(
                            "صاحب این صدا با ذخیرهٔ نمونه و استفادهٔ آموزشی آن موافق است.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Button(onClick = vm::saveProfile, modifier = Modifier.fillMaxWidth()) {
                        Text("ثبت پروفایل نمونه")
                    }
                }
            }
        }

        SectionHeader("پروفایل‌های ذخیره‌شده", "${state.profiles.size.fa()} پروفایل")
        if (state.profiles.isEmpty()) {
            Text(
                "هنوز پروفایلی ثبت نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        state.profiles.forEach { profile ->
            ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)) {
              Column {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Teal.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = Teal, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${profile.gender} • ${profile.style} • ${formatDurationMs(profile.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "کیفیت: ${profile.quality.score.fa()} از ۱۰۰ • ${profile.quality.notes.firstOrNull() ?: ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { vm.deleteProfile(profile.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف پروفایل", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                    }
                }
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    androidx.compose.material3.TextButton(onClick = { vm.previewProfile(profile.id) }) {
                        Text("▶ پیش‌نمایش با این صدا")
                    }
                    androidx.compose.material3.TextButton(
                        onClick = { vm.useAsDefaultVoice(ir.darsnegar.ai.domain.TeacherVoices.voiceId(profile.id)) },
                    ) {
                        Text("صدای پیش‌فرض ساخت ویدیو")
                    }
                }
              }
            }
        }

        // ------------------------------ Target catalogue ------------------------------
        SectionHeader(
            "کاتالوگ ۲۰ گویندهٔ محصول",
            "این فهرست هدف محصول است؛ بدون اتصال سرویس ابری قابل استفاده نیست",
        )
        InfoBanner(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            text = "نام‌ها و مشخصات این کاتالوگ، طرح محصول برای گویندگان آینده است. هیچ‌کدام از این صداها در برنامهٔ فعلی پخش نمی‌شوند و " +
                "برچسب «غیرفعال» دارند تا با صداهای واقعی دستگاه اشتباه نشوند.",
            tone = BannerTone.WARN,
        )
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ir.darsnegar.ai.domain.VoiceCatalog.catalogue) { voice ->
                Column(
                    modifier = Modifier
                        .width(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(voice.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(voice.style, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Text(voice.gender.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(voice.provider, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, maxLines = 1)
                    Text(voice.model, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Pill("غیرفعال", color = Amber, filled = true)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        InfoBanner(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = "پروفایل صدای معلم از نمونهٔ ضبط‌شده ساخته می‌شود: زیروبمی و سرعت گفتار نمونه تحلیل و همان تنظیمات روی گفتار فارسی دستگاه اعمال می‌شود، " +
                "پس در ساخت ویدیو می‌توانید «صدای معلم: …» را انتخاب کنید. این تطبیق لحن است و کلون کامل صدا نیست؛ کلون واقعی نیازمند سرویس ابری است که در این نسخه موجود نیست. " +
                "برای اصلاح تلفظ یک جمله، در ویرایشگر (زبانهٔ تلفظ) همان جمله را با صدای خودتان ضبط کنید تا ضبط شما جایگزین گفتار آن صحنه شود.",
            tone = BannerTone.INFO,
        )
    }
}

@Composable
private fun LoadingRow(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun VoiceCard(voice: VoiceInfo, selected: Boolean, onClick: () -> Unit) {
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp), onClick = onClick) {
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
                    voice.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (voice.id.startsWith("profile:")) {
                    Spacer(Modifier.height(4.dp))
                    Pill("صدای معلم — قابل انتخاب در ساخت ویدیو", color = Teal)
                }
            }
            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Teal, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Teal.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Teal)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
