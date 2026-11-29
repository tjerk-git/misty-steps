package com.mistysteps.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mistysteps.app.resources.Res
import com.mistysteps.app.resources.onboarding_1_body
import com.mistysteps.app.resources.onboarding_1_title
import com.mistysteps.app.resources.onboarding_2_body
import com.mistysteps.app.resources.onboarding_2_title
import com.mistysteps.app.resources.onboarding_3_body
import com.mistysteps.app.resources.onboarding_3_title
import com.mistysteps.app.resources.onboarding_4_body
import com.mistysteps.app.resources.onboarding_4_title
import com.mistysteps.app.resources.onboarding_choose
import com.mistysteps.app.resources.onboarding_next
import com.mistysteps.app.resources.onboarding_skip
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import com.mistysteps.app.character.Characters

private const val PAGES = 4

/** The Bowen knot of the pin button (same outline as ic_bowen_knot.xml on Android), on a 24 by 24 grid. */
private const val KNOT_PATH = "M9,9H15V15H9Z M9,9V6A3,3 0 1 0 6,9H9 M15,9V6A3,3 0 1 1 18,9H15 M9,15V18A3,3 0 1 1 6,15H9 M15,15V18A3,3 0 1 0 18,15H15"

/** The page that explains the long-press pin; the one after it is the privacy page. */
private const val PIN_PAGE = 2

/**
 * Four short screens for a new install: what the app is, how it works, how to leave a pin and the privacy promise.
 * [onDone] runs after the last page ("Choose provinces"), [onSkip] from the Skip link; the caller shows the
 * province picker after either.
 */
@Composable
fun OnboardingScreen(onDone: () -> Unit, onSkip: () -> Unit, startPage: Int = 0) {
    val pager = rememberPagerState(initialPage = startPage.coerceIn(0, PAGES - 1)) { PAGES }
    val scope = rememberCoroutineScope()
    PlatformBackHandler { if (pager.currentPage > 0) scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } else onSkip() }

    val titles = listOf(Res.string.onboarding_1_title, Res.string.onboarding_2_title, Res.string.onboarding_3_title, Res.string.onboarding_4_title)
    val bodies = listOf(Res.string.onboarding_1_body, Res.string.onboarding_2_body, Res.string.onboarding_3_body, Res.string.onboarding_4_body)

    Box(
        Modifier
            .fillMaxSize()
            .blockTouchesBelow()
            .background(Brush.verticalGradient(listOf(Color(0xFFF4F5FA), Color(0xFFDCE1EE)))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onSkip) { Text(stringResource(Res.string.onboarding_skip), color = Dusk) }
            }
            // Swipe back and forth between the pages; the dots and the button follow the pager.
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Illustration(page)
                    Spacer(Modifier.height(32.dp))
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                        Text(
                            stringResource(titles[page]),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = MistyType.headline,
                            lineHeight = MistyType.headlineLine,
                            color = Ink,
                            textAlign = TextAlign.Start,
                        )
                        // Paragraphs are separated by a blank line in the string.
                        stringResource(bodies[page]).split("\n\n").forEach { paragraph ->
                            Spacer(Modifier.height(12.dp))
                            Text(paragraph, fontSize = MistyType.body, lineHeight = MistyType.bodyLine, color = Dusk, textAlign = TextAlign.Start)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(PAGES) { i ->
                    Box(Modifier.size(8.dp).background(if (i == pager.currentPage) Ink else Color(0xFFB9C1D6), CircleShape))
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { if (pager.currentPage < PAGES - 1) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } else onDone() },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White),
            ) {
                Text(
                    stringResource(if (pager.currentPage < PAGES - 1) Res.string.onboarding_next else Res.string.onboarding_choose),
                    fontSize = MistyType.body,
                )
            }
        }
    }
}

