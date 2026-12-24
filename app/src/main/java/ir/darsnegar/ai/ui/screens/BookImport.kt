package ir.darsnegar.ai.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.darsnegar.ai.AppContainer
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun displayName(context: Context, uri: Uri): String = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }
}.getOrNull()?.removeSuffix(".pdf")?.removeSuffix(".PDF") ?: ""

@Composable
fun ImportBookButton(container: AppContainer, grade: Int) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { selected ->
        if (selected != null) {
            uri = selected
            title = displayName(context, selected)
            message = null
        }
    }
    Button(onClick = { open = true }, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
        Text("افزودن کتاب PDF به پایه $grade")
    }
    if (open) AlertDialog(
        onDismissRequest = { if (!busy) { open = false; message = null } },
        title = { Text("وارد کردن کتاب پایه $grade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("فایل PDF کتاب را از دستگاه انتخاب کنید. نسخه اصلی و متن صفحه‌ها در دستگاه ذخیره می‌شوند.")
                TextButton(onClick = { picker.launch(arrayOf("application/pdf")) }, enabled = !busy) {
                    Text(if (uri == null) "انتخاب PDF" else "تغییر فایل")
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("نام کتاب") }, enabled = !busy)
                message?.let { Text(it) }
                if (busy) CircularProgressIndicator()
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && uri != null && title.isNotBlank(), onClick = {
                val selected = uri ?: return@TextButton
                busy = true
                scope.launch {
                    val result = container.catalog.importBook(selected, grade, title)
                    busy = false
                    result.onSuccess {
                        open = false
                        uri = null
                        title = ""
                        message = null
                    }.onFailure { message = it.message ?: "وارد کردن کتاب انجام نشد." }
                }
            }) { Text("ذخیره کتاب") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = { open = false }) { Text("بستن") } },
    )
}

@Composable
fun OriginalBookDialog(file: File, onClose: () -> Unit) {
    var page by remember(file) { mutableIntStateOf(0) }
    var count by remember(file) { mutableIntStateOf(0) }
    var bitmap by remember(file) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(file) { mutableStateOf(false) }
    LaunchedEffect(file, page) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val total = renderer.pageCount
                        val image = renderer.openPage(page).use { p ->
                            val width = 1200
                            val height = (width.toFloat() * p.height / p.width).toInt().coerceIn(1, 4096)
                            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                                it.eraseColor(AndroidColor.WHITE)
                                p.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                        }
                        total to image
                    }
                }
            }
        }
        result.onSuccess { (total, image) -> count = total; bitmap = image; failed = false }
            .onFailure { failed = true }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onClose) { Text("بستن") }
                    Text("صفحه ${page + 1} از $count", modifier = Modifier.padding(12.dp))
                }
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    if (failed) Text("نمایش صفحه انجام نشد.")
                    else bitmap?.let {
                        Image(it.asImageBitmap(), contentDescription = "صفحه کتاب", modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                    } ?: CircularProgressIndicator()
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(enabled = page > 0, onClick = { page-- }) { Text("صفحه قبل") }
                    TextButton(enabled = page + 1 < count, onClick = { page++ }) { Text("صفحه بعد") }
                }
            }
        }
    }
}
