package com.momentum.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.remember
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.momentum.app.util.NoteFormat

/**
 * A text field with no box, label or underline: just the words on the page. Used where the
 * screen itself is the paper (a note, a journal entry); forms use [MomentumTextField].
 *
 * @param placeholder Shown faintly while the field is empty.
 */
@Composable
fun PlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    singleLine: Boolean = false,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        singleLine = singleLine,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions.Default.copy(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(placeholder, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
                inner()
            }
        },
    )
}

/**
 * [PlainTextField] for a note's text, which may carry [NoteFormat]'s line marks. Headings are
 * drawn larger and bolder and list marks in the accent colour, without changing the text.
 *
 * It works on a [TextFieldValue] so the caller can change the line the cursor is on.
 */
@Composable
fun FormattedTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val accent = MaterialTheme.colorScheme.primary
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val marks = remember(accent, faint) {
        VisualTransformation { text ->
            val styled = buildAnnotatedString {
                append(text.text)
                var start = 0
                text.text.split('\n').forEach { line ->
                    when (NoteFormat.prefixOf(line)?.first) {
                        NoteFormat.Kind.HEADING -> {
                            addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = style.fontSize * 1.2f), start, start + line.length)
                            addStyle(SpanStyle(color = faint), start, start + 1)
                        }
                        NoteFormat.Kind.BULLET -> addStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold), start, start + 1)
                        NoteFormat.Kind.NUMBERED ->
                            addStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold), start, start + line.indexOf(' '))
                        null -> Unit
                    }
                    start += line.length + 1
                }
            }
            TransformedText(styled, OffsetMapping.Identity)
        }
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions.Default.copy(capitalization = KeyboardCapitalization.Sentences),
        visualTransformation = marks,
        decorationBox = { inner ->
            Box {
                if (value.text.isEmpty()) {
                    Text(placeholder, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
                inner()
            }
        },
    )
}
