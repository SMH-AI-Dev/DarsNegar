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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.core.estimateNarrationSeconds
import ir.darsnegar.ai.core.fa
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.Book
import ir.darsnegar.ai.data.model.Resolution
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.ui.CreateViewModel
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.InfoBanner
import ir.darsnegar.ai.ui.components.Pill
import ir.darsnegar.ai.ui.components.ScreenHeader
import ir.darsnegar.ai.ui.components.SectionHeader
import ir.darsnegar.ai.ui.components.bookIcon
import ir.darsnegar.ai.ui.components.BannerTone

private val stepTitles = listOf("انتخاب کتاب", "انتخاب درس", "محتوا و سبک", "صدا و خروجی")

@Composable
fun CreateWizardScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    initialBookId: String = "",
    initialLessonId: String = "",
    initialMode: String = "",
) {
    val vm: CreateViewModel = viewModel(
        factory = CreateViewModel.factory(container, initialBookId, initialLessonId, initialMode),
    )
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.createdId) {
        state.createdId?.let {
            vm.consumeCreated()
            onCreated(it)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "ساخت ویدیوی آموزشی",
                subtitle = "مرحلهٔ ${state.step + 1} از ۴ • ${stepTitles[state.step]}",
                onBack = onBack,
                actions = {
                    TextButton(onClick = onBack) { Text("انصراف") }
                },
            )
            StepIndicator(state.step)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
            ) {
                when (state.step) {
                    0 -> StepBook(state, vm)
                    1 -> StepLesson(state, vm)
                    2 -> StepContent(state, vm)
                    else -> StepExport(state, vm)
                }
                state.error?.let {
                    InfoBanner(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        text = it,
                        tone = BannerTone.WARN,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.98f))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.step > 0) {
                    TextButton(onClick = vm::back, enabled = !state.generating) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("مرحلهٔ قبل")
                    }
                }
                Spacer(Modifier.weight(1f))
                if (state.step < 3) {
                    Button(onClick = vm::next, enabled = !state.generating) {
                        Text("ادامه")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(onClick = vm::generate, enabled = !state.generating) {
                        Text("ساخت پروژه و سناریو")
                    }
                }
            }
        }

        if (state.generating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                ElevatedCardContainer(modifier = Modifier.padding(40.dp)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(14.dp))
                        Text("در حال تحلیل درس و ساخت سناریو…", fontWeight = FontWeight.Bold)
                        Text(
                            "موتور آموزشی محلی، هدف‌ها و مفهوم‌ها را به صحنه‌های قابل ویرایش تبدیل می‌کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIndicator(step: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (i in 0..3) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (i <= step) Teal else MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Composable
private fun StepCustomText(state: ir.darsnegar.ai.ui.CreateUiState, vm: CreateViewModel) {
    SectionHeader("عنوان ویدیو (اختیاری)")
    OutlinedTextField(
        value = state.customTitle,
        onValueChange = vm::setCustomTitle,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        singleLine = true,
        placeholder = { Text("مثلاً: درس کسرها — تمرین کلاسی") },
        shape = RoundedCornerShape(16.dp),
    )
    SectionHeader("متن درس را اینجا بنویسید یا جای‌گذاری کنید", "متن شما کلمه‌به‌کلمه در صحنه‌ها می‌ماند؛ پاراگراف‌های جدا، صحنه‌های جدا می‌شوند")
    OutlinedTextField(
        value = state.customText,
        onValueChange = vm::setCustomText,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        minLines = 8,
        maxLines = 14,
        placeholder = {
            Text(
                "متن کامل درس را بنویسید…\n\nهر پاراگراف یک صحنه می‌شود. " +
                    "بعد از ساخت، همهٔ صحنه‌ها در ویرایشگر قابل تغییرند."
            )
        },
        shape = RoundedCornerShape(16.dp),
    )
    Text(
        "${state.customText.trim().length} نویسه",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
    )
    SectionHeader("سبک انیمیشن")
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(AnimationStyle.entries) { style ->
            val selected = state.style == style
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) Teal.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .clickable { vm.setStyle(style) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    style.label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    InfoBanner(
        modifier = Modifier.padding(horizontal = 20.dp),
        text = "در هر بار ساخت، ترتیب ویدیو و موشن‌گرافی‌ها با یک ترکیب تازه ساخته می‌شود تا دو ویدیو از یک متن، شبیه هم نباشند.",
        tone = BannerTone.INFO,
    )
}

@Composable
private fun StepBook(state: ir.darsnegar.ai.ui.CreateUiState, vm: CreateViewModel) {
    SectionHeader("ویدیو را از کجا بسازیم؟", "متن خودتان یا کتاب درسی — هر کدام را خواستید انتخاب کنید")
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OptionChip(
            title = "📖 از کتاب درسی",
            selected = state.mode == "book",
            onClick = { vm.setMode("book") },
            modifier = Modifier.weight(1f),
        )
        OptionChip(
            title = "✍️ از متن من",
            selected = state.mode == "text",
            onClick = { vm.setMode("text") },
            modifier = Modifier.weight(1f),
        )
    }
    if (state.mode == "text") {
        StepCustomText(state, vm)
        return
    }
    InfoBanner(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        text = "کتاب‌های زیر نمونهٔ همراه برنامه هستند. برای هر کتاب چند درس نمونه با هدف، مفهوم و سؤال آماده شده است.",
        tone = BannerTone.INFO,
    )
    vm.books.forEach { book ->
        val selected = state.book?.id == book.id
        ElevatedCardContainer(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            onClick = { vm.selectBook(book) },
        ) {
            Row(
                modifier = Modifier
                    .background(if (selected) Teal.copy(alpha = 0.10f) else Color.Transparent)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(book.color.toInt()).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(bookIcon(book.icon), contentDescription = null, tint = Color(book.color.toInt()))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${book.chapters.size} فصل • ${book.chapters.sumOf { it.lessons.size }} درس نمونه",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Teal)
            }
        }
    }
}

@Composable
private fun StepLesson(state: ir.darsnegar.ai.ui.CreateUiState, vm: CreateViewModel) {
    val book = state.book ?: return
    book.chapters.forEach { chapter ->
        SectionHeader(chapter.title, book.title)
        chapter.lessons.forEach { lesson ->
            val selected = state.lesson?.id == lesson.id
            ElevatedCardContainer(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                onClick = { vm.selectLesson(lesson) },
            ) {
                Row(
                    modifier = Modifier
                        .background(if (selected) Teal.copy(alpha = 0.10f) else Color.Transparent)
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            lesson.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pill("${lesson.objectives.size} هدف", color = Teal)
                            Pill("${lesson.quiz.size} سؤال", color = Amber)
                        }
                    }
                    if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Teal)
                }
            }
        }
    }
}

