/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.ui.main.compose.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.fcitx.fcitx5.android.ui.app.AppConfirmButtons
import org.fcitx.fcitx5.android.ui.app.AppDialog
import org.fcitx.fcitx5.android.ui.app.AppTextField

private data class FieldSpec(
    val label: String,
    val value: String,
)

@Composable
private fun SimpleFieldsDialog(
    title: String,
    fields: List<FieldSpec>,
    onValuesChange: (List<TextFieldValue>) -> Unit,
    onConfirm: (List<TextFieldValue>) -> Unit,
    onDismiss: () -> Unit,
) {
    var show by remember { mutableStateOf(true) }
    var texts by remember { mutableStateOf(fields.map { TextFieldValue(it.value) }) }
    AppDialog(
        show = show,
        title = title,
        onDismissRequest = {
            show = false
            onDismiss()
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            fields.forEachIndexed { index, field ->
                AppTextField(
                    value = texts[index],
                    onValueChange = { updated ->
                        texts = texts.toMutableList().also { it[index] = updated }
                        onValuesChange(texts)
                    },
                    label = field.label,
                    modifier = Modifier.fillMaxWidth().then(
                        if (index == 0) Modifier else Modifier.padding(top = 8.dp)
                    ),
                )
            }
        }
        AppConfirmButtons(
            onCancel = {
                show = false
                onDismiss()
            },
            onConfirm = {
                show = false
                onConfirm(texts)
                onDismiss()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
}

/** OK/Cancel dialog with two text fields, in miuix style (used by the quick phrase editor). */
@Composable
fun SimpleTwoFieldDialog(
    title: String,
    field1Label: String,
    field2Label: String,
    value1: String,
    value2: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    SimpleFieldsDialog(
        title = title,
        fields = listOf(FieldSpec(field1Label, value1), FieldSpec(field2Label, value2)),
        onValuesChange = { },
        onConfirm = { onConfirm(it[0].text, it[1].text) },
        onDismiss = onDismiss,
    )
}

/** OK/Cancel dialog with three text fields, in miuix style (pinyin custom phrase editor). */
@Composable
fun SimpleThreeFieldDialog(
    title: String,
    field1Label: String,
    field2Label: String,
    field3Label: String,
    value1: String,
    value2: String,
    value3: String,
    onConfirm: (String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    SimpleFieldsDialog(
        title = title,
        fields = listOf(
            FieldSpec(field1Label, value1),
            FieldSpec(field2Label, value2),
            FieldSpec(field3Label, value3),
        ),
        onValuesChange = { },
        onConfirm = { onConfirm(it[0].text, it[1].text, it[2].text) },
        onDismiss = onDismiss,
    )
}

/** Minimal OK/Cancel dialog with a single text field, in miuix style. */
@Composable
fun SimpleTextFieldDialog(
    title: String,
    hint: String,
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    SimpleFieldsDialog(
        title = title,
        fields = listOf(FieldSpec(hint, value)),
        onValuesChange = { onValueChange(it[0].text) },
        onConfirm = { onConfirm() },
        onDismiss = onDismiss,
    )
}