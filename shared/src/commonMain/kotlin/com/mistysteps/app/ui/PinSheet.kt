package com.mistysteps.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import com.mistysteps.app.resources.Res
import com.mistysteps.app.resources.cancel
import com.mistysteps.app.resources.pin_delete
import com.mistysteps.app.resources.pin_edit
import com.mistysteps.app.resources.pin_edit_title
import com.mistysteps.app.resources.pin_keep
import com.mistysteps.app.resources.pin_leave
import com.mistysteps.app.resources.pin_note
import com.mistysteps.app.resources.pin_note_hint
import com.mistysteps.app.resources.pin_note_optional
import com.mistysteps.app.resources.pin_on_walk
import com.mistysteps.app.resources.pin_place
import com.mistysteps.app.resources.pin_remove
import com.mistysteps.app.resources.pin_remove_title
import com.mistysteps.app.resources.save
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mistysteps.app.pin.Pin
import com.mistysteps.app.pin.PinGroup
import com.mistysteps.app.pin.textResource
import com.mistysteps.app.pin.titleResource
import com.mistysteps.app.pin.PinLabel
import com.mistysteps.app.pin.PinRules
import com.mistysteps.app.pin.PinSprites

/** Which pin sheet is open on the map screen. */
sealed interface PinSheetState {
    /** Leaving a new pin here. [sessionId] is the walk it's dropped on, null for a long-press. */
    data class New(val lat: Double, val lon: Double, val sessionId: Long?) : PinSheetState

    /** Looking at (and maybe editing) an existing pin. */
    data class Open(val pinId: Long) : PinSheetState
}

/** Solid, unlike the map cards: the map mustn't show through a sheet you read and type in. */
private val SheetColor = Frost.copy(alpha = 1f)

/** "Leave a pin": pick a label, maybe add a note. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewPinSheet(
    onPlace: (labelKey: String, note: String?) -> Unit,
    onDismiss: () -> Unit,
    confirmText: String? = null,
) {
    var label by remember { mutableStateOf<PinLabel?>(null) }
    var note by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SheetColor,
    ) {
        val chosen = label
        SheetBody(
            buttons = {
                Button(
                    onClick = { if (chosen != null) onPlace(chosen.key, PinRules.cleanNote(note)) },
                    enabled = chosen != null && PinRules.canPlace(chosen, PinRules.cleanNote(note)),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                ) { Text(confirmText ?: stringResource(Res.string.pin_place)) }
            },
        ) {
            SheetTitle(stringResource(Res.string.pin_leave))
            LabelPicker(selected = label, onSelect = { label = it })
            Spacer(Modifier.height(12.dp))
            NoteField(note, required = label == PinLabel.OTHER, onChange = { note = it })
        }
    }
}

/** A pin you tapped: what it says, and edit or delete it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinDetailSheet(
    pin: Pin,
    onSave: (labelKey: String, note: String?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by remember(pin.id) { mutableStateOf(false) }
    var picked by remember(pin.id) { mutableStateOf<PinLabel?>(null) }
    var note by remember(pin.id) { mutableStateOf(pin.note.orEmpty()) }
    var confirmDelete by remember(pin.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SheetColor,
    ) {
        if (!editing) {
            SheetBody(
                buttons = {
                    TextButton(onClick = { confirmDelete = true }) { Text(stringResource(Res.string.pin_delete), color = Ember) }
                    TextButton(onClick = { editing = true }) { Text(stringResource(Res.string.pin_edit), color = Ink) }
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PinIcon(pin.label, 48)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(pin.label.textResource), color = Ink, fontSize = MistyType.body, fontWeight = FontWeight.SemiBold)
                        val placed = buildList {
                            add(formatDate(pin.time))
                            pin.sessionId?.let { add(stringResource(Res.string.pin_on_walk, formatDate(it))) }
                        }
                        Text(placed.joinToString(" · "), color = Dusk, fontSize = MistyType.caption)
                    }
                }
                pin.note?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, color = Ink, fontSize = MistyType.body)
                }
            }
        } else {
            val shown = picked ?: pin.label
            SheetBody(
                buttons = {
                    TextButton(onClick = { editing = false; picked = null; note = pin.note.orEmpty() }) {
                        Text(stringResource(Res.string.cancel), color = Dusk)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(PinRules.keyAfterEdit(pin.labelKey, picked), PinRules.cleanNote(note)) },
                        enabled = PinRules.canPlace(shown, PinRules.cleanNote(note)),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    ) { Text(stringResource(Res.string.save)) }
                },
            ) {
                SheetTitle(stringResource(Res.string.pin_edit_title))
                LabelPicker(selected = shown, onSelect = { picked = it })
                Spacer(Modifier.height(12.dp))
                NoteField(note, required = shown == PinLabel.OTHER, onChange = { note = it })
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.pin_remove_title)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(Res.string.pin_remove), color = Ember) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.pin_keep)) } },
        )
    }
}

/**
 * A sheet's content scrolls; its buttons stay below it, so the keyboard never hides them.
 */
@Composable
private fun ColumnScope.SheetBody(
    buttons: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        content = content,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp)
            .navigationBarsPadding(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
        content = buttons,
    )
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = MistyType.title, color = Ink)
    Spacer(Modifier.height(12.dp))
}

/** The labels in their groups, three to a row, then "Something else". */
@Composable
private fun LabelPicker(selected: PinLabel?, onSelect: (PinLabel) -> Unit) {
    for (group in PinGroup.entries) {
        Text(stringResource(group.titleResource), fontSize = MistyType.body, fontWeight = FontWeight.SemiBold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (label in PinLabel.entries.filter { it.group == group }) {
                LabelTile(label, label == selected, Modifier.weight(1f)) { onSelect(label) }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LabelTile(PinLabel.OTHER, selected == PinLabel.OTHER, Modifier.weight(1f)) {
            onSelect(PinLabel.OTHER)
        }
        Spacer(Modifier.weight(2f).height(1.dp))
    }
}

@Composable
private fun LabelTile(label: PinLabel, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .background(if (selected) Color.White else Color.Transparent, shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) Accent else Color(0xFFDCE1EE), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PinIcon(label, 40)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(label.textResource),
            fontSize = MistyType.caption,
            lineHeight = MistyType.captionLine,
            color = Ink,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2,
        )
    }
}

@Composable
private fun NoteField(note: String, required: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = note,
        onValueChange = { onChange(it.take(PinRules.NOTE_MAX)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(stringResource(if (required) Res.string.pin_note else Res.string.pin_note_optional)) },
        placeholder = { Text(stringResource(Res.string.pin_note_hint)) },
        supportingText = { Text("${note.length}/${PinRules.NOTE_MAX}") },
    )
}

