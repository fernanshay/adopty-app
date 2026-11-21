package com.adopty.app.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import com.adopty.app.R
import com.adopty.app.core.form.FieldError
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Spacing

/** Textos de [FieldError] (`strings.xml`). */
@Composable
fun FieldError.asText(): String = when (this) {
    FieldError.Required -> stringResource(R.string.field_error_required)
    is FieldError.TooLong -> stringResource(R.string.field_error_too_long, max)
    FieldError.InvalidEmail -> stringResource(R.string.field_error_invalid_email)
    FieldError.InvalidPhone -> stringResource(R.string.field_error_invalid_phone)
    FieldError.PasswordLength -> stringResource(R.string.field_error_password_length)
    FieldError.PasswordMismatch -> stringResource(R.string.field_error_password_mismatch)
    FieldError.EmailTaken -> stringResource(R.string.field_error_email_taken)
    FieldError.InvalidAge -> stringResource(R.string.field_error_invalid_age)
    FieldError.InvalidWeight -> stringResource(R.string.field_error_invalid_weight)
    is FieldError.Server -> message
}

/**
 * Campo de texto de los formularios. [contentType] activa el autocompletado del sistema (correo, contraseña).
 * [maxLines] > 1 lo convierte en un campo de varias líneas (descripciones).
 */
@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    contentType: ContentType? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
    maxLines: Int = 1,
) {
    val help = error ?: supportingText
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .then(if (contentType != null) Modifier.semantics { this.contentType = contentType } else Modifier),
        enabled = enabled,
        label = { Text(label) },
        isError = error != null,
        supportingText = help?.let { { Text(it) } },
        singleLine = maxLines == 1,
        maxLines = maxLines,
        shape = Shapes.item,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
    )
}

/** Tarjeta blanca que agrupa los campos (estilo del prototipo). */
@Composable
fun FormCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = Shapes.card,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Spacing.xs,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) { content() }
    }
}

/** Título de una tarjeta del formulario. */
@Composable
fun FormSectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
}

/** Pregunta con sus opciones debajo (chips, interruptores). */
@Composable
fun FormQuestion(text: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(top = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text(text = text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        content()
    }
}
