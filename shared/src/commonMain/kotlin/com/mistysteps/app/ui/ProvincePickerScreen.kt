package com.mistysteps.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mistysteps.app.resources.Res
import com.mistysteps.app.resources.data_download
import com.mistysteps.app.resources.data_wait_wifi
import com.mistysteps.app.resources.data_warning
import com.mistysteps.app.resources.maps_data_year
import com.mistysteps.app.resources.maps_failed
import com.mistysteps.app.resources.picker_continue
import com.mistysteps.app.resources.picker_country_be
import com.mistysteps.app.resources.picker_country_de
import com.mistysteps.app.resources.picker_country_nl
import com.mistysteps.app.resources.picker_selected_of
import com.mistysteps.app.resources.picker_keep_going
import com.mistysteps.app.resources.picker_existing
import com.mistysteps.app.resources.picker_later
import com.mistysteps.app.resources.picker_offline
import com.mistysteps.app.resources.picker_skip
import com.mistysteps.app.resources.picker_title
import com.mistysteps.app.resources.picker_total
import com.mistysteps.app.resources.picker_download
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import com.mistysteps.app.maps.DownloadPolicy
import com.mistysteps.app.maps.PackManager
import com.mistysteps.app.maps.PackEntry
import com.mistysteps.app.maps.PackState
import com.mistysteps.app.maps.PickerState
import com.mistysteps.app.maps.formatSize

/**
 * "Which provinces do you want to explore?" A check box and size per province, the total, Download and Skip.
 * [preselected] ticks provinces up front (an existing user's most-walked province); [existingUser] adds the
 * line about the online map being gone. Mobile data asks first for downloads of 50 MB or more.
 */
@Composable
fun ProvincePickerScreen(
    provinces: List<PackEntry>?,
    packs: PackManager,
    preselected: Set<String>,
    existingUser: Boolean,
    onDone: () -> Unit,
) {
    PlatformBackHandler(onBack = onDone)
    packs.version.collectAsState().value // recompose when a download starts or finishes
    // Saved as a list: it survives rotation and the app being killed in the background.
    var ticked by rememberSaveable { mutableStateOf(preselected.toList()) }
    var askAboutData by rememberSaveable { mutableStateOf(false) }
    val state = PickerState(provinces.orEmpty(), ticked.toSet())
    val toDownload = if (provinces != null) state.toDownload(packs::state) else emptyList()
    val downloadBytes = toDownload.sumOf { it.totalBytes }

    // After Download the page stays, showing each province's progress; Continue then leaves it while the downloads go on.
    var started by rememberSaveable { mutableStateOf(false) }
    val inProgress = started || state.options.any { packs.state(it) is PackState.Downloading }

    // One folder per country; a folder starts open when it is the only one or holds something ticked or installed.
    val countries = state.options.groupBy { it.country }.toList().sortedBy { (code, _) -> code }
    var expanded by rememberSaveable {
        mutableStateOf(
            countries.filter { (_, list) -> countries.size == 1 || list.any { it.id in state.selected || packs.state(it) !is PackState.NotDownloaded } }
                .map { it.first },
        )
    }
    val rows = buildList {
        countries.forEach { (code, list) ->
            val open = code in expanded
            add(PickerRow.Country(code, list.count { it.id in state.selected || packs.state(it) is PackState.Ready }, list.size, list.sumOf { it.totalBytes }, open))
            if (open) list.forEachIndexed { i, entry -> add(PickerRow.Province(entry, last = i == list.lastIndex)) }
        }
    }

    fun start(unmeteredOnly: Boolean) {
        toDownload.forEach { packs.download(it, unmeteredOnly) }
        started = true
    }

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
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                stringResource(Res.string.picker_title),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = MistyType.title,
                lineHeight = MistyType.titleLine,
                color = Ink,
            )
            if (existingUser) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.picker_existing), fontSize = MistyType.body, lineHeight = MistyType.bodyLine, color = Dusk)
            }
            Spacer(Modifier.height(16.dp))

            if (provinces == null) {
                Text(stringResource(Res.string.picker_offline), fontSize = MistyType.body, color = Dusk)
                Spacer(Modifier.weight(1f))
            } else {
                Surface(
                    Modifier.weight(1f).fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Frost,
                    shadowElevation = 2.dp,
                ) {
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        items(rows.size) { i ->
                            when (val row = rows[i]) {
                                is PickerRow.Country -> CountryRow(
                                    row,
                                    onClick = { expanded = if (row.code in expanded) expanded - row.code else expanded + row.code },
                                )
                                is PickerRow.Province -> {
                                    val entry = row.entry
                                    val packState = packs.state(entry)
                                    val busy = packState is PackState.Ready || packState is PackState.Downloading
                                    val checked = entry.id in state.selected || busy
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .clickable(enabled = !busy) { ticked = state.toggle(entry.id).selected.toList() },
                                    ) {
                                        TreeLines(last = row.last)
                                        Row(
                                            Modifier
                                                .weight(1f)
                                                .background(if (checked) Accent.copy(alpha = 0.10f) else Color.Transparent, RoundedCornerShape(12.dp))
                                                .padding(vertical = 10.dp, horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            PickBox(checked = checked, enabled = !busy)
                                            Spacer(Modifier.width(14.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(entry.name, color = Ink, fontSize = MistyType.body)
                                                when (packState) {
                                                    is PackState.Ready -> Text(stringResource(Res.string.maps_data_year, packState.year), color = Dusk, fontSize = MistyType.caption)
                                                    is PackState.Downloading -> DownloadProgress(entry.id, packState, Modifier.padding(end = 12.dp))
                                                    is PackState.Failed -> Text(stringResource(Res.string.maps_failed), color = Ember, fontSize = MistyType.caption)
                                                    else -> {}
                                                }
                                            }
                                            Text(formatSize(entry.totalBytes), color = Dusk, fontSize = MistyType.body)
                                        }
                                    }
                                }
                            }
                            // A line under every row, so each choice reads as its own.
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.copy(alpha = 0.10f)))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            if (provinces != null) {
                Text(
                    stringResource(Res.string.picker_total, formatSize(state.totalBytes)),
                    color = Ink,
                    fontSize = MistyType.body,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                if (inProgress) {
                    Button(
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White),
                    ) {
                        Text(stringResource(Res.string.picker_continue), fontSize = MistyType.body)
                    }
                    Text(
                        stringResource(Res.string.picker_keep_going),
                        color = Dusk,
                        fontSize = MistyType.caption,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                } else {
                    Button(
                        onClick = {
                            if (DownloadPolicy.needsDataWarning(packs.isMetered(), downloadBytes)) askAboutData = true else start(unmeteredOnly = false)
                        },
                        enabled = toDownload.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White),
                    ) {
                        Text(pluralStringResource(Res.plurals.picker_download, toDownload.size, toDownload.size), fontSize = MistyType.body)
                    }
                }
            }
            if (!inProgress) {
                TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.picker_skip), color = Dusk)
                }
            }
            Text(
                stringResource(Res.string.picker_later),
                color = Dusk,
                fontSize = MistyType.caption,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }

    if (askAboutData) {
        AlertDialog(
            onDismissRequest = { askAboutData = false },
            text = { Text(stringResource(Res.string.data_warning, formatSize(downloadBytes))) },
            confirmButton = {
                TextButton(onClick = { askAboutData = false; start(unmeteredOnly = false) }) {
                    Text(stringResource(Res.string.data_download))
                }
            },
            dismissButton = {
                TextButton(onClick = { askAboutData = false; start(unmeteredOnly = true) }) {
                    Text(stringResource(Res.string.data_wait_wifi))
                }
            },
        )
    }
}


