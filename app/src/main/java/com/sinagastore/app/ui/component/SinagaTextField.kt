package com.sinagastore.app.ui.component

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

enum class SinagaFieldType {
    TEXT,
    NUMBER,
    CURRENCY,
    SEARCH,
    PHONE,
    MULTILINE
}

@Composable
fun SinagaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    type: SinagaFieldType = SinagaFieldType.TEXT,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    errorMessage: String? = null,
    supportingText: String? = null,
    maxLength: Int = when (type) {
        SinagaFieldType.CURRENCY -> 15
        SinagaFieldType.NUMBER -> 12
        SinagaFieldType.PHONE -> 20
        SinagaFieldType.MULTILINE -> 500
        else -> 150
    },
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val keyboardType = when (type) {
        SinagaFieldType.NUMBER,
        SinagaFieldType.CURRENCY -> KeyboardType.Number

        SinagaFieldType.PHONE -> KeyboardType.Phone

        else -> KeyboardType.Text
    }

    val imeAction = when (type) {
        SinagaFieldType.SEARCH -> ImeAction.Search
        SinagaFieldType.MULTILINE -> ImeAction.Default
        else -> ImeAction.Done
    }

    val isMultiline = type == SinagaFieldType.MULTILINE

    val message = errorMessage ?: supportingText

    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val filteredInput = when (type) {
                SinagaFieldType.NUMBER,
                SinagaFieldType.CURRENCY -> {
                    input.filter { it in '0'..'9' }
                }

                SinagaFieldType.PHONE -> {
                    input.filterIndexed { index, character ->
                        character in '0'..'9' ||
                                (character == '+' && index == 0)
                    }
                }

                else -> input
            }

            if (filteredInput.length <= maxLength) {
                onValueChange(filteredInput)
            }
        },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        readOnly = readOnly,
        label = {
            Text(text = label)
        },
        placeholder = {
            Text(text = placeholder)
        },
        prefix = if (type == SinagaFieldType.CURRENCY) {
            {
                Text(text = "Rp ")
            }
        } else {
            null
        },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = errorMessage != null,
        supportingText = if (message != null) {
            {
                Text(text = message)
            }
        } else {
            null
        },
        singleLine = !isMultiline,
        minLines = if (isMultiline) 3 else 1,
        maxLines = if (isMultiline) 5 else 1,
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        visualTransformation = if (
            type == SinagaFieldType.CURRENCY
        ) {
            RupiahVisualTransformation
        } else {
            VisualTransformation.None
        }
    )
}

private object RupiahVisualTransformation : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text

        val formatted = original
            .reversed()
            .chunked(3)
            .joinToString(".")
            .reversed()

        val mapping = object : OffsetMapping {

            override fun originalToTransformed(offset: Int): Int {
                val safeOffset = offset.coerceIn(0, original.length)

                if (safeOffset == 0) return 0

                var digits = 0

                formatted.forEachIndexed { index, character ->
                    if (character != '.') {
                        digits++
                    }

                    if (digits == safeOffset) {
                        return index + 1
                    }
                }

                return formatted.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                return formatted
                    .take(offset.coerceIn(0, formatted.length))
                    .count { it != '.' }
            }
        }

        return TransformedText(
            text = AnnotatedString(formatted),
            offsetMapping = mapping
        )
    }
}