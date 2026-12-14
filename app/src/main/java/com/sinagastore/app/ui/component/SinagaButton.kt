package com.sinagastore.app.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class SinagaButtonType {
    PRIMARY,
    SECONDARY,
    DANGER,
    TEXT
}

@Composable
fun SinagaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: SinagaButtonType = SinagaButtonType.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    fullWidth: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val buttonModifier = modifier
        .then(
            if (fullWidth) Modifier.fillMaxWidth()
            else Modifier
        )
        .heightIn(min = 52.dp)

    val isEnabled = enabled && !isLoading

    val buttonContent: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = LocalContentColor.current,
                    strokeWidth = 2.dp
                )

                Spacer(modifier = Modifier.width(10.dp))
            } else if (leadingIcon != null) {
                leadingIcon()

                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = if (isLoading) "Memproses..." else text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    when (type) {
        SinagaButtonType.PRIMARY -> {
            Button(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = isEnabled,
                shape = MaterialTheme.shapes.medium
            ) {
                buttonContent()
            }
        }

        SinagaButtonType.SECONDARY -> {
            OutlinedButton(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = isEnabled,
                shape = MaterialTheme.shapes.medium
            ) {
                buttonContent()
            }
        }

        SinagaButtonType.DANGER -> {
            Button(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = isEnabled,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                buttonContent()
            }
        }

        SinagaButtonType.TEXT -> {
            TextButton(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = isEnabled
            ) {
                buttonContent()
            }
        }
    }
}