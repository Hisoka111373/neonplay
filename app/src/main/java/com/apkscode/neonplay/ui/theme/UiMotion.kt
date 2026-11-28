package com.apkscode.neonplay.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith

enum class UiAnimation { NONE, FADE, SLIDE, ZOOM, GLITCH }

fun <S> AnimatedContentTransitionScope<S>.screenContentTransform(
    animation: UiAnimation,
    forward: Boolean,
    durationMs: Int,
): ContentTransform {
    val duration = durationMs.coerceIn(80, 250)
    if (animation == UiAnimation.NONE) {
        return fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))
    }
    val enter = when (animation) {
        UiAnimation.NONE -> fadeIn(animationSpec = tween(0))
        UiAnimation.FADE -> fadeIn(animationSpec = tween(duration))
        UiAnimation.SLIDE -> fadeIn(animationSpec = tween(duration / 2)) + slideIntoContainer(
            towards = if (forward) {
                AnimatedContentTransitionScope.SlideDirection.Start
            } else {
                AnimatedContentTransitionScope.SlideDirection.End
            },
            animationSpec = tween(duration, easing = FastOutSlowInEasing),
        )
        UiAnimation.ZOOM -> fadeIn(animationSpec = tween(duration / 2)) + scaleIn(
            initialScale = 0.9f,
            animationSpec = tween(duration, easing = FastOutSlowInEasing),
        )
        UiAnimation.GLITCH -> fadeIn(animationSpec = glitchFadeIn(duration)) + scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(duration / 2),
        )
    }
    val exit = when (animation) {
        UiAnimation.NONE -> fadeOut(animationSpec = tween(0))
        UiAnimation.FADE -> fadeOut(animationSpec = tween(duration))
        UiAnimation.SLIDE -> fadeOut(animationSpec = tween(duration / 2)) + slideOutOfContainer(
            towards = if (forward) {
                AnimatedContentTransitionScope.SlideDirection.End
            } else {
                AnimatedContentTransitionScope.SlideDirection.Start
            },
            animationSpec = tween(duration, easing = FastOutSlowInEasing),
        )
        UiAnimation.ZOOM -> fadeOut(animationSpec = tween(duration / 2)) + scaleOut(
            targetScale = 1.08f,
            animationSpec = tween(duration, easing = FastOutSlowInEasing),
        )
        UiAnimation.GLITCH -> fadeOut(animationSpec = glitchFadeOut(duration)) + scaleOut(
            targetScale = 1.04f,
            animationSpec = tween(duration / 2),
        )
    }
    return enter togetherWith exit
}

private fun glitchFadeIn(duration: Int) = keyframes<Float> {
    durationMillis = duration
    0f at 0
    0.7f at (duration * 0.16f).toInt()
    0.25f at (duration * 0.36f).toInt()
    0.85f at (duration * 0.58f).toInt()
    1f at duration
}

private fun glitchFadeOut(duration: Int) = keyframes<Float> {
    durationMillis = duration
    1f at 0
    0.4f at (duration * 0.22f).toInt()
    0.8f at (duration * 0.45f).toInt()
    0.2f at (duration * 0.7f).toInt()
    0f at duration
}