/** Your wanderer: standing in a patch of mist, then walking inside the clearing ring, then standing again. */
@Composable
private fun Illustration(page: Int) {
    val character by Characters.selected.collectAsState()
    val frames = remember(character) { character?.let { SpriteFrames(it) } }
    val ticker = rememberTicker(stepMs = Characters.WALK_FRAME_MS)
    // The last page is about not staring at your phone: the duck does it for you.
    if (page == PAGES - 1) {
        val duck = remember { Characters.all.firstOrNull { it.id == "duck" } ?: character }
        if (duck != null) {
            Box(
                Modifier.size(200.dp).drawBehind {
                    drawCircle(
                        Brush.radialGradient(listOf(Color(0xE6FFFFFF), Color(0x00FFFFFF)), center = center, radius = size.minDimension / 2),
                        radius = size.minDimension / 2,
                    )
                },
                contentAlignment = Alignment.Center,
            ) { DuckPhone(duck, 112.dp) }
            return
        }
    }
    if (page == PIN_PAGE) {
        PinScene(frames, ticker.value)
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
        Modifier
            .size(if (page == 1) 150.dp else 200.dp)
            .drawBehind {
                // Mist behind the character.
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xE6FFFFFF), Color(0x00FFFFFF)), center = center, radius = size.minDimension / 2),
                    radius = size.minDimension / 2,
                )
                // The cleared ring, as on the map, on the page about clearing.
                if (page == 1) {
                    drawCircle(Ember.copy(alpha = 0.18f), radius = size.minDimension * 0.34f, center = Offset(center.x, center.y))
                    drawCircle(Ember.copy(alpha = 0.7f), radius = size.minDimension * 0.34f, center = center, style = Stroke(width = 3.dp.toPx()))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(if (page == 1) 84.dp else 112.dp)
                .drawBehind { frames?.let { drawSprite(it.at(walking = page == 1, timeMs = ticker.value)) } },
        )
    }
    // Riding along does not clear the mist: a dog in a car, driving past.
    if (page == 1) {
        Spacer(Modifier.height(44.dp))
        CarScene(width = 140.dp)
        Spacer(Modifier.height(28.dp))
    }
    }
}

/**
 * The pin page: your character on a patch of cleared ground, a pin standing on it, and the knot button that places it.
 * A little fog at the edge says why a pin needs cleared ground.
 */
@Composable
private fun PinScene(frames: SpriteFrames?, timeMs: Long) {
    val knotPath = remember { PathParser().parsePathString(KNOT_PATH).toPath() }
    Box(
        Modifier
            .size(220.dp)
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xE6FFFFFF), Color(0x00FFFFFF)), center = center, radius = size.minDimension / 2),
                    radius = size.minDimension / 2,
                )
                // The cleared ground, as on the map.
                drawCircle(Color(0xFFEDE9DD), radius = size.minDimension * 0.36f, center = Offset(center.x, center.y + 16.dp.toPx()))
                // Fog at the edge of it.
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xE6BEC6E1), Color(0x00BEC6E1)),
                        center = Offset(center.x + 58.dp.toPx(), center.y + 36.dp.toPx()),
                        radius = 38.dp.toPx(),
                    ),
                    radius = 38.dp.toPx(),
                    center = Offset(center.x + 58.dp.toPx(), center.y + 36.dp.toPx()),
                )
                // The knot button, as on the map: a white round button with a Bowen knot, ringed to say "tap here".
                val button = Offset(center.x + 62.dp.toPx(), center.y - 70.dp.toPx())
                drawCircle(Ember.copy(alpha = 0.28f), radius = 30.dp.toPx(), center = button, style = Stroke(width = 3.dp.toPx()))
                drawCircle(Color(0x1F000000), radius = 22.dp.toPx(), center = button + Offset(0f, 2.dp.toPx()))
                drawCircle(Color.White, radius = 22.dp.toPx(), center = button)
                val k = 22.dp.toPx() / 24f * 1.1f
                withTransform({ translate(button.x - 12f * k, button.y - 12f * k); scale(k, k, Offset.Zero) }) {
                    drawPath(knotPath, Ink, style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                // The pin hangs on the middle of the cleared ground.
                val press = Offset(center.x + 4.dp.toPx(), center.y - 4.dp.toPx())
                // The pin: a round head with a white dot, pointing at the touch point.
                val tip = Offset(press.x, press.y + 8.dp.toPx())
                val head = Offset(tip.x, tip.y - 26.dp.toPx())
                drawOval(Color(0x2E000000), topLeft = Offset(tip.x - 8.dp.toPx(), tip.y - 2.dp.toPx()), size = androidx.compose.ui.geometry.Size(16.dp.toPx(), 5.dp.toPx()))
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(head.x - 11.dp.toPx(), head.y + 6.dp.toPx())
                    lineTo(head.x + 11.dp.toPx(), head.y + 6.dp.toPx())
                    close()
                }
                drawPath(path, Ember)
                drawCircle(Ember, radius = 13.dp.toPx(), center = head)
                drawCircle(Color.White, radius = 5.dp.toPx(), center = head)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .offset(x = (-26).dp, y = 30.dp)
                .size(80.dp)
                .drawBehind { frames?.let { drawSprite(it.at(walking = false, timeMs = timeMs)) } },
        )
    }
}
