package ir.darsnegar.ai.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.ui.EditorUiState
import ir.darsnegar.ai.ui.EditorViewModel
import ir.darsnegar.ai.ui.components.ExoVideoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun VideoPreviewDialog(uri: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black), contentAlignment = Alignment.Center) {
            ExoVideoPlayer(uri = Uri.parse(uri), modifier = Modifier.fillMaxWidth(), autoPlay = true)
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                Icon(Icons.Default.Close, contentDescription = "بستن", tint = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}

@Composable
fun SimpleExportTab(state: EditorUiState, vm: EditorViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf(false) }
    val render = state.lastExport
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { target ->
        val source = render?.uri
        if (target != null && source != null) scope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(source))!!.use { input ->
                        context.contentResolver.openOutputStream(target)!!.use { output -> input.copyTo(output) }
                    }
                }.isSuccess
            }
            Toast.makeText(context, if (success) "ویدیو ذخیره شد" else "ذخیره ویدیو انجام نشد", Toast.LENGTH_LONG).show()
        }
    }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ساخت ویدیو", style = MaterialTheme.typography.titleLarge)
        Text("مدت ویدیو از صدای نریشن تعیین می‌شود و حرکت‌ها خودکار هماهنگ می‌شوند.")
        if (state.exporting) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedButton(onClick = vm::cancelExport) { Text("لغو ساخت") }
        } else {
            Button(onClick = vm::export, modifier = Modifier.fillMaxWidth()) { Text("ساخت ویدیو") }
        }
        if (render != null && !state.exporting) {
            OutlinedButton(onClick = { preview = render.uri }, modifier = Modifier.fillMaxWidth()) { Text("پیش‌نمایش") }
            OutlinedButton(onClick = { save.launch("DarsNegar.mp4") }, modifier = Modifier.fillMaxWidth()) { Text("ذخیره روی دستگاه") }
            OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) { Text("ساخت مجدد با حرکت دیگر") }
        }
    }
    preview?.let { VideoPreviewDialog(it) { preview = null } }
    if (picking) MotionPicker(onDismiss = { picking = false }, onChoose = { id ->
        picking = false
        vm.updateSettings(motionId = id)
        vm.export()
    })
}

@Composable
fun UserVideoGallery(container: AppContainer) {
    val renders by container.renders.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var preview by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ویدیوهای من", modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
        if (renders.isEmpty()) {
            Text("ویدیوهایی که می‌سازید اینجا نمایش داده می‌شوند.", modifier = Modifier.padding(horizontal = 20.dp))
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                renders.forEachIndexed { index, render ->
                    val context = LocalContext.current
                    val thumbnail by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, render.uri) {
                        value = withContext(Dispatchers.IO) {
                            val retriever = android.media.MediaMetadataRetriever()
                            try {
                                retriever.setDataSource(context, Uri.parse(render.uri))
                                retriever.getFrameAtTime(0)?.asImageBitmap()
                            } catch (_: Exception) { null } finally { runCatching { retriever.release() } }
                        }
                    }
                    Card(Modifier.width(190.dp).clickable { preview = render.uri }, shape = RoundedCornerShape(16.dp)) {
                        Box(Modifier.fillMaxWidth().height(106.dp).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                            val frame = thumbnail
                            if (frame != null) Image(frame, contentDescription = "پیش‌نمایش ویدیو", modifier = Modifier.fillMaxSize())
                            else Icon(Icons.Default.Movie, contentDescription = null)
                        }
                        Text("ویدیو ${index + 1}", Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
    preview?.let { VideoPreviewDialog(it) { preview = null } }
}
