package com.adopty.app.feature.report

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.ui.ChoiceChips
import com.adopty.app.core.ui.FormCard
import com.adopty.app.core.ui.FormSectionTitle
import com.adopty.app.core.ui.FormTextField
import com.adopty.app.core.ui.PhotoPickerSection
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.core.ui.asText
import com.adopty.app.core.ui.rememberPhotoPickerLauncher
import com.adopty.app.domain.model.ReportType
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.core.ui.DraftBanner
import com.adopty.app.core.location.rememberLocationPermissionRequester
import com.adopty.app.core.ui.LocationSection

/**
 * Reportar animal con estado (spec 06). Lanza el Photo Picker, pide confirmar antes de descartar (REP_CA10) y avisa
 * a la navegación cuando termina (REP_CA06 y REP_CA08).
 */
@Composable
fun CreateReportScreen(
    onBack: () -> Unit,
    onFinished: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CreateReportViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) { viewModel.events.collect { onFinished(it) } }

    val openPhotoPicker = rememberPhotoPickerLauncher(state.remainingPhotos) { viewModel.onPhotosPicked(it) }
    val requestLocation = rememberLocationPermissionRequester(
        onGranted = viewModel::onLocationRequested,
        onDenied = viewModel::onLocationPermissionDenied,
    )

    fun requestBack() {
        when {
            state.isSubmitting -> Unit // no se sale a mitad de un envío
            state.phase is ReportPhase.PhotosPending -> viewModel.dismissPendingPhotos() // el reporte ya existe
            state.hasChanges -> confirmDiscard = true
            else -> onBack()
        }
    }
    BackHandler { requestBack() }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.report_discard_title)) },
            text = { Text(stringResource(R.string.publication_discard_message)) },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; viewModel.discardDraft(); onBack() }) {
                    Text(stringResource(R.string.publication_discard_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) {
                    Text(stringResource(R.string.publication_discard_cancel))
                }
            },
        )
    }

    CreateReportScreen(
        state = state,
        onFormChange = viewModel::onFormChange,
        onAddPhotos = openPhotoPicker,
        onRemovePhoto = viewModel::onPhotoRemoved,
        onSubmit = viewModel::submit,
        onRetryPhotos = viewModel::retryPendingPhotos,
        onDismissPending = viewModel::dismissPendingPhotos,
        onUseLocation = requestLocation,
        onRestoreDraft = viewModel::restoreDraft,
        onDiscardDraft = viewModel::discardDraft,
        onBack = ::requestBack,
        modifier = modifier,
    )
}

/** Versión sin lógica: dibuja [state] y avisa los eventos. Es la que usan previews y tests. */
@Composable
fun CreateReportScreen(
    state: CreateReportUiState,
    onFormChange: ((ReportForm) -> ReportForm) -> Unit,
    onAddPhotos: () -> Unit,
    onRemovePhoto: (Uri) -> Unit,
    onSubmit: () -> Unit,
    onRetryPhotos: () -> Unit,
    onDismissPending: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onRestoreDraft: () -> Unit = {},
    onDiscardDraft: () -> Unit = {},
    onUseLocation: () -> Unit = {},
) {
    val form = state.form
    val locked = state.isLocked

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding(),
    ) {
        Header(onBack = onBack, enabled = !state.isSubmitting)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            state.draftOffer?.let { DraftBanner(onRestore = onRestoreDraft, onDiscard = onDiscardDraft) }

            FormCard {
                FormSectionTitle(stringResource(R.string.report_section_type))
                ChoiceChips(
                    options = ReportType.entries,
                    selected = form.type,
                    label = { it.label() },
                    onSelect = { value -> onFormChange { it.copy(type = value) } },
                    enabled = !locked,
                )
            }

            FormCard {
                FormSectionTitle(stringResource(R.string.photos_title))
                PhotoPickerSection(
                    photos = state.photos,
                    remaining = state.remainingPhotos,
                    onAdd = onAddPhotos,
                    onRemove = onRemovePhoto,
                    onMakePrimary = {},
                    enabled = !locked,
                    showPrimary = false, // los reportes no tienen foto principal
                )
            }

            FormCard {
                FormSectionTitle(stringResource(R.string.report_section_details))
                TextField(
                    state, ReportField.TITLE, stringResource(R.string.report_field_title), form.title,
                    max = ReportFormValidator.TITLE_MAX, locked = locked,
                    onChange = { value -> onFormChange { it.copy(title = value) } },
                )
                TextField(
                    state, ReportField.DESCRIPTION, stringResource(R.string.report_field_description), form.description,
                    max = ReportFormValidator.DESCRIPTION_MAX, locked = locked, lines = 4,
                    hint = stringResource(R.string.report_description_hint),
                    onChange = { value -> onFormChange { it.copy(description = value) } },
                )
                TextField(
                    state, ReportField.LOCATION, stringResource(R.string.report_field_location), form.location,
                    locked = locked, hint = stringResource(R.string.report_location_hint), imeAction = ImeAction.Done,
                    onChange = { value -> onFormChange { it.copy(location = value) } },
                )
                LocationSection(
                    status = state.locationStatus,
                    point = form.point,
                    onUseLocation = onUseLocation,
                    enabled = !locked,
                )
            }
        }

        BottomBar(
            state = state,
            onSubmit = onSubmit,
            onRetryPhotos = onRetryPhotos,
            onDismissPending = onDismissPending,
        )
    }
}

