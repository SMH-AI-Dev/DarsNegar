package ir.darsnegar.ai.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.darsnegar.ai.motion.MotionItem
import ir.darsnegar.ai.motion.MotionLibrary
import ir.darsnegar.ai.render.MotionPainter

@Composable
private fun MotionTile(item: MotionItem, phase: State<Float>, selected: Boolean, onClick: () -> Unit) {
    Column(Modifier.padding(4.dp).background(if (selected) Color(0xff176c71) else Color(0xff172638), RoundedCornerShape(12.dp))
        .clickable(onClick = onClick).padding(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(76.dp)) {
            drawIntoCanvas { MotionPainter.draw(it.nativeCanvas, size.width, size.height, item.id, phase.value, true) }
        }
        Text(item.name, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 2)
    }
}

@Composable
private fun motionPhase(): State<Float> {
    val transition = rememberInfiniteTransition(label = "motion")
    return transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "phase")
}

@Composable
fun MotionPicker(onDismiss: () -> Unit, onChoose: ((String) -> Unit)? = null) {
    val context = LocalContext.current
    val all = remember { MotionLibrary.all(context) }
    var group by remember { mutableStateOf(MotionLibrary.groups.first()) }
    var selected by remember { mutableStateOf<MotionItem?>(null) }
    val phase = motionPhase()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(.94f).fillMaxHeight(.88f), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        selected?.let {
                            MotionLibrary.add(context, it.id)
                            if (onChoose != null) { onChoose(it.id); onDismiss() }
                        }
                    }, enabled = selected != null) { Text("اضافه و ذخیره") }
                    if (onChoose != null) OutlinedButton(onClick = { onChoose(all.random().id); onDismiss() }) { Text("انتخاب راندوم") }
                    TextButton(onClick = onDismiss) { Text("بستن") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MotionLibrary.groups.forEach { g ->
                        FilterChip(selected = group == g, onClick = { group = g }, label = { Text(MotionLibrary.groupName(g)) })
                    }
                }
                LazyVerticalGrid(columns = GridCells.Adaptive(105.dp), modifier = Modifier.fillMaxSize()) {
                    items(all.filter { it.group == group }, key = { it.id }) { item ->
                        MotionTile(item, phase, selected?.id == item.id) { selected = item }
                    }
                }
            }
        }
    }
}

@Composable
fun MotionLibraryScreen() {
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    val saved = remember(revision, picking) { MotionLibrary.saved(context) }
    val phase = motionPhase()
    var selected by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("انیمیشن‌ها و موشن‌گرافیک‌ها", style = MaterialTheme.typography.headlineSmall)
        Button(onClick = { picking = true }) { Text("انتخاب از مجموعه‌ها") }
        LazyVerticalGrid(columns = GridCells.Adaptive(110.dp)) {
            MotionLibrary.groups.forEach { group ->
                item(span = { GridItemSpan(maxLineSpan) }) { Text(MotionLibrary.groupName(group), Modifier.padding(8.dp)) }
                items(saved.filter { it.group == group }, key = { it.id }) { item ->
                    MotionTile(item, phase, selected == item.id) { selected = item.id }
                }
            }
        }
    }
    if (picking) MotionPicker(onDismiss = { picking = false; revision++ })
}
