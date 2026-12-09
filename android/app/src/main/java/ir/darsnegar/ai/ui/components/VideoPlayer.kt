package ir.darsnegar.ai.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

@Composable
fun ExoVideoPlayer(
    uri: Uri,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 16f / 9f,
    autoPlay: Boolean = false,
    fullscreen: Boolean = false,
) {
    val context = LocalContext.current
    var zoom by remember(uri) { mutableFloatStateOf(1f) }
    var userWantsFullscreen by remember(uri) { mutableStateOf(false) }
    val fullscreenState = fullscreen || userWantsFullscreen
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = autoPlay
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (fullscreenState) Modifier.fillMaxSize() else Modifier.aspectRatio(aspectRatio),
            )
            .background(Color.Black)
            .then(if (fullscreenState) Modifier else Modifier.clip(RoundedCornerShape(18.dp)))
            .graphicsLayer { scaleX = zoom; scaleY = zoom },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (!fullscreenState) {
            // Zoom + fullscreen controls overlay the produced video surface.
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 10.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = { zoom = (zoom * 1.25f).coerceIn(1f, 3f) }) {
                    Icon(Icons.Filled.ZoomIn, contentDescription = "بزرگنمایی", tint = Color.White)
                }
                IconButton(onClick = { zoom = (zoom / 1.25f).coerceAtLeast(1f) }) {
                    Icon(Icons.Filled.ZoomOut, contentDescription = "کوچک‌نمایی", tint = Color.White)
                }
                IconButton(onClick = { userWantsFullscreen = true }) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = "تمام صفحه", tint = Color.White)
                }
            }
        } else {
            IconButton(
                onClick = { userWantsFullscreen = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 12.dp, top = 12.dp),
            ) {
                Icon(Icons.Filled.FullscreenExit, contentDescription = "بستن تمام صفحه", tint = Color.White)
            }
        }
    }
}
