package ir.darsnegar.ai.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Cloud
import ir.darsnegar.ai.core.Navy
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.core.fa
import ir.darsnegar.ai.core.todayJalaliLabel
import ir.darsnegar.ai.core.formatDuration
import ir.darsnegar.ai.data.model.Project
import ir.darsnegar.ai.data.model.RenderInfo
import ir.darsnegar.ai.ui.MainViewModel
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.ExoVideoPlayer
import ir.darsnegar.ai.ui.components.InfoBanner
import ir.darsnegar.ai.ui.components.Pill
import ir.darsnegar.ai.ui.components.SectionHeader
import ir.darsnegar.ai.ui.components.StatCard
import ir.darsnegar.ai.ui.components.BannerTone

@Composable
fun DashboardScreen(
    container: AppContainer,
    mainViewModel: MainViewModel,
    onOpenProjects: () -> Unit,
    onCreate: () -> Unit,
    onCreateFromText: () -> Unit = onCreate,
    onOpenLibrary: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenAssets: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onOpenProject: (String) -> Unit,
) {
    val profile by mainViewModel.profile.collectAsStateWithLifecycle()
    val projects by container.projects.observeRecent(4)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val voiceCount by mainViewModel.voiceCount.collectAsStateWithLifecycle()
    val renderCount by mainViewModel.renderCount.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        // ------------------------------ Hero ------------------------------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Navy, Color(0xFF163955), MaterialTheme.colorScheme.background)),
                )
                .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "سلام ${
                                when (profile.gender) {
                                    "خانم" -> "خانم ${profile.name.trim()}".trim()
                                    "آقا" -> "آقا ${profile.name.trim()}".trim()
                                    else -> profile.name.ifBlank { "معلم عزیز" }
                                }
                            }",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Cloud,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            todayJalaliLabel(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Teal,
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "تنظیمات", tint = Cloud)
                    }
                }
                Spacer(Modifier.height(16.dp))
                ElevatedCardContainer {
                    Box(modifier = Modifier.background(Brush.linearGradient(listOf(Teal.copy(alpha = 0.20f), Amber.copy(alpha = 0.10f))))) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Amber)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "از متن کتاب تا ویدیوی کلاس",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "درس را انتخاب کن، سناریو بساز، صدا را انتخاب یا ضبط کن و ویدیوی MP4 را روی همین گوشی رندر کن.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("ساخت ویدیو از کتاب درسی", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(8.dp))
                            androidx.compose.material3.OutlinedButton(
                                onClick = onCreateFromText,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("✍️ ساخت ویدیو از متن من", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // ------------------------------ Stats ------------------------------
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard(
                value = projects.size.fa(),
                label = "پروژهٔ اخیر",
                icon = Icons.Filled.Movie,
                accent = Teal,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = renderCount.fa(),
                label = "ویدیوی رندرشده",
                icon = Icons.Filled.AutoAwesome,
                accent = Amber,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                value = voiceCount.fa(),
                label = "پروفایل صدا",
                icon = Icons.Filled.Mic,
                accent = Color(0xFF9C8CFF),
                modifier = Modifier.weight(1f),
            )
        }

        // ------------------------------ Quick actions ------------------------------
        SectionHeader("دسترسی سریع")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickAction("کتابخانهٔ درس‌ها", Icons.AutoMirrored.Filled.MenuBook, Teal, onOpenLibrary)
            QuickAction("استودیوی صدا", Icons.Filled.Mic, Amber, onOpenVoice)
            QuickAction("ویدیوهای من", Icons.Filled.Movie, Color(0xFF9C8CFF), onOpenAssets)
            QuickAction("راهنما", Icons.Filled.Info, Color(0xFF4FC3F7), onOpenGuide)
            QuickAction("درباره", Icons.Filled.AutoAwesome, Color(0xFFFFB07A), onOpenAbout)
            QuickAction("تنظیمات", Icons.Filled.Settings, Color(0xFF90A4AE), onOpenSettings)
        }

        // ------------------------------ Recent projects ------------------------------
        SectionHeader(
            title = "پروژه‌های من",
            subtitle = "آخرین ویدیوهایی که ساخته‌اید",
            trailing = {
                androidx.compose.material3.TextButton(onClick = onOpenProjects) {
                    Text("همه")
                }
            },
        )
        if (projects.isEmpty()) {
            ElevatedCardContainer(modifier = Modifier.padding(horizontal = 20.dp)) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "هنوز پروژه‌ای نساخته‌اید",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "از یک درس نمونه شروع کنید؛ همهٔ مراحل روی دستگاه انجام می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onCreate) { Text("شروع اولین پروژه") }
                }
            }
        } else {
            projects.forEach { project ->
                ProjectRow(project = project, onClick = { onOpenProject(project.id) })
            }
        }

        // ------------------------------ Reference samples ------------------------------
        SectionHeader(
            title = "نمونه‌های الهام‌بخش",
            subtitle = "قاب‌هایی از دو ویدیوی نمونهٔ پروژه • طراح: خانم رواجی اصل",
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SampleFrame(
                imageRes = ir.darsnegar.ai.R.drawable.sample_math_ratio,
                fallbackAsset = "samples/math_ratio_title.jpg",
                title = "ریاضی: نسبت و کسر",
                badge = "افقی ۱۶:۹",
            )
            SampleFrame(
                imageRes = ir.darsnegar.ai.R.drawable.sample_eye,
                fallbackAsset = "samples/science_eye.jpg",
                title = "علوم: چشم و دیدن",
                badge = "عمودی ۹:۱۶",
            )
        }

        Spacer(Modifier.height(18.dp))
        InfoBanner(
            modifier = Modifier.padding(horizontal = 20.dp),
            text = "نکتهٔ صداقت: کتابخانه و درس‌های همراه برنامه نمونهٔ آموزشی‌اند و ادعای متن رسمی کتاب درسی را ندارند. " +
                "فقط صداهای فارسی واقعاً نصب‌شده روی دستگاه قابل پخش‌اند؛ صداهای ابری ۱۰ زنانه و ۱۰ مردانه تا زمان اتصال سرویس، غیرفعال نمایش داده می‌شوند. " +
                "پروفایل صدای معلم با ضبط نمونه ساخته می‌شود و خوانش گفتار دستگاه با زیروبمی و سرعت نمونهٔ شما تنظیم می‌شود — این تطبیق لحن است، نه کلون کامل صدا. " +
                "در اصلاح تلفظ می‌توانید جملهٔ درست را با صدای خودتان ضبط کنید تا همان ضبط در ویدیو جایگزین شود.",
            tone = BannerTone.WARN,
            onClick = onOpenGuide,
        )
    }
}

@Composable
private fun QuickAction(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, onClick: () -> Unit) {
    ElevatedCardContainer(modifier = Modifier.width(150.dp), onClick = onClick) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 2)
        }
    }
}

@Composable
private fun ProjectRow(project: Project, onClick: () -> Unit) {
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp), onClick = onClick) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Teal.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Movie, contentDescription = null, tint = Teal)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    project.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${project.lessonTitle} • ${project.settings.aspect.label} • ${formatDuration(project.plan.scenes.sumOf { it.durationSec.toDouble() }.toFloat())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (project.approved) Pill("تأییدشده", color = Teal, filled = true)
            else Pill("پیش‌نویس", color = Amber, filled = true)
        }
    }
}

@Composable
private fun SampleFrame(
    imageRes: Int,
    fallbackAsset: String,
    title: String,
    badge: String,
) {
    Column(modifier = Modifier.width(220.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Image(
                painter = painterResource(imageRes),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Navy.copy(alpha = 0.65f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(badge, style = MaterialTheme.typography.labelSmall, color = Cloud)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}
