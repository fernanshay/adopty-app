package com.adopty.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import com.adopty.app.R
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing

/** Textos de [FieldError] (`strings.xml`). */
@Composable
internal fun FieldError.asText(): String = when (this) {
    FieldError.Required -> stringResource(R.string.field_error_required)
    is FieldError.TooLong -> stringResource(R.string.field_error_too_long, max)
    FieldError.InvalidEmail -> stringResource(R.string.field_error_invalid_email)
    FieldError.InvalidPhone -> stringResource(R.string.field_error_invalid_phone)
    FieldError.PasswordLength -> stringResource(R.string.field_error_password_length)
    FieldError.PasswordMismatch -> stringResource(R.string.field_error_password_mismatch)
    FieldError.EmailTaken -> stringResource(R.string.field_error_email_taken)
    is FieldError.Server -> message
}

/** Campo de texto del acceso. [contentType] activa el autocompletado del sistema (correo, contraseña). */
@Composable
internal fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    contentType: ContentType? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .then(if (contentType != null) Modifier.semantics { this.contentType = contentType } else Modifier),
        enabled = enabled,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        shape = Shapes.item,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
    )
}

/** Contraseña con "Mostrar / Ocultar". */
@Composable
internal fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    contentType: ContentType = ContentType.Password,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    AuthTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        error = error,
        enabled = enabled,
        keyboardType = KeyboardType.Password,
        imeAction = imeAction,
        keyboardActions = keyboardActions,
        contentType = contentType,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) {
                Text(stringResource(if (visible) R.string.auth_hide_password else R.string.auth_show_password))
            }
        },
    )
}

/** Logo de Adopty con título y subtítulo, arriba del Login y del Registro. */
@Composable
internal fun BrandHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Box(
            modifier = Modifier
                .size(Sizes.authLogo)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_brand_paw),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Tarjeta blanca que agrupa los campos (estilo del prototipo). */
@Composable
internal fun AuthCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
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

/** Aviso sobre el formulario: verde (éxito) o ámbar (atención), con los colores del tema. */
@Composable
internal fun AuthNotice(text: String, success: Boolean, modifier: Modifier = Modifier) {
    val container = if (success) AdoptyTheme.colors.adoptionContainer else AdoptyTheme.colors.reportContainer
    val content = if (success) AdoptyTheme.colors.onAdoptionContainer else AdoptyTheme.colors.onReportContainer
    Surface(modifier = modifier.fillMaxWidth(), shape = Shapes.item, color = container) {
        Text(
            text = text,
            modifier = Modifier.padding(Spacing.l),
            style = MaterialTheme.typography.bodyMedium,
            color = content,
        )
    }
}

/** Mensaje de error debajo del botón principal. */
@Composable
internal fun AuthErrorText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
}
