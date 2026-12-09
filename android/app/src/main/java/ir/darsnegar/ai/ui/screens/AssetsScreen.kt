package ir.darsnegar.ai.ui.screens

import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Teal
import ir.darsnegar.ai.core.fa
import ir.darsnegar.ai.core.formatDurationMs
import ir.darsnegar.ai.core.formatFileSize
import ir.darsnegar.ai.data.local.DocumentEntity
import ir.darsnegar.ai.data.model.RenderInfo
import ir.darsnegar.ai.ui.components.ElevatedCardContainer
import ir.darsnegar.ai.ui.components.EmptyState
import ir.darsnegar.ai.ui.components.ExoVideoPlayer
import ir.darsnegar.ai.ui.components.InfoBanner
import ir.darsnegar.ai.ui.components.Pill
import ir.darsnegar.ai.ui.components.ScreenHeader
import ir.darsnegar.ai.ui.components.SectionHeader
import ir.darsnegar.ai.ui.components.BannerTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun AssetsScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val renders by container.renders.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val documents by container.documents.documents.collectAsStateWithLifecycle(initialValue = emptyList())
    var playingId by remember { mutableStateOf<String?>(null) }
    var importMessage by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val displayName = queryName(context, uri) ?: "سند-${System.currentTimeMillis()}"
                    val dir = File(context.filesDir, "documents").apply { mkdirs() }
                    val target = File(dir, "${UUID.randomUUID()}-${displayName.takeLast(40)}")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("خواندن فایل ممکن نشد.")
                    val pages = if (displayName.endsWith(".pdf", true)) {
                        runCatching {
                            ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                PdfRenderer(pfd).use { it.pageCount }
                            }
                        }.getOrDefault(0)
                    } else 0
                    container.documents.save(
                        DocumentEntity(
                            id = UUID.randomUUID().toString(),
                            displayName = displayName,
                            localPath = target.absolutePath,
                            pageCount = pages,
                            importedAt = System.currentTimeMillis(),
                            note = if (pages == 0) "برای این نوع فایل تعداد صفحه قابل شمارش نبود." else "",
                        )
                    )
                    displayName
                }
            }
            importMessage = result.fold(
                { "سند «$it» به کتابخانه اضافه شد." },
                { it.message ?: "ورود سند ناموفق بود." },
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
    ) {
        ScreenHeader(
            title = "دارایی‌های من",
            subtitle = "ویدیوهای ساخته‌شده و اسناد واردشده",
            onBack = onBack,
        )

        SectionHeader("ویدیوهای رندرشده", "${renders.size.fa()} فایل MP4")
        if (renders.isEmpty()) {
            EmptyState(
                title = "هنوز ویدیویی ساخته نشده",
                body = "از تب خروجی هر پروژه، ویدیوی MP4 را روی دستگاه بسازید.",
                icon = Icons.Filled.Movie,
            )
        }
        renders.forEach { render ->
            RenderCard(
                render = render,
                playing = playingId == render.id,
                onPlay = { playingId = if (playingId == render.id) null else render.id },
                onShare = {
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(render.uri))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                },
                                "اشتراک ویدیو",
                            )
                        )
                    }
                },
                onDelete = { scope.launch { container.renders.delete(render.id) } },
            )
        }

        SectionHeader("اسناد و PDF", "ورود متن برای استفاده در پروژه‌های آینده")
        InfoBanner(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            text = "فایل‌های PDF و متن به حافظهٔ برنامه کپی می‌شوند و تعداد صفحهٔ PDF واقعاً با PdfRenderer اندروید شمرده می‌شود. " +
                "تشخیص متن (OCR) داخل برنامه انجام نمی‌شود؛ بنابراین متن سند به‌طور خودکار در سناریو قرار نمی‌گیرد.",
            tone = BannerTone.INFO,
        )
        Button(
            onClick = { picker.launch(arrayOf("application/pdf", "text/plain", "image/*")) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("افزودن سند از حافظه")
        }
        importMessage?.let {
            InfoBanner(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), text = it, tone = BannerTone.SUCCESS)
        }

        documents.forEach { doc ->
            DocumentCard(doc = doc, onDelete = { scope.launch { container.documents.delete(doc.id) } })
        }

        SectionHeader("قاب‌های نمونهٔ پروژه", "منبع: دو ویدیوی نمونهٔ آموزشی • طراح: خانم رواجی اصل")
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f).height(110.dp).clip(RoundedCornerShape(14.dp))) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(ir.darsnegar.ai.R.drawable.sample_math_example),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(modifier = Modifier.weight(1f).height(110.dp).clip(RoundedCornerShape(14.dp))) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(ir.darsnegar.ai.R.drawable.sample_eye),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun RenderCard(
    render: RenderInfo,
    playing: Boolean,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Teal.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Movie, contentDescription = null, tint = Teal, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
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
                if (render.hasAudio) Pill("با صدا", color = Teal, filled = true) else Pill("بدون صدا", color = Amber, filled = true)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onPlay) { Text(if (playing) "بستن پخش" else "پخش") }
                OutlinedButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("اشتراک")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.outline)
                }
            }
            if (playing) {
                Spacer(Modifier.height(8.dp))
                ExoVideoPlayer(
                    uri = Uri.parse(render.uri),
                    autoPlay = true,
                    aspectRatio = if (render.aspect.contains("عمودی")) 9f / 16f else 16f / 9f,
                )
            }
            if (render.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(render.note, style = MaterialTheme.typography.labelSmall, color = Amber)
            }
        }
    }
}

@Composable
private fun DocumentCard(doc: DocumentEntity, onDelete: () -> Unit) {
    ElevatedCardContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Amber.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = Amber, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(doc.displayName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (doc.pageCount > 0) "${doc.pageCount.fa()} صفحه • ${formatFileSize(File(doc.localPath).length())}"
                    else formatFileSize(File(doc.localPath).length()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (doc.note.isNotBlank()) {
                    Text(doc.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun queryName(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
    }
}.getOrNull()