private sealed interface PickerRow {
    /** A folder: [picked] of [count] provinces ticked or installed, [bytes] for all of them. */
    data class Country(val code: String, val picked: Int, val count: Int, val bytes: Long, val open: Boolean) : PickerRow
    data class Province(val entry: PackEntry, val last: Boolean) : PickerRow
}

/** The folder row of a country: a chevron, the name, how many are picked and the size of the lot. */
@Composable
private fun CountryRow(row: PickerRow.Country, onClick: () -> Unit) {
    val name = when (row.code) {
        "nl" -> stringResource(Res.string.picker_country_nl)
        "be" -> stringResource(Res.string.picker_country_be)
        "de" -> stringResource(Res.string.picker_country_de)
        else -> row.code.replaceFirstChar { it.uppercase() }
    }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(20.dp).rotate(if (row.open) 90f else 0f)) {
            val w = size.width
            val path = Path().apply { moveTo(w * 0.35f, w * 0.2f); lineTo(w * 0.68f, w * 0.5f); lineTo(w * 0.35f, w * 0.8f) }
            drawPath(path, Ink, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = Ink, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = MistyType.title, lineHeight = MistyType.titleLine)
            Text(stringResource(Res.string.picker_selected_of, row.picked, row.count), color = Dusk, fontSize = MistyType.caption)
        }
        Text(formatSize(row.bytes), color = Dusk, fontSize = MistyType.body)
    }
}

/** The line down the left of a folder's provinces, with a branch to each one, like a file tree. */
@Composable
private fun TreeLines(last: Boolean) {
    Canvas(Modifier.width(28.dp).fillMaxHeight()) {
        val x = 18.dp.toPx()
        val mid = size.height / 2
        val color = Ink.copy(alpha = 0.25f)
        drawLine(color, Offset(x, 0f), Offset(x, if (last) mid else size.height), strokeWidth = 2.dp.toPx())
        drawLine(color, Offset(x, mid), Offset(size.width, mid), strokeWidth = 2.dp.toPx())
    }
}

/** A big tick box (32 dp): filled and ticked when picked, an outline when not, dimmed when it cannot be changed. */
@Composable
private fun PickBox(checked: Boolean, enabled: Boolean) {
    val shape = RoundedCornerShape(9.dp)
    val tone = if (enabled) Accent else Accent.copy(alpha = 0.5f)
    Box(
        Modifier
            .size(32.dp)
            .background(if (checked) tone else Color.White, shape)
            .border(2.dp, if (checked) tone else Ink.copy(alpha = 0.45f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Canvas(Modifier.size(32.dp)) {
                val w = size.width
                val path = Path().apply { moveTo(w * 0.24f, w * 0.52f); lineTo(w * 0.43f, w * 0.70f); lineTo(w * 0.76f, w * 0.32f) }
                drawPath(path, Color.White, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
