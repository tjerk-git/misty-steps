package com.mistysteps.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mistysteps.app.resources.Res
import com.mistysteps.app.resources.curious_body
import com.mistysteps.app.resources.curious_soon
import com.mistysteps.app.resources.curious_title
import org.jetbrains.compose.resources.stringResource

/**
 * A teaser, nothing more: sight packs (small, curious places that show above the mist) are coming, and testers may look.
 * It loads nothing, asks for nothing and does nothing when tapped.
 */
@Composable
fun CuriousPlacesCard() {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Frost, shadowElevation = 2.dp) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.curious_title), fontSize = MistyType.body, fontWeight = FontWeight.SemiBold, color = Ink)
                Box(Modifier.background(Color(0xFFE3E8F2), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(stringResource(Res.string.curious_soon), fontSize = MistyType.caption, color = Dusk)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (px in SightTeaser.icons) Box(Modifier.size(40.dp).drawBehind { drawSprite(px) })
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(Res.string.curious_body), fontSize = MistyType.caption, lineHeight = MistyType.bodyLine, color = Dusk)
        }
    }
}
