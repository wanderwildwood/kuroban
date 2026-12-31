package com.wanderwildwood.kuroban.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD

/**
 * A labelled row of mutually exclusive choices, as plain words: the chosen one is white on
 * black, the others have no box round them. A dashed line closes the row.
 */
@Composable
internal fun <T> ChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        TextMMD(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (option in options) {
                val chosen = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        // The tab role is the one Android reports as "selected"; with a button or
                        // radio role the choice comes out as "checked" and "selected" stays false.
                        .selectable(selected = chosen, role = Role.Tab, onClick = { onSelect(option) })
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .background(
                                color = if (chosen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(6.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextMMD(
                            text = optionLabel(option),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (chosen) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        DashedRule()
    }
}

@Composable
private fun DashedRule() {
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(2.dp)) {
        val dash = 3.dp.toPx()
        drawLine(
            color = ink,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
        )
    }
}

/**
 * [rows] shown whole when they fit, with [spare] given whatever height is left under them; a
 * [PagedColumn] when they do not fit (large text, a phone on its side), and no [spare].
 */
@Composable
internal fun RowsWithSpare(
    modifier: Modifier = Modifier,
    rows: List<@Composable () -> Unit>,
    spare: @Composable () -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minHeight = 0)
        val plain = subcompose("plain") {
            Column(Modifier.fillMaxWidth()) { rows.forEach { it() } }
        }.map { it.measure(loose.copy(maxHeight = Constraints.Infinity)) }
        val height = plain.maxOfOrNull { it.height } ?: 0
        if (height <= constraints.maxHeight) {
            val left = constraints.maxHeight - height
            val under = subcompose("spare", spare)
                .map { it.measure(Constraints.fixed(constraints.maxWidth, left)) }
            layout(constraints.maxWidth, constraints.maxHeight) {
                plain.forEach { it.place(0, 0) }
                under.forEach { it.place(0, height) }
            }
        } else {
            val paged = subcompose("paged") {
                PagedColumn { rows.forEach { row -> item { row() } } }
            }.map { it.measure(loose) }
            layout(constraints.maxWidth, constraints.maxHeight) {
                paged.forEach { it.place(0, 0) }
            }
        }
    }
}
