package com.crossthreads.bible.ui.theme

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sin

private const val VELLUM_SHADER_SRC = """
uniform float2 uSize;
uniform half4 uBaseColor;
uniform half4 uGlowColor;
uniform float uGrainStrength;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));
    float2 glowCenter = float2(0.5, 0.0);
    float2 dVec = float2((uv.x - glowCenter.x) * 1.1, uv.y - glowCenter.y);
    float dist = length(dVec);
    float glow = smoothstep(0.85, 0.0, dist);

    // Whisper-subtle micro-vellum paper fiber grain
    float n1 = hash21(floor(fragCoord * 0.65));
    float n2 = hash21(floor(fragCoord * 0.25) + 17.3);
    float grain = ((n1 * 0.6 + n2 * 0.4) - 0.5) * uGrainStrength;

    half3 col = mix(uBaseColor.rgb, uGlowColor.rgb, half(glow * uGlowColor.a));
    col += half3(grain);
    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""

private const val GOLD_FOIL_SHADER_SRC = """
uniform float2 uSize;
uniform float uTime;
uniform float2 uTilt;
uniform half4 uDeepGold;
uniform half4 uMidGold;
uniform half4 uBrightGold;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));
    float sweep = fract(uTime * 0.14 + uTilt.x * 0.24 + uTilt.y * 0.16);
    float diag = (uv.x * 0.72 + uv.y * 0.48);
    float band1 = exp(-pow((diag - sweep) * 6.5, 2.0));
    float band2 = exp(-pow((diag - fract(sweep + 0.5)) * 9.0, 2.0)) * 0.45;
    float sheen = clamp(band1 + band2, 0.0, 1.0);

    half3 baseCol = mix(uDeepGold.rgb, uMidGold.rgb, half(clamp(0.35 + 0.65 * sin(diag * 3.14159), 0.0, 1.0)));
    half3 finalCol = mix(baseCol, uBrightGold.rgb, half(sheen));
    return half4(finalCol, 1.0);
}
"""

private const val SPOKEN_HALO_SHADER_SRC = """
uniform float2 uSize;
uniform float uTime;
uniform half4 uGold;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));
    float pulse = 0.55 + 0.45 * sin(uTime * 3.2);
    float edgeX = min(uv.x, 1.0 - uv.x);
    float edgeY = min(uv.y, 1.0 - uv.y);
    float borderDist = min(edgeX * 6.0, edgeY * 2.2);
    float edgeGlow = smoothstep(0.55, 0.0, borderDist);
    float wash = 0.12 + 0.12 * pulse;
    float alpha = clamp(wash + edgeGlow * 0.24 * pulse, 0.0, 0.42);
    return half4(uGold.rgb * alpha, alpha);
}
"""

/**
 * Tactile procedural micro-vellum background with a soft warm candlelit radial reading vignette.
 * Uses AGSL [RuntimeShader] on API 33+ and falls back to a smooth radial gradient on API 26–32.
 */
fun Modifier.scriptoriumVellumBackground(themeMode: ThemeMode): Modifier = drawWithCache {
    val baseColor = when (themeMode) {
        ThemeMode.DARK -> MidnightBackground
        ThemeMode.LIGHT -> LightBackground
        ThemeMode.SEPIA -> SepiaBackground
    }
    val glowColor = when (themeMode) {
        ThemeMode.DARK -> Color(0xFFD4AF37).copy(alpha = 0.10f)
        ThemeMode.LIGHT -> Color(0xFFD4AF37).copy(alpha = 0.11f)
        ThemeMode.SEPIA -> Color(0xFFB8860B).copy(alpha = 0.11f)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = RuntimeShader(VELLUM_SHADER_SRC).apply {
            setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            setFloatUniform("uBaseColor", baseColor.red, baseColor.green, baseColor.blue, 1f)
            setFloatUniform("uGlowColor", glowColor.red, glowColor.green, glowColor.blue, glowColor.alpha)
            setFloatUniform("uGrainStrength", if (themeMode == ThemeMode.DARK) 0.022f else 0.028f)
        }
        val brush = ShaderBrush(shader)
        onDrawBehind {
            drawRect(brush)
        }
    } else {
        val radius = size.maxDimension * 0.75f
        val radialBrush = Brush.radialGradient(
            colors = listOf(glowColor, Color.Transparent),
            center = Offset(size.width * 0.5f, 0f),
            radius = radius
        )
        onDrawBehind {
            drawRect(baseColor)
            drawRect(radialBrush)
        }
    }
}

/**
 * Lifecycle-aware smoothed device tilt vector normalized to [-1, 1] on x and y.
 * Uses [Sensor.TYPE_GRAVITY] (falling back to [Sensor.TYPE_ACCELEROMETER]) and unregisters
 * automatically on pause/dispose so battery impact is zero off-screen.
 */
@Composable
fun rememberDeviceTilt(): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tiltState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        var smoothX = 0f
        var smoothY = 0f
        val alpha = 0.12f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val nx = (event.values[0] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                val ny = (event.values[1] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                smoothX += (nx - smoothX) * alpha
                smoothY += (ny - smoothY) * alpha
                tiltState.value = Offset(smoothX, smoothY)
            }

            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }

        var registered = false
        fun register() {
            if (!registered) {
                registered = sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
        fun unregister() {
            if (registered) {
                sensorManager.unregisterListener(listener)
                registered = false
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }

    return tiltState
}

/**
 * Anisotropic metallic gold-leaf foil border that sweeps softly across the frame and
 * responds subtly to device tilt via [tiltOffset].
 * Uses AGSL [RuntimeShader] on API 33+ and falls back to a diagonal metallic gradient on API 26–32.
 */
@Composable
fun Modifier.goldLeafFoilBorder(
    shape: Shape,
    borderWidth: Dp = 1.dp,
    alpha: Float = 0.85f,
    animated: Boolean = true,
    tiltOffset: Offset = Offset.Zero
): Modifier {
    val time = if (animated) {
        val transition = rememberInfiniteTransition(label = "GoldFoilSweep")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "GoldFoilTime"
        )
        value
    } else {
        1.6f
    }

    val deepGold = remember { Color(0xFF9C7A1F) }
    val midGold = remember { Color(0xFFCFB53B) }
    val brightGold = remember { Color(0xFFF6E39A) }

    return this.drawWithCache {
        val strokePx = borderWidth.toPx()
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply {
            when (outline) {
                is Outline.Rectangle -> addRect(outline.rect)
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Generic -> addPath(outline.path)
            }
        }

        val brush: Brush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val shader = RuntimeShader(GOLD_FOIL_SHADER_SRC).apply {
                setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                setFloatUniform("uTime", time)
                setFloatUniform("uTilt", tiltOffset.x, tiltOffset.y)
                setFloatUniform("uDeepGold", deepGold.red, deepGold.green, deepGold.blue, 1f)
                setFloatUniform("uMidGold", midGold.red, midGold.green, midGold.blue, 1f)
                setFloatUniform("uBrightGold", brightGold.red, brightGold.green, brightGold.blue, 1f)
            }
            ShaderBrush(shader)
        } else {
            val shiftX = tiltOffset.x * size.width * 0.28f
            val shiftY = tiltOffset.y * size.height * 0.20f
            Brush.linearGradient(
                colors = listOf(deepGold, brightGold, midGold, deepGold),
                start = Offset(shiftX, shiftY),
                end = Offset(size.width + shiftX, size.height + shiftY)
            )
        }

        onDrawWithContent {
            drawContent()
            drawPath(
                path = path,
                brush = brush,
                alpha = alpha,
                style = Stroke(width = strokePx)
            )
        }
    }
}

/**
 * Gentle breathing golden acoustic halo drawn behind the actively narrated verse.
 */
@Composable
fun Modifier.spokenVerseHalo(
    isActive: Boolean,
    shape: Shape
): Modifier {
    if (!isActive) return this

    val transition = rememberInfiniteTransition(label = "SpokenVerseHalo")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SpokenHaloTime"
    )

    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val shader = RuntimeShader(SPOKEN_HALO_SHADER_SRC).apply {
                setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                setFloatUniform("uTime", time)
                setFloatUniform("uGold", AntiqueGold.red, AntiqueGold.green, AntiqueGold.blue, 1f)
            }
            val brush = ShaderBrush(shader)
            onDrawBehind {
                drawOutline(outline = outline, brush = brush)
            }
        } else {
            val pulseAlpha = 0.14f + 0.10f * ((sin(time) + 1f) * 0.5f)
            val wash = AntiqueGold.copy(alpha = pulseAlpha)
            onDrawBehind {
                drawOutline(outline = outline, color = wash)
                drawOutline(
                    outline = outline,
                    color = AntiqueGold.copy(alpha = (pulseAlpha * 2.2f).coerceAtMost(0.6f)),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }
    }
}
