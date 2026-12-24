package ir.darsnegar.ai.ui.screens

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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.core.ThemeMode
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.ExportSettings
import ir.darsnegar.ai.data.model.Resolution
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.ui.MainViewModel
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.InfoBanner
import ir.darsnegar.ai.ui.components.Pill
import ir.darsnegar.ai.ui.components.ScreenHeader
import ir.darsnegar.ai.ui.components.SectionHeader
import ir.darsnegar.ai.ui.components.BannerTone
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    container: AppContainer,
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val profile by mainViewModel.profile.collectAsStateWithLifecycle()
    val theme by mainViewModel.themeMode.collectAsStateWithLifecycle()
    val defaults by container.settings.defaultSettings.collectAsStateWithLifecycle(initialValue = ExportSettings())

    var name by rememberSaveable { mutableStateOf(profile.name) }
    var school by rememberSaveable { mutableStateOf(profile.school) }
    var grade by rememberSaveable { mutableStateOf(profile.grade.toString()) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(profile.name, profile.school, profile.grade) {
        if (profile.onboardingDone) {
            if (name.isBlank()) name = profile.name
            if (school.isBlank()) school = profile.school
            if (grade.isBlank()) grade = profile.grade.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 30.dp),
    ) {
        ScreenHeader(title = "تنظیمات", subtitle = "پروفایل معلم، ظاهر و پیش‌فرض‌های خروجی", onBack = onBack)

        SectionHeader("پروفایل معلم")
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام معلم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = school,
                    onValueChange = { school = it },
                    label = { Text("مدرسه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = { Text("پایهٔ تحصیلی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val parsed = grade.filter { it.isDigit() }.toIntOrNull() ?: 5
                        mainViewModel.updateProfile(name, school, parsed, profile.gender)
                        message = "پروفایل به‌روزرسانی شد."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("ذخیرهٔ پروفایل") }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = { mainViewModel.logout() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("خروج از حساب و تغییر کاربر", color = Amber) }
            }
        }

        SectionHeader("ظاهر برنامه")
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeChip("سیستم", Icons.Filled.SettingsBrightness, theme == ThemeMode.SYSTEM, Modifier.weight(1f)) {
                mainViewModel.setTheme(ThemeMode.SYSTEM)
            }
            ThemeChip("روشن", Icons.Filled.LightMode, theme == ThemeMode.LIGHT, Modifier.weight(1f)) {
                mainViewModel.setTheme(ThemeMode.LIGHT)
            }
            ThemeChip("تیره", Icons.Filled.DarkMode, theme == ThemeMode.DARK, Modifier.weight(1f)) {
                mainViewModel.setTheme(ThemeMode.DARK)
            }
        }

        SectionHeader("پیش‌فرض‌های ویدیو", "در ساخت پروژهٔ بعدی استفاده می‌شود")
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AspectRatio.entries.forEach { ratio ->
                SettingChip(ratio.label, defaults.aspect == ratio, Modifier.weight(1f)) {
                    scope.launch { container.settings.saveDefaultSettings(defaults.copy(aspect = ratio)) }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Resolution.entries.forEach { res ->
                SettingChip(res.label, defaults.resolution == res, Modifier.weight(1f)) {
                    scope.launch { container.settings.saveDefaultSettings(defaults.copy(resolution = res)) }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        ToggleLine("زیرنویس پیش‌فرض", defaults.captions) { checked ->
            scope.launch { container.settings.saveDefaultSettings(defaults.copy(captions = checked)) }
        }
        ToggleLine("موسیقی پیش‌فرض", defaults.music) { checked ->
            scope.launch { container.settings.saveDefaultSettings(defaults.copy(music = checked)) }
        }

        SectionHeader("سبک پیش‌فرض")
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(AnimationStyle.entries.size) { index ->
                val style = AnimationStyle.entries[index]
                val selected = defaults.style == style
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Teal.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .clickable { scope.launch { container.settings.saveDefaultSettings(defaults.copy(style = style)) } }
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

        SectionHeader("وضعیت سرویس‌ها", "شفافیت دربارهٔ آنچه در این نسخه فعال است")
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                StatusRow("موتور آموزشی محلی", "فعال روی دستگاه", true)
                StatusRow("ضبط و تحلیل نمونهٔ صدا", "فعال روی دستگاه", true)
                StatusRow("ساخت MP4 با H.264/AAC", "فعال روی دستگاه", true)
                StatusRow("موتور گفتار دستگاه (فارسی)", "وابسته به نصب موتور فارسی", true)
                StatusRow("کاتالوگ ۲۰ گویندهٔ ابری", "غیرفعال؛ نیازمند سرویس", false)
                StatusRow("شبیه‌سازی صدای معلم", "غیرفعال؛ نیازمند موتور سازگار", false)
                StatusRow("تحلیل ابری متن با LLM", "غیرفعال؛ نیازمند کلید/سرویس", false)
                StatusRow("پنل مدیر و بک‌اند", "خارج از دامنهٔ این نسخه", false)
            }
        }

        SectionHeader("قالب‌های نمونهٔ LLM", "پیش‌نویس متنی سبک کم حجم برای تحلیل و ساخت محتوا روی دستگاه")
        ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                container.llmPrompts.prompts().forEach { prompt ->
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(
                            prompt.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            prompt.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "قالب خروجی: ${prompt.outputFormat}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        SectionHeader("درباره و محدودیت‌ها")
        InfoBanner(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = "درس‌نگار نسخهٔ ۱.۰.۰ (آفلاین)\n" +
                "• کتابخانه و درس‌های همراه برنامه نمونهٔ آموزشی‌اند و متن رسمی کتاب درسی نیستند (verified=false).\n" +
                "• محتوای الهام‌بخش از دو ویدیوی نمونهٔ پروژه با طراحی خانم رواجی اصل گرفته شده است.\n" +
                "• صداهای کاتالوگ محصول تا اتصال سرویس ابری قابل پخش نیستند؛ فقط صداهای واقعی دستگاه پخش می‌شوند.\n" +
                "• ضبط نمونه برای پروفایل و تحلیل کیفیت است، نه شبیه‌سازی گفتار.\n" +
                "• همهٔ پردازش‌های متن، رندر، صدا و ذخیره‌سازی روی همین دستگاه انجام می‌شود.",
            tone = BannerTone.INFO,
        )

        Spacer(Modifier.height(14.dp))
        TextButton(
            onClick = {
                scope.launch {
                    container.settings.resetOnboarding()
                    message = "صفحهٔ خوش‌آمدگویی دوباره فعال شد."
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("نمایش دوبارهٔ صفحهٔ شروع", color = Amber) }

        message?.let {
            InfoBanner(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), text = it, tone = BannerTone.SUCCESS)
        }

        Text(
            "درس‌نگار • ساخته‌شده با Jetpack Compose",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        )
    }
}

@Composable
private fun ThemeChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Teal.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun SettingChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Teal.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun ToggleLine(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun StatusRow(title: String, value: String, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(50))
                .background(if (active) Teal else Amber)
        )
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.onSurfaceVariant else Amber,
            maxLines = 1,
            textAlign = TextAlign.End,
        )
    }
}
