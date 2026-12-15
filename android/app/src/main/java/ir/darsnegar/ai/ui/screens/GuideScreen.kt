package ir.darsnegar.ai.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.Scene
import ir.darsnegar.ai.data.model.VisualKind
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.ScreenHeader
import ir.darsnegar.ai.ui.components.SectionHeader
import ir.darsnegar.ai.ui.components.StoryboardPlayer

@Composable
fun GuideScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 30.dp),
    ) {
        ScreenHeader(title = "راهنمای کاربر", subtitle = "تمام بخش‌های اپ به زبان ساده", onBack = onBack)

        SectionHeader("۱. خانه", "خلاصهٔ فعالیت‌ها و شروع سریع")
        SectionCard(
            icon = Icons.Filled.AutoAwesome,
            tint = Teal,
            title = "خانه",
            text = "در این صفحه خلاصهٔ پروژه‌های اخیر، شمارهٔ آمار و دکمهٔ شروع سریع نمایش داده می‌شود. نمونه‌های الهام‌بخش هم همراه است.",
            imageRes = ir.darsnegar.ai.R.drawable.sample_eye,
        )

        SectionHeader("۲. کتابخانهٔ درس‌ها", "انتخاب کتاب و درس")
        SectionCard(
            icon = Icons.AutoMirrored.Filled.LibraryBooks,
            tint = Teal,
            title = "کتابخانه",
            text = "با کلیک روی هر کتاب و فصل، وارد جزئیات درس می‌شوید: هدف‌ها، مفاهیم، اشتباهات رایج، مثال‌ها و سؤال‌های ارزشیابی. از همین‌جا «ساخت ویدیو» را شروع می‌کنید.",
            imageRes = ir.darsnegar.ai.R.drawable.sample_math_ratio,
        )

        SectionHeader("۳. ساخت ویدیو", "چهار مرحلهٔ گام‌به‌گام")
        SectionCard(
            icon = Icons.Filled.Create,
            tint = Teal,
            title = "ساخت",
            text = "مرحله‌ها: انتخاب کتاب → انتخاب درس → انتخاب متن و سبک → انتخاب صدا و تنظیم خروجی. سپس سناریو ساخته و در ویراستار ویرایش می‌شود.",
            imageRes = null,
        )

        SectionHeader("۴. استودیوی صدا", "صدای دستگاه، ضبط و کیفیت")
        SectionCard(
            icon = Icons.Filled.Podcasts,
            tint = Teal,
            title = "صدا",
            text = "با موتور فارسی دستگاه صحبت کنید، با ضبط نمونهٔ خودتان کیفیت را بسنجید و پروفایل بسازید. کاتالوگ ۲۰ گویندهٔ محصول تا زمانی که سرویس ابری وصل نشود غیرفعال نگه داشته می‌شود.",
            imageRes = null,
        )

        SectionHeader("۵. ویراستار و رندر", "سناریو، پیش‌نمایش، تلفظ، ارزشیابی")
        SectionCard(
            icon = Icons.Filled.Movie,
            tint = Teal,
            title = "ویراستار",
            text = "در این بخش سناریو را ویرایش می‌کنید (متن، مدت، نمودار)، پیش‌نمایش را با دکمهٔ پخش ببینید، تلفظ را اصلاح کنید و ارزشیابی تولید کنید.",
            imageRes = null,
        )

        SectionHeader("۶. خروجی", "ساخت MP4 روی دستگاه")
        SectionCard(
            icon = Icons.Filled.Info,
            tint = Teal,
            title = "خروجی",
            text = "دکمهٔ ساخت MP4، رشتهٔ رندر، ترکیب صدا و زیرنویس را روی همین گوشی انجام می‌دهد و فایل در گالری ذخیره می‌شود.",
            imageRes = null,
        )

        Spacer(Modifier.height(8.dp))

        SectionHeader("تماشای ساختارمند راهنما", "پیش‌نمایش خودکار بخش‌های اپ")
        GuideVideo()

        Spacer(Modifier.height(12.dp))
        Text(
            "این راهنما به زبان ساده و بخش‌بندی‌شده برای معلمان توضیح می‌دهد که هر بخش اپ را چه زمانی و چه کاری انجام دهیم. محتوای اینترنتی از اپ خاموش است؛ پیش‌نمایش دیداری همین‌گونه از موتور رندر اپ است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    text: String,
    imageRes: Int?,
) {
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (imageRes != null) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Image(
                    painter = painterResource(imageRes),
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@Composable
private fun GuideVideo() {
    val scenes = remember {
        listOf(
            Scene(
                id = "g1", title = "خانه", narration = "به درس‌نگار خوش آمد! این صفحه خلاصهٔ فعالیت‌های توست.", bullets = listOf("داشبورد", "آمار", "نمونه‌ها"), visual = VisualKind.TITLE, durationSec = 6f,
            ),
            Scene(
                id = "g2", title = "کتاب‌ها", narration = "در کتابخانه با کلیک روی کتاب و فصل وارد جزئیات درس می‌شوید.", bullets = listOf("کتاب", "درس"), visual = VisualKind.CONCEPT, durationSec = 7f,
            ),
            Scene(
                id = "g3", title = "ساخت", narration = "مراحل ساخت: کتاب، درس، متن و سبک، صدا و خروجی.", bullets = listOf("کتاب", "درس", "سبک"), visual = VisualKind.STEPS, durationSec = 8f,
            ),
            Scene(
                id = "g4", title = "صدا", narration = "صداهای دستگاه و ضبط نمونه و کیفیت.", bullets = listOf("صدا"), visual = VisualKind.VOCAB, durationSec = 7f,
            ),
            Scene(
                id = "g5", title = "رندر", narration = "ویراستار سناریو، پیش‌نمایش، تلفظ و ارزشیابی.", bullets = listOf("سناریو", "پیش‌نمایش"), visual = VisualKind.STEPS, durationSec = 8f,
            ),
            Scene(
                id = "g6", title = "خروجی", narration = "ساخت ویدیو MP4 روی دستگاه و ذخیره در گالری.", bullets = listOf("MP4"), visual = VisualKind.SUMMARY, durationSec = 6f,
            ),
        )
    }
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            "پیش‌نمایش خودکار بخش‌های اپ (همان موتور رندر اپ)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        StoryboardPlayer(
            scenes = scenes,
            style = AnimationStyle.FLAT,
            aspect = AspectRatio.LANDSCAPE,
            title = "راهنمای درس‌نگار",
            playing = true,
            startScene = 0,
            captions = true,
        )
    }
}
