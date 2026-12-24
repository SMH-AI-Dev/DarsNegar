package ir.darsnegar.ai.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Cloud
import ir.darsnegar.ai.core.Navy
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.ScreenHeader
import ir.darsnegar.ai.ui.components.SectionHeader

private data class SpecEntry(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val detail: String,
    val accent: Color,
    val titleStyle: TextStyle,
    val titleColor: Color,
    val detailStyle: TextStyle,
    val detailColor: Color,
    val englishTitle: String = "",
    val englishDetail: String = "",
)

@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    // Motion graphics: gentle pulse + glow for the hero emblem.
    val pulseAnim = remember { Animatable(0.96f) }
    val glowAnim = remember { Animatable(0.05f) }
    val animScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        while (true) {
            pulseAnim.animateTo(targetValue = 1.05f, animationSpec = tween(750))
            pulseAnim.animateTo(targetValue = 0.96f, animationSpec = tween(750))
            glowAnim.animateTo(targetValue = 0.18f, animationSpec = tween(1400))
            glowAnim.animateTo(targetValue = 0.05f, animationSpec = tween(1400))
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Navy, Color(0xFF13233F), Color(0xFF0C1530)),
                )
            ),
    ) {
        // Soft drifting glow blobs behind the content (motion graphic background).
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 26.dp, end = 22.dp)
                .size(190.dp)
                .clip(RoundedCornerShape(50))
                .background(Teal.copy(alpha = glowAnim.value))
                .graphicsLayer { alpha = glowAnim.value },
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 40.dp, start = 20.dp)
                .size(170.dp)
                .clip(RoundedCornerShape(50))
                .background(Amber.copy(alpha = glowAnim.value))
                .graphicsLayer { alpha = glowAnim.value },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 46.dp),
        ) {
            ScreenHeader(
                title = "دربارهٔ درس‌نگار",
                subtitle = "نسخهٔ ۱.۲.۰ • ساخته‌شده با Jetpack Compose",
                onBack = onBack,
            )
            BalshiCredits()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(10.dp))
                // Animated motion-graphic emblem.
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .clip(RoundedCornerShape(44.dp))
                        .background(Teal.copy(alpha = 0.16f))
                        .graphicsLayer { scaleX = pulseAnim.value; scaleY = pulseAnim.value },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = Teal,
                        modifier = Modifier.size(76.dp).graphicsLayer { scaleX = pulseAnim.value; scaleY = pulseAnim.value },
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "درس‌نگار",
                    style = MaterialTheme.typography.displaySmall,
                    color = Cloud,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "استودیوی هوشمند ویدیوی آموزشی برای معلم‌ها",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Teal,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    "سلام! این برنامه برای معلمانی خلاق ساخته شده است؛ " +
                        "هر درس می‌تواند به یک داستان دیداری و زیبا تبدیل شود. درس‌نگار همین داستان را با موشن‌گرافی، گفتار و صدا برای کلاس شما می‌سازد. " +
                        "لطفاً محتوا را با دقت و صداقت در کلاس به کار ببرید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cloud.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(30.dp))
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader(title = "سازندگان و مشخصات", subtitle = "تیم ساختن درس‌نگار")

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                specs().forEach { spec ->
                    SpecCard(spec = spec)
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "درس‌نگار • ساخته‌شده با Jetpack Compose و موتور رندر مدرن داخلی",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun specs(): List<SpecEntry> = listOf(
    SpecEntry(
        icon = Icons.Filled.Person,
        title = "سید مهدی حسینی",
        detail = "مهندس نرم‌افزار کامپیوتر و متخصص هوش مصنوعی",
        accent = Teal,
        titleStyle = MaterialTheme.typography.titleMedium,
        titleColor = Cloud,
        detailStyle = MaterialTheme.typography.bodySmall,
        detailColor = Cloud.copy(alpha = 0.8f),
    ),
    SpecEntry(
        icon = Icons.Filled.Code,
        title = "Seyed Mehdi Hosseini",
        detail = "Computer Software Engineer and AI specialist",
        accent = Color(0xFF9C8CFF),
        titleStyle = MaterialTheme.typography.titleLarge,
        titleColor = Color(0xFFB39DDB),
        detailStyle = MaterialTheme.typography.bodyMedium,
        detailColor = Cloud.copy(alpha = 0.85f),
    ),
    SpecEntry(
        icon = Icons.Filled.Email,
        title = "dev.smh.ai@gmail.com",
        detail = "راه ارتباط تیم توسعه",
        accent = Amber,
        titleStyle = MaterialTheme.typography.titleSmall,
        titleColor = Amber,
        detailStyle = MaterialTheme.typography.bodySmall,
        detailColor = Cloud.copy(alpha = 0.8f),
    ),
    SpecEntry(
        icon = Icons.Filled.Code,
        title = "https://github.com/SMH-AI-Dev/DarsNegar.git",
        detail = "پایگاه کد منبع پروژه",
        accent = Color(0xFF4FC3F7),
        titleStyle = MaterialTheme.typography.bodyMedium,
        titleColor = Color(0xFFAFDBF5),
        detailStyle = MaterialTheme.typography.labelMedium,
        detailColor = Cloud.copy(alpha = 0.75f),
    ),
    SpecEntry(
        icon = Icons.Filled.School,
        title = "سرکار خانم مهندس بالشی",
        detail = "طراح و ایده‌پرداز و محقق درس‌نگار",
        accent = Amber,
        titleStyle = MaterialTheme.typography.titleLarge,
        titleColor = Amber,
        detailStyle = MaterialTheme.typography.bodyMedium,
        detailColor = Cloud.copy(alpha = 0.85f),
        englishTitle = "Engineer Behlushi",
        englishDetail = "Designer and Idea Developer and Researcher of DarsNegar",
    ),
)

@Composable
private fun SpecCard(spec: SpecEntry) {
    ElevatedCardContainer(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(spec.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = spec.accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.title,
                    style = spec.titleStyle,
                    color = spec.titleColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = spec.detail,
                    style = spec.detailStyle,
                    color = spec.detailColor,
                )
                if (spec.englishTitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = spec.englishTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.accent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = spec.englishDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = spec.detailColor,
                    )
                }
            }
        }
    }
}
