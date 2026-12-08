package com.example.engine3d

import android.opengl.GLSurfaceView
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun BattleGlViewport(
    renderer: BattleGlRenderer,
    modifier: Modifier = Modifier,
    enableShowcaseOrbit: Boolean = false,
) {
    val context = LocalContext.current
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(glView) {
        glView.onResume()
        onDispose {
            glView.onPause()
        }
    }

    val finalModifier = if (enableShowcaseOrbit) {
        modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                renderer.showcaseYawDeg = (renderer.showcaseYawDeg + dragAmount.x * 0.55f) % 360f
            }
        }
    } else {
        modifier
    }

    AndroidView(
        factory = { glView },
        modifier = finalModifier,
    )
}