@Composable
private fun ReportType.label(): String =
    stringResource(if (this == ReportType.LOST) R.string.report_type_lost else R.string.report_type_found)

@Composable
private fun Header(onBack: () -> Unit, enabled: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_pet_back),
            contentDescription = stringResource(R.string.pet_back),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .size(Sizes.headerButton)
                .clickable(enabled = enabled, onClick = onBack)
                .padding(Spacing.l),
        )
        Column {
            Text(
                text = stringResource(R.string.report_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.report_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Campo de texto del formulario con su error (o contador de caracteres, o ayuda). */
@Composable
private fun TextField(
    state: CreateReportUiState,
    field: ReportField,
    label: String,
    value: String,
    onChange: (String) -> Unit,
    locked: Boolean,
    max: Int? = null,
    lines: Int = 1,
    hint: String? = null,
    imeAction: ImeAction = ImeAction.Next,
) {
    FormTextField(
        value = value,
        onValueChange = onChange,
        label = label,
        error = state.fieldErrors[field]?.asText(),
        supportingText = listOfNotNull(hint, max?.let { "${value.length}/$it" }).joinToString(" · ").ifEmpty { null },
        enabled = !locked,
        imeAction = if (lines > 1) ImeAction.Default else imeAction,
        maxLines = lines,
    )
}

@Composable
private fun BottomBar(
    state: CreateReportUiState,
    onSubmit: () -> Unit,
    onRetryPhotos: () -> Unit,
    onDismissPending: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = Spacing.xs) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.screen, vertical = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val phase = state.phase
            if (phase is ReportPhase.PhotosPending) {
                // REP_CA08: el reporte ya existe; se ofrece reintentar solo las fotos que fallaron.
                Text(
                    text = pluralStringResource(R.plurals.report_pending_photos, phase.failed, phase.failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                PrimaryGradientButton(
                    text = stringResource(R.string.report_retry_photos),
                    onClick = onRetryPhotos,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onDismissPending) {
                    Text(stringResource(R.string.report_not_now), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                state.error?.let {
                    Text(
                        text = it.asText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                phase.progressText()?.let {
                    Text(text = it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                PrimaryGradientButton(
                    text = stringResource(R.string.report_submit),
                    onClick = onSubmit,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.canSubmit || state.isSubmitting,
                    loading = state.isSubmitting,
                )
            }
        }
    }
}

/** "Preparando fotos…" → "Publicando reporte…" → "Subiendo foto 2 de 3…". */
@Composable
private fun ReportPhase.progressText(): String? = when (this) {
    ReportPhase.CompressingPhotos -> stringResource(R.string.report_preparing)
    ReportPhase.CreatingReport -> stringResource(R.string.report_creating)
    is ReportPhase.UploadingPhotos -> stringResource(R.string.report_uploading, current, total)
    ReportPhase.Idle, is ReportPhase.PhotosPending -> null
}

@Composable
private fun ReportError.asText(): String = when (this) {
    ReportError.Network -> stringResource(R.string.publication_error_network)
    ReportError.InvalidPhoto -> stringResource(R.string.photo_error_unreadable)
    ReportError.Forbidden -> stringResource(R.string.report_error_forbidden)
    ReportError.Generic -> stringResource(R.string.publication_error_generic)
}

// --- Previews de los estados (spec 06) ---

private val previewPhotos = List(3) { Uri.parse("content://preview/foto$it") }

private val previewForm = ReportForm(
    type = ReportType.LOST, title = "Perro perdido en Miraflores",
    description = "Labrador dorado con collar rojo, responde al nombre de Rocky.", location = "Parque Kennedy, Miraflores",
)

@Composable
private fun ReportPreview(state: CreateReportUiState) = AdoptyTheme {
    CreateReportScreen(
        state, onFormChange = {}, onAddPhotos = {}, onRemovePhoto = {}, onSubmit = {}, onRetryPhotos = {},
        onDismissPending = {}, onBack = {},
    )
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun ReportEmptyPreview() = ReportPreview(CreateReportUiState())

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun ReportReadyPreview() = ReportPreview(CreateReportUiState(previewForm, previewPhotos))

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun ReportErrorsPreview() = ReportPreview(
    CreateReportUiState(previewForm.copy(title = "a".repeat(151), location = "a".repeat(201)), previewPhotos.take(1)),
)

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun ReportUploadingPreview() = ReportPreview(
    CreateReportUiState(previewForm, previewPhotos, phase = ReportPhase.UploadingPhotos(current = 2, total = 3)),
)

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun ReportPhotosPendingPreview() =
    ReportPreview(CreateReportUiState(previewForm, previewPhotos, phase = ReportPhase.PhotosPending(failed = 2)))

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun ReportNetworkErrorPreview() =
    ReportPreview(CreateReportUiState(previewForm, previewPhotos, error = ReportError.Network))
