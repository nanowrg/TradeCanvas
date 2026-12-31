package com.example.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Lightweight, non-blocking startup intro overlay.
 *
 * Plays the optimized animated WebP brushstroke candle (`res/drawable/splash_intro.webp`)
 * once on cold launch over pure `#000000` while the main chart initializes underneath.
 * On API 24–27 (before ImageDecoder), falls back to a quick animated render of the static icon.
 * Tapping anywhere skips immediately.
 */
@Composable
fun StartupIntroOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Decode off the main thread so the first Compose frame renders immediately with zero jank.
    val animatedDrawable by produceState<Drawable?>(initialValue = null, visible) {
        if (!visible || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val source = ImageDecoder.createSource(context.resources, R.drawable.splash_intro)
                ImageDecoder.decodeDrawable(source).also { drawable ->
                    if (drawable is AnimatedImageDrawable) {
                        drawable.repeatCount = 0
                    }
                }
            }.getOrNull()
        }
    }

    DisposableEffect(animatedDrawable) {
        val anim = animatedDrawable as? AnimatedImageDrawable
        anim?.start()
        onDispose {
            anim?.stop()
        }
    }

    // Total playback is ~1.80s (30 frames @ 16.67fps); hold briefly then fade cleanly into the chart.
    // On API < 28, play a snappier 900ms scale/fade intro with the static icon.
    LaunchedEffect(visible, animatedDrawable) {
        if (!visible) return@LaunchedEffect
        val totalMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (animatedDrawable != null) 1_900L else 450L
        } else {
            950L
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && animatedDrawable == null) {
            // Wait briefly for IO decode to finish before timing out
            delay(totalMs)
            if (animatedDrawable == null) onFinished()
        } else {
            delay(totalMs)
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        val fallbackScale = remember { Animatable(0.88f) }
        val fallbackAlpha = remember { Animatable(0f) }

        LaunchedEffect(visible, animatedDrawable) {
            if (visible && Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                fallbackAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
                fallbackScale.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onFinished
                )
                .testTag("startup_intro_overlay"),
            contentAlignment = Alignment.Center
        ) {
            val drawable = animatedDrawable
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && drawable != null) {
                AndroidView(
                    factory = { ctx ->
                        ImageView(ctx).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            adjustViewBounds = true
                            contentDescription = ctx.getString(R.string.app_name)
                        }
                    },
                    update = { view ->
                        if (view.drawable !== drawable) {
                            view.setImageDrawable(drawable)
                            (drawable as? AnimatedImageDrawable)?.let { anim ->
                                if (!anim.isRunning) anim.start()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 24.dp)
                )
            } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                Image(
                    painter = painterResource(id = R.drawable.tradecanvas_icon_fg),
                    contentDescription = stringResource(id = R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(196.dp)
                        .graphicsLayer {
                            scaleX = fallbackScale.value
                            scaleY = fallbackScale.value
                            alpha = fallbackAlpha.value
                        }
                )
            }
        }
    }
}