@Composable
private fun StepContent(state: ir.darsnegar.ai.ui.CreateUiState, vm: CreateViewModel) {
    val lesson = state.lesson ?: return
    SectionHeader("متن‌های کتاب برای روایت", "هر بخش را می‌توانید وارد سناریو کنید یا حذف کنید")
    lesson.contentBlocks.forEach { block ->
        val checked = block.id in state.selectedBlockIds
        ElevatedCardContainer(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 3.dp),
            onClick = { vm.toggleBlock(block) },
        ) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Checkbox(checked = checked, onCheckedChange = { vm.toggleBlock(block) })
                Column(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pill(block.type, color = Teal, filled = true)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "صفحهٔ ${block.page}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(block.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    SectionHeader("سبک انیمیشن")
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(AnimationStyle.entries) { style ->
            val selected = state.style == style
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) Teal.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .clickable { vm.setStyle(style) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    style.label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    SectionHeader("یادداشت معلم (اختیاری)", "در جمع‌بندی سناریو استفاده می‌شود")
    OutlinedTextField(
        value = state.note,
        onValueChange = vm::setNote,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        minLines = 2,
        placeholder = { Text("مثلاً: به دانش‌آموزان یادآوری کن که نسبت واحد ندارد…") },
        shape = RoundedCornerShape(16.dp),
    )

    Spacer(Modifier.height(10.dp))
    InfoBanner(
        modifier = Modifier.padding(horizontal = 20.dp),
        text = "متن اصلی کتاب در صحنهٔ جداگانه با برچسب «متن کتاب» نمایش داده می‌شود تا با توضیح تولیدشدهٔ موتور آموزشی اشتباه نشود. " +
            "سناریو پس از ساخت، در ویرایشگر کاملاً قابل تغییر است.",
        tone = BannerTone.INFO,
    )
}

@Composable
private fun StepExport(state: ir.darsnegar.ai.ui.CreateUiState, vm: CreateViewModel) {
    SectionHeader("گوینده")
    if (state.voiceLoading) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
            Text("بررسی صداهای فارسی نصب‌شده روی دستگاه…", style = MaterialTheme.typography.bodySmall)
        }
    } else if (!state.persianAvailable) {
        InfoBanner(
            modifier = Modifier.padding(horizontal = 20.dp),
            text = "موتور گفتار فارسی روی این دستگاه در دسترس نیست. پروژه با زیرنویس ساخته می‌شود و می‌توانید بعداً از تنظیمات صدا نصب کنید.",
            tone = BannerTone.WARN,
        )
        Spacer(Modifier.height(8.dp))
    }
    state.voices.forEach { voice ->
        VoiceOption(voice = voice, selected = state.voiceId == voice.id, onClick = { vm.setVoice(voice.id) })
    }

    SectionHeader("صداهای هدف (غیرفعال)", "۲۰ گوینده در کاتالوگ محصول؛ تا اتصال سرویس ابری قابل استفاده نیستند")
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(ir.darsnegar.ai.domain.VoiceCatalog.catalogue) { voice ->
            LockedVoice(voice)
        }
    }

    SectionHeader("نسبت تصویر و کیفیت")
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AspectRatio.entries.forEach { ratio ->
            OptionChip(
                title = ratio.label,
                selected = state.aspect == ratio,
                onClick = { vm.setAspect(ratio) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Resolution.entries.forEach { res ->
            OptionChip(
                title = res.label,
                selected = state.resolution == res,
                onClick = { vm.setResolution(res) },
                modifier = Modifier.weight(1f),
            )
        }
    }

    SectionHeader("گزینه‌های خروجی")
    ToggleRow("زیرنویس روی ویدیو", state.captions, vm::setCaptions)
    ToggleRow("موسیقی پس‌زمینهٔ تولیدشده", state.music, vm::setMusic)
    ToggleRow("نشان درس‌نگار", state.watermark, vm::setWatermark)

    SectionHeader("پیش‌نمایش تنظیمات")
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 20.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (state.mode == "text") {
                SummaryRow("منبع", "متن واردشده توسط معلم")
                SummaryRow("عنوان", state.customTitle.ifBlank { "درس من" })
            } else {
                SummaryRow("کتاب", state.book?.title ?: "-")
                SummaryRow("درس", state.lesson?.title ?: "-")
            }
            SummaryRow("سبک", state.style.label)
            SummaryRow("خروجی", "${state.aspect.label} • ${state.resolution.label}")
            SummaryRow("گوینده", state.voices.firstOrNull { it.id == state.voiceId }?.name ?: "بدون گوینده (فقط زیرنویس)")
            val estimate = if (state.mode == "text") {
                estimateNarrationSeconds(state.customText) + 14f
            } else state.lesson?.let { lesson ->
                6.5f + lesson.contentBlocks.filter { it.id in state.selectedBlockIds }
                    .sumOf { estimateNarrationSeconds(it.text).toDouble() }.toFloat() +
                    lesson.concepts.size * 2.5f + 12f
            } ?: 0f
            SummaryRow("مدت تقریبی", "حدود ${estimate.toInt().fa()} ثانیه (بعد از ساخت دقیق می‌شود)")
        }
    }
}

@Composable
private fun VoiceOption(voice: VoiceInfo, selected: Boolean, onClick: () -> Unit) {
    ElevatedCardContainer(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 3.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .background(if (selected) Teal.copy(alpha = 0.10f) else Color.Transparent)
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Teal.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null, tint = Teal, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(voice.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (voice.id.startsWith("profile:")) "صدای معلم • تنظیم‌شده از نمونهٔ ضبط‌شده"
                    else "${voice.style} • ${voice.model}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Teal)
        }
    }
}

@Composable
private fun LockedVoice(voice: VoiceInfo) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(voice.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "${when (voice.gender) {
                ir.darsnegar.ai.data.model.VoiceGender.FEMALE -> "زنانه"
                ir.darsnegar.ai.data.model.VoiceGender.MALE -> "مردانه"
                else -> "نامشخص"
            }} • ${voice.style}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            voice.provider,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            maxLines = 1,
        )
    }
}

@Composable
private fun OptionChip(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Teal.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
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
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(90.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
    }
}
