package com.example.repairjournalcomponose.ui

import android.annotation.SuppressLint
import android.content.res.AssetManager
import android.graphics.Color as AndroidColor
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.example.repairjournalcomponose.data.BoopFaceConfig
import com.example.repairjournalcomponose.data.EyeStyle
import com.example.repairjournalcomponose.data.MascotAccessory
import com.example.repairjournalcomponose.data.MascotMood
import com.example.repairjournalcomponose.data.MascotRenderMode
import com.example.repairjournalcomponose.data.MascotShape
import com.example.repairjournalcomponose.data.MouthStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "BoopFace"

val BOOP_REACTIONS = listOf(
    "Буп! 😊",
    "Хи-хи, щекотно!",
    "Я всё вижу 👀",
    "Заряжен на ремонт!",
    "Тык принят ✨"
)

@Composable
fun BoopFaceMascot(
    modifier: Modifier = Modifier,
    config: BoopFaceConfig = BoopFaceConfig(),
    contextMood: MascotMood = MascotMood.HAPPY,
    sizeOverride: Dp? = null,
    darkTheme: Boolean = isSystemInDarkTheme(),
    onBoop: ((String) -> Unit)? = null
) {
    val finalSize = sizeOverride ?: config.sizeDp.dp
    val sizedModifier = modifier.size(finalSize)

    if (config.renderMode == MascotRenderMode.WEBVIEW) {
        val context = LocalContext.current
        val avatarAssetPath = remember(context) { findAvatarAssetPath(context.assets) }
        if (avatarAssetPath != null) {
            WebViewBoopFaceMascot(
                modifier = sizedModifier,
                config = config,
                avatarAssetPath = avatarAssetPath,
                darkTheme = darkTheme,
                onBoop = onBoop
            )
            return
        }
    }

    NativeBoopFaceMascot(
        modifier = sizedModifier,
        config = config,
        contextMood = contextMood,
        onBoop = onBoop
    )
}

