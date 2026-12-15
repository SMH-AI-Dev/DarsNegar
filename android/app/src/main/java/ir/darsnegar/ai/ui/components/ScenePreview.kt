package ir.darsnegar.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.Scene
import ir.darsnegar.ai.render.SceneRenderer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.ceil

/**
 * Live Canvas preview of a scene. Draws through the exact same SceneRenderer
 * that the MP4 exporter uses, so what the teacher previews is what is encoded.
 */
@Composable
fun SceneCanvas(
    scene: Scene,
    style: AnimationStyle,
    aspect: AspectRatio,
    progress: Float,
    captions: Boolean = true,
    watermark: Boolean = true,
    contextTitle: String = "",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderer = remember { SceneRenderer(context) }
    var sizePx by remember { mutableStateOf(0 to 0) }
    val density = LocalDensity.current

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect.width.toFloat() / aspect.height.toFloat())
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black)
            .onSizeChanged { sizePx = it.width to it.height }
    ) {
        val (w, h) = sizePx
        if (w <= 0 || h <= 0) return@Canvas
        with(density) {
            drawIntoCanvas { canvas ->
                renderer.draw(
                    canvas = canvas.nativeCanvas,
                    width = w.toFloat(),
                    height = h.toFloat(),
                    scene = scene,
                    style = style,
                    progress = progress,
                    aspect = aspect,
                    captions = captions,
                    watermark = watermark,
                    contextTitle = contextTitle,
                )
            }
        }
    }
}

/**
 * Plays the whole storyboard in sequence: each scene animates for its own
 * duration, then the next scene starts. Honest preview of the timeline.
 */
@Composable
fun StoryboardPlayer(
    scenes: List<Scene>,
    style: AnimationStyle,
    aspect: AspectRatio,
    title: String,
    playing: Boolean,
    startScene: Int = 0,
    captions: Boolean = true,
    onSceneChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (scenes.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(aspect.width.toFloat() / aspect.height.toFloat())
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        return
    }
    var index by remember(scenes, startScene) { mutableIntStateOf(startScene.coerceIn(0, scenes.lastIndex)) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(scenes, playing, startScene) {
        if (scenes.isEmpty()) return@LaunchedEffect
        index = startScene.coerceIn(0, scenes.lastIndex)
        if (!playing) return@LaunchedEffect
        while (isActive) {
            val scene = scenes.getOrNull(index) ?: break
            val durationMs = (scene.durationSec.coerceAtLeast(2f) * 1000f).toLong()
            var elapsed = 0L
            var last = 0L
            while (elapsed < durationMs && isActive) {
                withFrameNanos { now ->
                    if (last != 0L) elapsed += (now - last) / 1_000_000L
                    last = now
                    progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                }
            }
            if (!isActive) break
            index = (index + 1) % scenes.size
            onSceneChanged(index)
            progress = 0f
            delay(80)
        }
    }

    val current = scenes[index.coerceIn(0, scenes.lastIndex)]
    SceneCanvas(
        scene = current,
        style = current.sceneStyle ?: style,
        aspect = aspect,
        progress = if (playing) progress else 0.72f,
        captions = captions,
        contextTitle = title,
        modifier = modifier,
    )
}
