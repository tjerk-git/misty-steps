package com.mistysteps.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.mistysteps.app.data.FogSettings
import com.mistysteps.app.resources.Res
import com.mistysteps.app.resources.radius_body
import com.mistysteps.app.resources.radius_title
import com.mistysteps.app.resources.radius_value
import org.jetbrains.compose.resources.stringResource

private val ClearingGreen = Color(0xFF9CC48B)

/**
 * How much mist a step clears: a big circle that grows and shrinks with a plain slider underneath, and the distance under
 * the circle. [radiusM] is the stored radius in metres; [onRadiusChange] gets whole metres from [FogSettings.MIN_M] to
 * [FogSettings.MAX_M]. The platform keeps the choice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearRadiusCard(radiusM: Double, onRadiusChange: (Double) -> Unit) {
    val radius = FogSettings.normalize(radiusM)
    // Starts at the saved value (no animation when the card first appears), then follows the slider with a soft spring.
    val share by animateFloatAsState(
        targetValue = (radius / FogSettings.MAX_M).toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "clearing",
    )
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Frost, shadowElevation = 2.dp) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.radius_title), fontSize = MistyType.body, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.radius_body), color = Ink, fontSize = MistyType.body, lineHeight = MistyType.bodyLine)
            Spacer(Modifier.height(16.dp))
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                val centre = Offset(size.width / 2, size.height / 2)
                drawCircle(ClearingGreen, radius = size.width / 2 * share, center = centre)
                drawCircle(Ink, radius = size.width * 0.015f, center = centre)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.radius_value, radius.toInt()),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = MistyType.title,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
            )
            Spacer(Modifier.height(8.dp))
            val colors = SliderDefaults.colors(thumbColor = Ink, activeTrackColor = Ink)
            Slider(
                value = radius.toFloat(),
                onValueChange = { onRadiusChange(FogSettings.normalize(it.toDouble())) },
                valueRange = FogSettings.MIN_M.toFloat()..FogSettings.MAX_M.toFloat(),
                steps = (FogSettings.MAX_M - FogSettings.MIN_M).toInt() - 1,
                colors = colors,
                modifier = Modifier.fillMaxWidth(),
                // A round knob on a track with no gap around it.
                thumb = { SliderDefaults.Thumb(remember { MutableInteractionSource() }, colors = colors, thumbSize = DpSize(28.dp, 28.dp)) },
                // No tick marks for the 19 steps: the circle and the label already say where you are.
                track = { state ->
                    SliderDefaults.Track(state, colors = colors, thumbTrackGapSize = 0.dp, drawStopIndicator = null, drawTick = { _, _ -> })
                },
            )
        }
    }
}