@Composable
private fun NativeBoopFaceMascot(
    modifier: Modifier,
    config: BoopFaceConfig,
    contextMood: MascotMood,
    onBoop: ((String) -> Unit)?
) {
    val pointerController = LocalBoopFacePointer.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var mascotTopLeft by remember { mutableStateOf(Offset.Zero) }
    var mascotSizePx by remember { mutableStateOf(IntSize.Zero) }

    var isBooped by remember { mutableStateOf(false) }
    var boopCounter by remember { mutableLongStateOf(0L) }
    val boopBurst = remember { Animatable(0f) }
    val tapPulse = remember { Animatable(0f) }

    // Естественное моргание
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(config.blinkingEnabled) {
        if (!config.blinkingEnabled) {
            isBlinking = false
            return@LaunchedEffect
        }
        while (true) {
            delay(Random.nextLong(2200L, 4800L))
            isBlinking = true
            delay(130L)
            isBlinking = false
            if (Random.nextFloat() < 0.2f) {
                delay(160L)
                isBlinking = true
                delay(110L)
                isBlinking = false
            }
        }
    }

    // Лёгкое блуждание взгляда в покое
    var idleGazeX by remember { mutableFloatStateOf(0f) }
    var idleGazeY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(config.idleAnimationEnabled) {
        if (!config.idleAnimationEnabled) {
            idleGazeX = 0f
            idleGazeY = 0f
            return@LaunchedEffect
        }
        while (true) {
            delay(Random.nextLong(1900L, 3800L))
            idleGazeX = Random.nextFloat() * 0.5f - 0.25f
            idleGazeY = Random.nextFloat() * 0.35f - 0.175f
        }
    }

    // Таймаут возврата взгляда после отпускания пальца
    var trackingActive by remember { mutableStateOf(false) }
    val pointerPos = pointerController.pointerRootPosition
    val pointerPressed = pointerController.isPressed
    val lastInteraction = pointerController.lastInteractionMillis

    LaunchedEffect(pointerPos, pointerPressed, lastInteraction, config.fullScreenReaction) {
        if (!config.fullScreenReaction || pointerPos == null) {
            trackingActive = false
            return@LaunchedEffect
        }
        trackingActive = true
        if (!pointerPressed) {
            delay(1700L)
            trackingActive = false
        }
    }

    // Реакция на тапы в любом месте экрана
    val screenTapCounter = pointerController.tapPulseCounter
    LaunchedEffect(screenTapCounter) {
        if (screenTapCounter > 0L && config.fullScreenReaction && config.reactToScreenTaps) {
            tapPulse.snapTo(1f)
            tapPulse.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    // Расчёт целевого вектора взгляда относительно центра маскота на экране
    val mascotCenter = Offset(
        x = mascotTopLeft.x + mascotSizePx.width / 2f,
        y = mascotTopLeft.y + mascotSizePx.height / 2f
    )

    val rawTarget = if (config.fullScreenReaction && trackingActive && pointerPos != null) {
        val dx = pointerPos.x - mascotCenter.x
        val dy = pointerPos.y - mascotCenter.y
        val falloff = maxOf(mascotSizePx.width * 1.8f, 220f)
        val dist = hypot(dx, dy)
        if (dist < 1f) {
            Offset.Zero
        } else {
            val mag = (dist / (dist + falloff)) * config.trackingSensitivity
            val clampedMag = mag.coerceAtMost(1.35f)
            Offset(
                x = (dx / dist) * clampedMag,
                y = (dy / dist) * clampedMag
            )
        }
    } else if (config.idleAnimationEnabled) {
        Offset(idleGazeX, idleGazeY)
    } else {
        Offset.Zero
    }

    val damping = (0.85f - (config.bounciness - 0.3f) * 0.28f).coerceIn(0.35f, 0.9f)
    val stiffness = (220f + config.bounciness * 180f).coerceIn(180f, 520f)

    val gazeX by animateFloatAsState(
        targetValue = rawTarget.x,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "gazeX"
    )
    val gazeY by animateFloatAsState(
        targetValue = rawTarget.y,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "gazeY"
    )

    val blinkScale by animateFloatAsState(
        targetValue = if (isBlinking && !isBooped) 0.08f else 1f,
        animationSpec = tween(durationMillis = 75),
        label = "blink"
    )

    val boopScale by animateFloatAsState(
        targetValue = if (isBooped) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "boopScale"
    )

    // Дыхание в покое
    val infiniteTransition = rememberInfiniteTransition(label = "idle")
    val breathProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val breathScale = if (config.idleAnimationEnabled) 1f + breathProgress * 0.032f else 1f
    val breathBob = if (config.idleAnimationEnabled) (breathProgress - 0.5f) * 4f else 0f

    val effectiveMood = if (config.mood == MascotMood.AUTO) contextMood else config.mood
    val resolvedFeatureColor = if (config.useAutoFeatureColor) {
        if (config.faceColor.luminance() > 0.45f) Color(0xFF1A1D24) else Color.White
    } else {
        config.featureColor
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                mascotTopLeft = coords.positionInRoot()
                mascotSizePx = coords.size
            }
            .pointerInput(config.hapticOnBoop, onBoop) {
                detectTapGestures(
                    onTap = {
                        if (config.hapticOnBoop) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        boopCounter += 1L
                        val phrase = BOOP_REACTIONS[(boopCounter % BOOP_REACTIONS.size).toInt()]
                        onBoop?.invoke(phrase)
                        scope.launch {
                            isBooped = true
                            boopBurst.snapTo(0f)
                            boopBurst.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                            )
                            isBooped = false
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f + breathBob)
            val bodyRadius = minDim * 0.38f

            val tapBump = 1f + tapPulse.value * 0.06f * config.bounciness
            val totalScaleX = breathScale * boopScale * tapBump * (if (isBooped) 1.05f else 1f)
            val totalScaleY = breathScale * (if (isBooped) 0.92f else 1f) * tapBump
            val tiltDegrees = (gazeX * 7.5f * config.bounciness).coerceIn(-12f, 12f)

            // Мягкое свечение за головой
            if (config.glowEnabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            config.faceColor.copy(alpha = if (isBooped) 0.45f else 0.28f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = bodyRadius * 1.48f
                    ),
                    radius = bodyRadius * 1.48f,
                    center = center
                )
            }

            rotate(degrees = tiltDegrees, pivot = center) {
                scale(scaleX = totalScaleX, scaleY = totalScaleY, pivot = center) {
                    // 1. Задние аксессуары (антенна, наушники-дуга)
                    if (config.accessory == MascotAccessory.ANTENNA) {
                        drawAntenna(center, bodyRadius, gazeX, config.faceColor, resolvedFeatureColor)
                    }
                    if (config.accessory == MascotAccessory.HEADPHONES) {
                        drawHeadphonesBand(center, bodyRadius, resolvedFeatureColor)
                    }

                    // 2. Форма тела/головы
                    drawMascotBody(
                        shape = config.shape,
                        center = center,
                        radius = bodyRadius,
                        faceColor = config.faceColor,
                        blushColor = config.blushColor,
                        featureColor = resolvedFeatureColor
                    )

                    // 3. Смещение черт лица (параллакс к пальцу)
                    val maxFeatureShift = bodyRadius * 0.22f
                    val faceOffset = Offset(
                        x = (gazeX * maxFeatureShift).coerceIn(-maxFeatureShift, maxFeatureShift),
                        y = (gazeY * maxFeatureShift * 0.85f).coerceIn(-maxFeatureShift, maxFeatureShift)
                    )
                    val pupilShift = Offset(
                        x = (gazeX * bodyRadius * 0.085f).coerceIn(-bodyRadius * 0.1f, bodyRadius * 0.1f),
                        y = (gazeY * bodyRadius * 0.085f).coerceIn(-bodyRadius * 0.1f, bodyRadius * 0.1f)
                    )
                    val faceCenter = center + faceOffset

                    // 4. Румянец (щёчки)
                    if (config.blushEnabled) {
                        val blushAlpha = if (isBooped) 0.62f else if (pointerPressed && config.fullScreenReaction) 0.44f else 0.34f
                        val blushY = faceCenter.y + bodyRadius * 0.14f
                        val blushDx = bodyRadius * 0.44f
                        drawOval(
                            color = config.blushColor.copy(alpha = blushAlpha),
                            topLeft = Offset(faceCenter.x - blushDx - bodyRadius * 0.14f, blushY - bodyRadius * 0.07f),
                            size = Size(bodyRadius * 0.28f, bodyRadius * 0.14f)
                        )
                        drawOval(
                            color = config.blushColor.copy(alpha = blushAlpha),
                            topLeft = Offset(faceCenter.x + blushDx - bodyRadius * 0.14f, blushY - bodyRadius * 0.07f),
                            size = Size(bodyRadius * 0.28f, bodyRadius * 0.14f)
                        )
                    }

                    // 5. Глаза
                    val eyeSpacing = bodyRadius * 0.34f
                    val eyeY = faceCenter.y - bodyRadius * 0.08f
                    val leftEyeCenter = Offset(faceCenter.x - eyeSpacing, eyeY)
                    val rightEyeCenter = Offset(faceCenter.x + eyeSpacing, eyeY)

                    if (isBooped) {
                        drawBoopedEyes(leftEyeCenter, rightEyeCenter, bodyRadius, resolvedFeatureColor)
                    } else {
                        drawMascotEyes(
                            eyeStyle = config.eyeStyle,
                            mood = effectiveMood,
                            leftEye = leftEyeCenter,
                            rightEye = rightEyeCenter,
                            pupilShift = pupilShift,
                            blinkScale = blinkScale,
                            radius = bodyRadius,
                            featureColor = resolvedFeatureColor,
                            faceColor = config.faceColor
                        )
                    }

                    // 6. Рот
                    val mouthCenter = Offset(faceCenter.x, faceCenter.y + bodyRadius * 0.25f)
                    val activeMouth = if (isBooped) MouthStyle.OPEN else config.mouthStyle
                    drawMascotMouth(
                        mouthStyle = activeMouth,
                        mood = effectiveMood,
                        center = mouthCenter,
                        radius = bodyRadius,
                        featureColor = resolvedFeatureColor,
                        blushColor = config.blushColor
                    )

                    // 7. Передние аксессуары
                    drawForegroundAccessory(
                        accessory = config.accessory,
                        headCenter = center,
                        faceCenter = faceCenter,
                        leftEye = leftEyeCenter,
                        rightEye = rightEyeCenter,
                        radius = bodyRadius,
                        featureColor = resolvedFeatureColor,
                        breathProgress = breathProgress
                    )
                }
            }

            // 8. Частицы при "бупе" (звёздочки/искорки разлетаются вокруг)
            val burst = boopBurst.value
            if (burst > 0.01f && burst < 0.99f) {
                val alpha = (1f - burst).coerceIn(0f, 1f)
                val sparkCount = 6
                for (i in 0 until sparkCount) {
                    val angle = (i * (360f / sparkCount) + 25f) * (PI / 180.0)
                    val dist = bodyRadius * (0.95f + burst * 0.55f)
                    val px = center.x + (cos(angle) * dist).toFloat()
                    val py = center.y + (sin(angle) * dist).toFloat()
                    val sparkColor = if (i % 2 == 0) config.blushColor else Color(0xFFFFD54F)
                    drawSparkle(
                        center = Offset(px, py),
                        size = bodyRadius * 0.14f * (1f - burst * 0.4f),
                        color = sparkColor.copy(alpha = alpha)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMascotBody(
    shape: MascotShape,
    center: Offset,
    radius: Float,
    faceColor: Color,
    blushColor: Color,
    featureColor: Color
) {
    val highlightColor = Color.White.copy(alpha = 0.22f)
    val shadowColor = Color.Black.copy(alpha = 0.14f)
    val bodyBrush = Brush.linearGradient(
        colors = listOf(
            lerpColor(faceColor, Color.White, 0.14f),
            faceColor,
            lerpColor(faceColor, Color.Black, 0.12f)
        ),
        start = Offset(center.x - radius, center.y - radius),
        end = Offset(center.x + radius, center.y + radius)
    )

    when (shape) {
        MascotShape.CIRCLE -> {
            drawCircle(brush = bodyBrush, radius = radius, center = center)
            drawCircle(
                color = highlightColor,
                radius = radius,
                center = center,
                style = Stroke(width = radius * 0.05f)
            )
        }

        MascotShape.SQUIRCLE -> {
            val side = radius * 1.92f
            val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)
            val corner = CornerRadius(radius * 0.62f, radius * 0.62f)
            drawRoundRect(brush = bodyBrush, topLeft = topLeft, size = Size(side, side), cornerRadius = corner)
            drawRoundRect(
                color = highlightColor,
                topLeft = topLeft,
                size = Size(side, side),
                cornerRadius = corner,
                style = Stroke(width = radius * 0.05f)
            )
        }

        MascotShape.CAT -> {
            // Ушки кота
            val leftEar = Path().apply {
                moveTo(center.x - radius * 0.78f, center.y - radius * 0.35f)
                lineTo(center.x - radius * 0.76f, center.y - radius * 1.08f)
                lineTo(center.x - radius * 0.18f, center.y - radius * 0.78f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(center.x + radius * 0.78f, center.y - radius * 0.35f)
                lineTo(center.x + radius * 0.76f, center.y - radius * 1.08f)
                lineTo(center.x + radius * 0.18f, center.y - radius * 0.78f)
                close()
            }
            drawPath(leftEar, brush = bodyBrush)
            drawPath(rightEar, brush = bodyBrush)

            // Внутренние розовые ушки
            val leftInner = Path().apply {
                moveTo(center.x - radius * 0.66f, center.y - radius * 0.48f)
                lineTo(center.x - radius * 0.66f, center.y - radius * 0.92f)
                lineTo(center.x - radius * 0.30f, center.y - radius * 0.72f)
                close()
            }
            val rightInner = Path().apply {
                moveTo(center.x + radius * 0.66f, center.y - radius * 0.48f)
                lineTo(center.x + radius * 0.66f, center.y - radius * 0.92f)
                lineTo(center.x + radius * 0.30f, center.y - radius * 0.72f)
                close()
            }
            drawPath(leftInner, color = blushColor.copy(alpha = 0.55f))
            drawPath(rightInner, color = blushColor.copy(alpha = 0.55f))

            drawOval(
                brush = bodyBrush,
                topLeft = Offset(center.x - radius * 1.03f, center.y - radius * 0.92f),
                size = Size(radius * 2.06f, radius * 1.84f)
            )
        }

        MascotShape.ROBOT -> {
            // Боковые "ушки"-болты
            drawRoundRect(
                color = lerpColor(faceColor, featureColor, 0.25f),
                topLeft = Offset(center.x - radius * 1.15f, center.y - radius * 0.22f),
                size = Size(radius * 0.22f, radius * 0.44f),
                cornerRadius = CornerRadius(radius * 0.08f, radius * 0.08f)
            )
            drawRoundRect(
                color = lerpColor(faceColor, featureColor, 0.25f),
                topLeft = Offset(center.x + radius * 0.93f, center.y - radius * 0.22f),
                size = Size(radius * 0.22f, radius * 0.44f),
                cornerRadius = CornerRadius(radius * 0.08f, radius * 0.08f)
            )

            // Корпус экрана
            val w = radius * 2.0f
            val h = radius * 1.72f
            val topLeft = Offset(center.x - w / 2f, center.y - h / 2f)
            val cr = CornerRadius(radius * 0.42f, radius * 0.42f)
            drawRoundRect(brush = bodyBrush, topLeft = topLeft, size = Size(w, h), cornerRadius = cr)
            drawRoundRect(
                color = featureColor.copy(alpha = 0.25f),
                topLeft = topLeft,
                size = Size(w, h),
                cornerRadius = cr,
                style = Stroke(width = radius * 0.06f)
            )
            // Внутренняя рамка дисплея
            val inset = radius * 0.14f
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                cornerRadius = CornerRadius(radius * 0.28f, radius * 0.28f),
                style = Stroke(width = radius * 0.03f)
            )
        }

        MascotShape.BLOB -> {
            val path = Path().apply {
                val points = 32
                for (i in 0 until points) {
                    val theta = (i.toFloat() / points) * 2f * PI.toFloat()
                    val r = radius * (1.0f + 0.07f * sin(3f * theta) + 0.04f * cos(2f * theta))
                    val x = center.x + r * cos(theta)
                    val y = center.y + r * sin(theta)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(path, brush = bodyBrush)
            drawPath(path, color = highlightColor, style = Stroke(width = radius * 0.05f))
        }
    }

    // Нежный верхний блик на голове
    drawOval(
        color = Color.White.copy(alpha = 0.16f),
        topLeft = Offset(center.x - radius * 0.45f, center.y - radius * 0.76f),
        size = Size(radius * 0.65f, radius * 0.24f)
    )
}

private fun DrawScope.drawMascotEyes(
    eyeStyle: EyeStyle,
    mood: MascotMood,
    leftEye: Offset,
    rightEye: Offset,
    pupilShift: Offset,
    blinkScale: Float,
    radius: Float,
    featureColor: Color,
    faceColor: Color
) {
    val strokeW = radius * 0.085f

    when (eyeStyle) {
        EyeStyle.CLASSIC -> {
            val rx = radius * 0.12f
            val ry = radius * 0.155f * blinkScale
            for (eye in listOf(leftEye, rightEye)) {
                val p = eye + pupilShift
                drawOval(
                    color = featureColor,
                    topLeft = Offset(p.x - rx, p.y - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
                if (blinkScale > 0.4f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = radius * 0.038f,
                        center = Offset(p.x - rx * 0.35f, p.y - ry * 0.35f)
                    )
                }
            }
        }

        EyeStyle.KAWAII -> {
            val rx = radius * 0.155f
            val ry = radius * 0.175f * blinkScale
            for (eye in listOf(leftEye, rightEye)) {
                val p = eye + pupilShift
                drawOval(
                    color = featureColor,
                    topLeft = Offset(p.x - rx, p.y - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
                if (blinkScale > 0.45f) {
                    drawCircle(
                        color = Color.White,
                        radius = radius * 0.058f,
                        center = Offset(p.x - rx * 0.32f, p.y - ry * 0.32f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = radius * 0.028f,
                        center = Offset(p.x + rx * 0.30f, p.y + ry * 0.28f)
                    )
                }
            }
        }

        EyeStyle.HAPPY -> {
            val r = radius * 0.16f
            for (eye in listOf(leftEye, rightEye)) {
                val p = eye + pupilShift * 0.6f
                drawArc(
                    color = featureColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(p.x - r, p.y - r * 0.7f),
                    size = Size(r * 2f, r * 1.6f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        EyeStyle.STAR -> {
            val s = radius * 0.2f * blinkScale
            for (eye in listOf(leftEye, rightEye)) {
                drawSparkle(center = eye + pupilShift, size = s, color = featureColor)
            }
        }

        EyeStyle.CYBER -> {
            val w = radius * 0.30f
            val h = radius * 0.13f * blinkScale
            for (eye in listOf(leftEye, rightEye)) {
                val p = eye + pupilShift
                drawRoundRect(
                    color = featureColor,
                    topLeft = Offset(p.x - w / 2f, p.y - h / 2f),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f)
                )
                if (blinkScale > 0.4f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(p.x - w * 0.35f, p.y - h * 0.35f),
                        size = Size(w * 0.45f, h * 0.3f),
                        cornerRadius = CornerRadius(h * 0.15f, h * 0.15f)
                    )
                }
            }
        }

        EyeStyle.WINK -> {
            // Левый глаз — открытый с бликом
            val lp = leftEye + pupilShift
            val rx = radius * 0.145f
            val ry = radius * 0.165f * blinkScale
            drawOval(
                color = featureColor,
                topLeft = Offset(lp.x - rx, lp.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            if (blinkScale > 0.45f) {
                drawCircle(
                    color = Color.White,
                    radius = radius * 0.05f,
                    center = Offset(lp.x - rx * 0.3f, lp.y - ry * 0.3f)
                )
            }
            // Правый глаз — подмигивание
            val rp = rightEye + pupilShift * 0.5f
            val winkPath = Path().apply {
                moveTo(rp.x - radius * 0.14f, rp.y - radius * 0.07f)
                lineTo(rp.x + radius * 0.12f, rp.y)
                lineTo(rp.x - radius * 0.14f, rp.y + radius * 0.08f)
            }
            drawPath(
                path = winkPath,
                color = featureColor,
                style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    // Модификаторы настроения (веки и брови)
    when (mood) {
        MascotMood.SLEEPY -> {
            val lidH = radius * 0.18f
            val lidW = radius * 0.38f
            for (eye in listOf(leftEye, rightEye)) {
                val p = eye + pupilShift * 0.5f
                drawRect(
                    color = faceColor,
                    topLeft = Offset(p.x - lidW / 2f, p.y - radius * 0.24f),
                    size = Size(lidW, lidH)
                )
                drawLine(
                    color = featureColor,
                    start = Offset(p.x - lidW * 0.42f, p.y - radius * 0.06f),
                    end = Offset(p.x + lidW * 0.42f, p.y - radius * 0.06f),
                    strokeWidth = strokeW * 0.7f,
                    cap = StrokeCap.Round
                )
            }
        }

        MascotMood.GRUMPY -> {
            drawLine(
                color = featureColor,
                start = Offset(leftEye.x - radius * 0.18f, leftEye.y - radius * 0.24f),
                end = Offset(leftEye.x + radius * 0.15f, leftEye.y - radius * 0.14f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = featureColor,
                start = Offset(rightEye.x + radius * 0.18f, rightEye.y - radius * 0.24f),
                end = Offset(rightEye.x - radius * 0.15f, rightEye.y - radius * 0.14f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round
            )
        }

        MascotMood.SURPRISED -> {
            val browR = radius * 0.16f
            for (eye in listOf(leftEye, rightEye)) {
                drawArc(
                    color = featureColor,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(eye.x - browR, eye.y - radius * 0.34f),
                    size = Size(browR * 2f, browR * 1.1f),
                    style = Stroke(width = strokeW * 0.7f, cap = StrokeCap.Round)
                )
            }
        }

        MascotMood.PLAYFUL -> {
            drawArc(
                color = featureColor,
                startAngle = 200f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(leftEye.x - radius * 0.14f, leftEye.y - radius * 0.32f),
                size = Size(radius * 0.28f, radius * 0.16f),
                style = Stroke(width = strokeW * 0.65f, cap = StrokeCap.Round)
            )
        }

        MascotMood.COOL -> {
            drawLine(
                color = featureColor,
                start = Offset(leftEye.x - radius * 0.18f, leftEye.y - radius * 0.22f),
                end = Offset(leftEye.x + radius * 0.16f, leftEye.y - radius * 0.22f),
                strokeWidth = strokeW * 0.75f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = featureColor,
                start = Offset(rightEye.x - radius * 0.16f, rightEye.y - radius * 0.25f),
                end = Offset(rightEye.x + radius * 0.18f, rightEye.y - radius * 0.20f),
                strokeWidth = strokeW * 0.75f,
                cap = StrokeCap.Round
            )
        }

        MascotMood.AUTO, MascotMood.HAPPY, MascotMood.CALM -> Unit
    }
}

private fun DrawScope.drawBoopedEyes(
    leftEye: Offset,
    rightEye: Offset,
    radius: Float,
    featureColor: Color
) {
    val strokeW = radius * 0.09f
    val leftPath = Path().apply {
        moveTo(leftEye.x - radius * 0.14f, leftEye.y - radius * 0.10f)
        lineTo(leftEye.x + radius * 0.10f, leftEye.y)
        lineTo(leftEye.x - radius * 0.14f, leftEye.y + radius * 0.10f)
    }
    val rightPath = Path().apply {
        moveTo(rightEye.x + radius * 0.14f, rightEye.y - radius * 0.10f)
        lineTo(rightEye.x - radius * 0.10f, rightEye.y)
        lineTo(rightEye.x + radius * 0.14f, rightEye.y + radius * 0.10f)
    }
    drawPath(leftPath, color = featureColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(rightPath, color = featureColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawMascotMouth(
    mouthStyle: MouthStyle,
    mood: MascotMood,
    center: Offset,
    radius: Float,
    featureColor: Color,
    blushColor: Color
) {
    val strokeW = radius * 0.08f
    val resolvedMouth = when {
        mood == MascotMood.SURPRISED && mouthStyle == MouthStyle.SMILE -> MouthStyle.SURPRISED
        mood == MascotMood.GRUMPY && mouthStyle == MouthStyle.SMILE -> MouthStyle.NEUTRAL
        else -> mouthStyle
    }

    when (resolvedMouth) {
        MouthStyle.SMILE -> {
            val w = radius * 0.42f
            val h = radius * 0.26f
            drawArc(
                color = featureColor,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x - w / 2f, center.y - h * 0.65f),
                size = Size(w, h),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }

        MouthStyle.CAT -> {
            val path = Path().apply {
                moveTo(center.x - radius * 0.24f, center.y - radius * 0.03f)
                quadraticTo(
                    center.x - radius * 0.12f, center.y + radius * 0.14f,
                    center.x, center.y - radius * 0.01f
                )
                quadraticTo(
                    center.x + radius * 0.12f, center.y + radius * 0.14f,
                    center.x + radius * 0.24f, center.y - radius * 0.03f
                )
            }
            drawPath(path, color = featureColor, style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        MouthStyle.OPEN -> {
            val w = radius * 0.44f
            val h = radius * 0.28f
            val path = Path().apply {
                moveTo(center.x - w / 2f, center.y - h * 0.2f)
                lineTo(center.x + w / 2f, center.y - h * 0.2f)
                arcTo(
                    rect = Rect(center.x - w / 2f, center.y - h * 0.7f, center.x + w / 2f, center.y + h * 0.8f),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                close()
            }
            drawPath(path, color = featureColor)
            drawOval(
                color = blushColor.copy(alpha = 0.85f),
                topLeft = Offset(center.x - w * 0.26f, center.y + h * 0.14f),
                size = Size(w * 0.52f, h * 0.42f)
            )
        }

        MouthStyle.NEUTRAL -> {
            drawLine(
                color = featureColor,
                start = Offset(center.x - radius * 0.15f, center.y + radius * 0.02f),
                end = Offset(center.x + radius * 0.15f, center.y + radius * 0.02f),
                strokeWidth = strokeW * 0.9f,
                cap = StrokeCap.Round
            )
        }

        MouthStyle.SURPRISED -> {
            drawOval(
                color = featureColor,
                topLeft = Offset(center.x - radius * 0.10f, center.y - radius * 0.09f),
                size = Size(radius * 0.20f, radius * 0.24f)
            )
        }

        MouthStyle.SMIRK -> {
            val path = Path().apply {
                moveTo(center.x - radius * 0.18f, center.y + radius * 0.04f)
                quadraticTo(
                    center.x + radius * 0.06f, center.y + radius * 0.08f,
                    center.x + radius * 0.22f, center.y - radius * 0.08f
                )
            }
            drawPath(path, color = featureColor, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawAntenna(
    center: Offset,
    radius: Float,
    gazeX: Float,
    faceColor: Color,
    featureColor: Color
) {
    val base = Offset(center.x, center.y - radius * 0.85f)
    val tip = Offset(center.x + gazeX * radius * 0.25f, center.y - radius * 1.32f)
    drawLine(
        color = featureColor.copy(alpha = 0.8f),
        start = base,
        end = tip,
        strokeWidth = radius * 0.07f,
        cap = StrokeCap.Round
    )
    drawCircle(color = Color(0xFFFFD54F), radius = radius * 0.12f, center = tip)
    drawCircle(color = Color.White.copy(alpha = 0.7f), radius = radius * 0.04f, center = tip - Offset(radius * 0.03f, radius * 0.03f))
}

private fun DrawScope.drawHeadphonesBand(
    center: Offset,
    radius: Float,
    featureColor: Color
) {
    val bandR = radius * 1.08f
    drawArc(
        color = Color(0xFF2B2F3A),
        startAngle = 185f,
        sweepAngle = 170f,
        useCenter = false,
        topLeft = Offset(center.x - bandR, center.y - bandR),
        size = Size(bandR * 2f, bandR * 2f),
        style = Stroke(width = radius * 0.14f, cap = StrokeCap.Round)
    )
    // Амбушюры
    drawRoundRect(
        color = Color(0xFF2B2F3A),
        topLeft = Offset(center.x - radius * 1.22f, center.y - radius * 0.28f),
        size = Size(radius * 0.28f, radius * 0.56f),
        cornerRadius = CornerRadius(radius * 0.14f, radius * 0.14f)
    )
    drawRoundRect(
        color = Color(0xFF2B2F3A),
        topLeft = Offset(center.x + radius * 0.94f, center.y - radius * 0.28f),
        size = Size(radius * 0.28f, radius * 0.56f),
        cornerRadius = CornerRadius(radius * 0.14f, radius * 0.14f)
    )
    drawRoundRect(
        color = Color(0xFFFF6600),
        topLeft = Offset(center.x - radius * 1.18f, center.y - radius * 0.18f),
        size = Size(radius * 0.08f, radius * 0.36f),
        cornerRadius = CornerRadius(radius * 0.04f, radius * 0.04f)
    )
    drawRoundRect(
        color = Color(0xFFFF6600),
        topLeft = Offset(center.x + radius * 1.10f, center.y - radius * 0.18f),
        size = Size(radius * 0.08f, radius * 0.36f),
        cornerRadius = CornerRadius(radius * 0.04f, radius * 0.04f)
    )
}

private fun DrawScope.drawForegroundAccessory(
    accessory: MascotAccessory,
    headCenter: Offset,
    faceCenter: Offset,
    leftEye: Offset,
    rightEye: Offset,
    radius: Float,
    featureColor: Color,
    breathProgress: Float
) {
    when (accessory) {
        MascotAccessory.GLASSES -> {
            val lensR = radius * 0.24f
            val stroke = Stroke(width = radius * 0.06f)
            drawCircle(color = Color.White.copy(alpha = 0.15f), radius = lensR, center = leftEye)
            drawCircle(color = Color.White.copy(alpha = 0.15f), radius = lensR, center = rightEye)
            drawCircle(color = featureColor, radius = lensR, center = leftEye, style = stroke)
            drawCircle(color = featureColor, radius = lensR, center = rightEye, style = stroke)
            drawLine(
                color = featureColor,
                start = Offset(leftEye.x + lensR, leftEye.y),
                end = Offset(rightEye.x - lensR, rightEye.y),
                strokeWidth = radius * 0.06f
            )
        }

        MascotAccessory.SUNGLASSES -> {
            val w = radius * 0.46f
            val h = radius * 0.32f
            val cr = CornerRadius(radius * 0.10f, radius * 0.10f)
            val shadeColor = Color(0xFF14161A)
            for (eye in listOf(leftEye, rightEye)) {
                val tl = Offset(eye.x - w / 2f, eye.y - h / 2f)
                drawRoundRect(color = shadeColor, topLeft = tl, size = Size(w, h), cornerRadius = cr)
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(tl.x + w * 0.22f, tl.y + h * 0.78f),
                    end = Offset(tl.x + w * 0.50f, tl.y + h * 0.18f),
                    strokeWidth = radius * 0.055f,
                    cap = StrokeCap.Round
                )
            }
            drawLine(
                color = shadeColor,
                start = Offset(leftEye.x + w * 0.45f, leftEye.y - h * 0.22f),
                end = Offset(rightEye.x - w * 0.45f, rightEye.y - h * 0.22f),
                strokeWidth = radius * 0.08f
            )
        }

        MascotAccessory.CROWN -> {
            val baseY = headCenter.y - radius * 0.84f
            val crownPath = Path().apply {
                moveTo(headCenter.x - radius * 0.42f, baseY)
                lineTo(headCenter.x - radius * 0.48f, baseY - radius * 0.42f)
                lineTo(headCenter.x - radius * 0.16f, baseY - radius * 0.20f)
                lineTo(headCenter.x, baseY - radius * 0.50f)
                lineTo(headCenter.x + radius * 0.16f, baseY - radius * 0.20f)
                lineTo(headCenter.x + radius * 0.48f, baseY - radius * 0.42f)
                lineTo(headCenter.x + radius * 0.42f, baseY)
                close()
            }
            drawPath(crownPath, color = Color(0xFFFFC107))
            drawPath(crownPath, color = Color(0xFFB45309), style = Stroke(width = radius * 0.04f, join = StrokeJoin.Round))
            drawCircle(color = Color(0xFFEF4444), radius = radius * 0.055f, center = Offset(headCenter.x, baseY - radius * 0.12f))
        }

        MascotAccessory.BANDAID -> {
            val pos = Offset(faceCenter.x + radius * 0.36f, faceCenter.y - radius * 0.48f)
            rotate(degrees = 24f, pivot = pos) {
                val w = radius * 0.46f
                val h = radius * 0.18f
                val tl = Offset(pos.x - w / 2f, pos.y - h / 2f)
                drawRoundRect(
                    color = Color(0xFFF5D0A9),
                    topLeft = tl,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f)
                )
                drawRect(
                    color = Color(0xFFFFF3E0),
                    topLeft = Offset(pos.x - w * 0.18f, tl.y + h * 0.1f),
                    size = Size(w * 0.36f, h * 0.8f)
                )
                drawRoundRect(
                    color = Color(0xFFC08B5C),
                    topLeft = tl,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                    style = Stroke(width = radius * 0.025f)
                )
            }
        }

        MascotAccessory.HALO -> {
            val bob = (breathProgress - 0.5f) * radius * 0.12f
            drawOval(
                color = Color(0xFFFFE066),
                topLeft = Offset(headCenter.x - radius * 0.52f, headCenter.y - radius * 1.24f + bob),
                size = Size(radius * 1.04f, radius * 0.24f),
                style = Stroke(width = radius * 0.09f)
            )
        }

        MascotAccessory.NONE, MascotAccessory.ANTENNA, MascotAccessory.HEADPHONES -> Unit
    }
}

private fun DrawScope.drawSparkle(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - size)
        quadraticTo(center.x, center.y, center.x + size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + size)
        quadraticTo(center.x, center.y, center.x - size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - size)
        close()
    }
    drawPath(path, color = color)
}

private fun lerpColor(a: Color, b: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebViewBoopFaceMascot(
    modifier: Modifier,
    config: BoopFaceConfig,
    avatarAssetPath: String,
    darkTheme: Boolean,
    onBoop: ((String) -> Unit)?
) {
    val pointerController = LocalBoopFacePointer.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current

    val currentDarkTheme by rememberUpdatedState(darkTheme)
    val currentConfig by rememberUpdatedState(config)
    var webView by remember { mutableStateOf<WebView?>(null) }
    var mascotTopLeft by remember { mutableStateOf(Offset.Zero) }
    var mascotSizePx by remember { mutableStateOf(IntSize.Zero) }
    var lastDispatchTime by remember { mutableLongStateOf(0L) }
    var boopCount by remember { mutableLongStateOf(0L) }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                mascotTopLeft = coords.positionInRoot()
                mascotSizePx = coords.size
            }
            .pointerInput(config.hapticOnBoop, onBoop) {
                detectTapGestures(
                    onTap = {
                        if (config.hapticOnBoop) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        boopCount += 1L
                        onBoop?.invoke(BOOP_REACTIONS[(boopCount % BOOP_REACTIONS.size).toInt()])
                    }
                )
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val assetLoader = WebViewAssetLoader.Builder()
                    .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(ctx))
                    .build()

                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(AndroidColor.TRANSPARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.setSupportZoom(false)
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    clearCache(true)

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                            Log.d(
                                TAG,
                                "JS [${msg.messageLevel()}]: ${msg.message()} (${msg.sourceId()}:${msg.lineNumber()})"
                            )
                            return true
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest
                        ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.setBackgroundColor(AndroidColor.TRANSPARENT)
                            applyWebViewConfig(view, currentConfig, currentDarkTheme)
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError
                        ) {
                            Log.e(TAG, "Load error: ${request.url} -> ${error.description}")
                        }
                    }

                    loadUrl("https://appassets.androidplatform.net/assets/$avatarAssetPath?v=${System.currentTimeMillis()}")
                    webView = this
                }
            },
            onRelease = { view ->
                webView = null
                view.stopLoading()
                view.webViewClient = WebViewClient()
                view.webChromeClient = null
                view.destroy()
            }
        )
    }

    LaunchedEffect(webView, config, darkTheme) {
        val currentView = webView ?: return@LaunchedEffect
        applyWebViewConfig(currentView, config, darkTheme)
        delay(250)
        applyWebViewConfig(currentView, config, darkTheme)
    }

    // Проброс касаний со всего экрана в WebView
    val pointerPos = pointerController.pointerRootPosition
    val pointerPressed = pointerController.isPressed
    val eventType = pointerController.lastEventType
    val interactionMillis = pointerController.lastInteractionMillis

    LaunchedEffect(pointerPos, pointerPressed, interactionMillis, config.fullScreenReaction) {
        val currentView = webView ?: return@LaunchedEffect
        if (!config.fullScreenReaction || pointerPos == null) return@LaunchedEffect

        val now = System.currentTimeMillis()
        if (eventType == PointerEventType.Move && now - lastDispatchTime < 16L) return@LaunchedEffect
        lastDispatchTime = now

        val localCssX = (pointerPos.x - mascotTopLeft.x) / density
        val localCssY = (pointerPos.y - mascotTopLeft.y) / density
        val centerX = mascotTopLeft.x + mascotSizePx.width / 2f
        val centerY = mascotTopLeft.y + mascotSizePx.height / 2f
        val screenW = maxOf(pointerController.screenSize.width.toFloat(), 1f)
        val screenH = maxOf(pointerController.screenSize.height.toFloat(), 1f)
        val nx = ((pointerPos.x - centerX) / (screenW * 0.5f) * config.trackingSensitivity).coerceIn(-1f, 1f)
        val ny = ((pointerPos.y - centerY) / (screenH * 0.5f) * config.trackingSensitivity).coerceIn(-1f, 1f)

        val jsType = when (eventType) {
            PointerEventType.Press -> "down"
            PointerEventType.Release -> "up"
            else -> "move"
        }

        val js = """
            (function(){
              var x = $localCssX, y = $localCssY, nx = $nx, ny = $ny, pressed = $pointerPressed, t = '$jsType';
              var ev = t === 'down' ? 'pointerdown' : (t === 'up' ? 'pointerup' : 'pointermove');
              var mv = t === 'down' ? 'mousedown' : (t === 'up' ? 'mouseup' : 'mousemove');
              var opts = { clientX: x, clientY: y, pageX: x, pageY: y, bubbles: true, cancelable: true, pointerId: 1, pointerType: 'touch', isPrimary: true };
              try {
                window.dispatchEvent(new PointerEvent(ev, opts));
                document.dispatchEvent(new PointerEvent(ev, opts));
                window.dispatchEvent(new MouseEvent(mv, opts));
                document.dispatchEvent(new MouseEvent(mv, opts));
                window.dispatchEvent(new CustomEvent('boopface:pointer', { detail: { x: x, y: y, nx: nx, ny: ny, pressed: pressed, type: t } }));
              } catch (e) {}
            })();
        """.trimIndent()
        currentView.evaluateJavascript(js, null)
    }
}

private fun applyWebViewConfig(webView: WebView?, config: BoopFaceConfig, dark: Boolean) {
    if (webView == null) return
    val json = config.toJsJson(dark)
    val js = """
        (function(){
          if ($dark) { document.documentElement.classList.add('dark'); }
          else { document.documentElement.classList.remove('dark'); }
          var cfg = $json;
          window.__boopFaceConfig = cfg;
          document.documentElement.style.setProperty('--boop-face-color', cfg.faceColor);
          document.documentElement.style.setProperty('--boop-feature-color', cfg.featureColor);
          document.documentElement.style.setProperty('--boop-blush-color', cfg.blushColor);
          if (typeof window.applyBoopFaceConfig === 'function') {
            window.applyBoopFaceConfig(cfg);
          }
          window.dispatchEvent(new CustomEvent('boopface:config', { detail: cfg }));
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}

private fun findAvatarAssetPath(assets: AssetManager): String? {
    return runCatching {
        val boopEntries = assets.list("boopface")?.toList().orEmpty()
        if (boopEntries.contains("avatar.html")) return@runCatching "boopface/avatar.html"

        val rootEntries = assets.list("")?.toList().orEmpty()
        if (rootEntries.contains("avatar.html")) return@runCatching "avatar.html"

        for (entry in rootEntries) {
            val childEntries = assets.list(entry)?.toList().orEmpty()
            if (childEntries.contains("avatar.html")) return@runCatching "$entry/avatar.html"
        }
        null
    }.getOrNull()
}
