package com.mistysteps.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mistysteps.app.data.FogSettings
import com.mistysteps.app.resources.Res
import com.mistysteps.app.resources.radius_body
import com.mistysteps.app.resources.radius_little
import com.mistysteps.app.resources.radius_lot
import com.mistysteps.app.resources.radius_medium
import com.mistysteps.app.resources.radius_title
import org.jetbrains.compose.resources.stringResource

/**
 * How much mist a step clears: a three-stop slider (very little, medium, a lot). [radiusM] is the stored radius in metres;
 * [onRadiusChange] gets one of [FogSettings.LEVELS]. The platform keeps the choice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearRadiusCard(radiusM: Double, onRadiusChange: (Double) -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Frost, shadowElevation = 2.dp) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.radius_title), fontSize = MistyType.body, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.radius_body), color = Ink, fontSize = MistyType.body, lineHeight = MistyType.bodyLine)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                ClearingArt(clearedCells = 2)
                val colors = SliderDefaults.colors(thumbColor = Ink, activeTrackColor = Ink)
                Slider(
                    value = FogSettings.levelOf(radiusM).toFloat(),
                    onValueChange = { onRadiusChange(FogSettings.LEVELS[it.toInt().coerceIn(0, 2)]) },
                    valueRange = 0f..2f,
                    steps = 1,
                    colors = colors,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    // A round knob on a track with no gap around it.
                    thumb = { SliderDefaults.Thumb(remember { MutableInteractionSource() }, colors = colors, thumbSize = DpSize(28.dp, 28.dp)) },
                    track = { state -> SliderDefaults.Track(state, colors = colors, thumbTrackGapSize = 0.dp, drawStopIndicator = null) },
                )
                ClearingArt(clearedCells = 6)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RadiusLabel(stringResource(Res.string.radius_little), FogSettings.LITTLE_M, Alignment.Start)
                RadiusLabel(stringResource(Res.string.radius_medium), FogSettings.MEDIUM_M, Alignment.CenterHorizontally)
                RadiusLabel(stringResource(Res.string.radius_lot), FogSettings.LOT_M, Alignment.End)
            }
        }
    }
}

private const val ART_CELLS = 15

/**
 * Pixel art of a round clearing, [clearedCells] cells from the centre to the edge, with a dark pixel for you in the
 * centre. Same grid at both ends of the slider so only the clearing differs.
 */
@Composable
private fun ClearingArt(clearedCells: Int) {
    Canvas(Modifier.size(40.dp)) {
        val cell = size.width / ART_CELLS
        val mid = ART_CELLS / 2
        for (y in 0 until ART_CELLS) for (x in 0 until ART_CELLS) {
            val dx = x - mid
            val dy = y - mid
            val color = when {
                dx == 0 && dy == 0 -> Ink
                dx * dx + dy * dy <= clearedCells * clearedCells -> Color(0xFF9CC48B)
                else -> continue // only the clearing is drawn, no mist around it
            }
            drawRect(color, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
        }
    }
}

@Composable
private fun RadiusLabel(name: String, meters: Double, align: Alignment.Horizontal) {
    Column(horizontalAlignment = align) {
        Text(name, color = Dusk, fontSize = MistyType.body)
        Text("${meters.toInt()} m", color = Ink, fontSize = MistyType.body)
    }
}
