package com.adopty.app.feature.publication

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.ui.ChoiceChips
import com.adopty.app.core.ui.FormCard
import com.adopty.app.core.ui.FormQuestion
import com.adopty.app.core.ui.FormSectionTitle
import com.adopty.app.core.ui.FormTextField
import com.adopty.app.core.ui.PhotoPickerSection
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.core.ui.asText
import com.adopty.app.core.ui.rememberPhotoPickerLauncher
import com.adopty.app.core.ui.label
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.Specie
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.core.ui.DraftBanner
import com.adopty.app.core.location.rememberLocationPermissionRequester
import com.adopty.app.core.ui.LocationSection

/**
 * Publicar mascota con estado (spec 10). Lanza el Photo Picker, pide confirmar antes de descartar (PUB_CA11)
 * y avisa a la navegación cuando se publica (PUB_CA05).
 */
@Composable
fun CreatePublicationScreen(
    onBack: () -> Unit,
    onPublished: (petId: Long, petName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CreatePublicationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { if (it is PublicationEvent.Published) onPublished(it.petId, it.petName) }
    }

    val openPhotoPicker = rememberPhotoPickerLauncher(state.remainingPhotos) { viewModel.onPhotosPicked(it) }
    val requestLocation = rememberLocationPermissionRequester(
        onGranted = viewModel::onLocationRequested,
        onDenied = viewModel::onLocationPermissionDenied,
    )

    fun requestBack() {
        when {
            state.isSubmitting -> Unit // no se sale a mitad de un envío
            state.hasChanges -> confirmDiscard = true
            else -> onBack()
        }
    }
    BackHandler { requestBack() }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.publication_discard_title)) },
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

    CreatePublicationScreen(
        state = state,
        onFormChange = viewModel::onFormChange,
        onAddPhotos = openPhotoPicker,
        onRemovePhoto = viewModel::onPhotoRemoved,
        onMakePrimary = viewModel::onPhotoMadePrimary,
        onSubmit = viewModel::submit,
        onUseLocation = requestLocation,
        onRestoreDraft = viewModel::restoreDraft,
        onDiscardDraft = viewModel::discardDraft,
        onBack = ::requestBack,
        modifier = modifier,
    )
}

/** Versión sin lógica: dibuja [state] y avisa los eventos. Es la que usan previews y tests. */
@Composable
fun CreatePublicationScreen(
    state: CreatePublicationUiState,
    onFormChange: ((PublicationForm) -> PublicationForm) -> Unit,
    onAddPhotos: () -> Unit,
    onRemovePhoto: (Uri) -> Unit,
    onMakePrimary: (Uri) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onRestoreDraft: () -> Unit = {},
    onDiscardDraft: () -> Unit = {},
    onUseLocation: () -> Unit = {},
) {
    val form = state.form
    val locked = state.isSubmitting

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding(),
    ) {
        Header(onBack = onBack, enabled = !locked)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            state.draftOffer?.let { DraftBanner(onRestore = onRestoreDraft, onDiscard = onDiscardDraft) }

            FormCard {
                FormSectionTitle(stringResource(R.string.photos_title))
                PhotoPickerSection(
                    photos = state.photos,
                    remaining = state.remainingPhotos,
                    onAdd = onAddPhotos,
                    onRemove = onRemovePhoto,
                    onMakePrimary = onMakePrimary,
                    enabled = !locked,
                )
            }

            FormCard {
                FormSectionTitle(stringResource(R.string.publication_section_listing))
                TextField(
                    state, PublicationField.TITLE, stringResource(R.string.publication_field_title), form.title,
                    max = PublicationFormValidator.TITLE_MAX, locked = locked,
                    onChange = { value -> onFormChange { it.copy(title = value) } },
                )
                TextField(
                    state, PublicationField.DETAIL, stringResource(R.string.publication_field_detail), form.detail,
                    max = PublicationFormValidator.DETAIL_MAX, locked = locked, lines = 3,
                    onChange = { value -> onFormChange { it.copy(detail = value) } },
                )
                TextField(
                    state, PublicationField.LOCATION, stringResource(R.string.publication_field_location), form.location,
                    locked = locked, onChange = { value -> onFormChange { it.copy(location = value) } },
                )
                LocationSection(
                    status = state.locationStatus,
                    point = form.point,
                    onUseLocation = onUseLocation,
                    enabled = !locked,
                )
            }

            FormCard {
                FormSectionTitle(stringResource(R.string.publication_section_pet))
                TextField(
                    state, PublicationField.NAME, stringResource(R.string.publication_field_name), form.name,
                    locked = locked, onChange = { value -> onFormChange { it.copy(name = value) } },
                )
                FormQuestion(stringResource(R.string.publication_specie)) {
                    ChoiceChips(
                        options = Specie.entries,
                        selected = form.specie,
                        label = { it.label() },
                        onSelect = { value -> onFormChange { it.copy(specie = value) } },
                        enabled = !locked,
                    )
                }
                FormQuestion(stringResource(R.string.publication_gender)) {
                    ChoiceChips(
                        options = Gender.entries,
                        selected = form.gender,
                        label = { it.label() },
                        onSelect = { value -> onFormChange { it.copy(gender = value) } },
                        enabled = !locked,
                    )
                }
                TextField(
                    state, PublicationField.BREED, stringResource(R.string.publication_field_breed), form.breed,
                    locked = locked, onChange = { value -> onFormChange { it.copy(breed = value) } },
                )
                TextField(
                    state, PublicationField.AGE, stringResource(R.string.publication_field_age), form.age,
                    locked = locked, keyboardType = KeyboardType.Number,
                    hint = stringResource(R.string.publication_age_hint),
                    onChange = { value -> onFormChange { it.copy(age = value) } },
                )
                TextField(
                    state, PublicationField.WEIGHT, stringResource(R.string.publication_field_weight), form.weight,
                    locked = locked, keyboardType = KeyboardType.Decimal,
                    onChange = { value -> onFormChange { it.copy(weight = value) } },
                )
                TextField(
                    state, PublicationField.DESCRIPTION, stringResource(R.string.publication_field_description),
                    form.description, max = PublicationFormValidator.DESCRIPTION_MAX, locked = locked, lines = 4,
                    onChange = { value -> onFormChange { it.copy(description = value) } },
                )
            }

            FormCard {
                FormSectionTitle(stringResource(R.string.publication_section_health))
                ToggleRow(stringResource(R.string.publication_vaccinated), form.vaccinated, !locked) { value ->
                    onFormChange { it.copy(vaccinated = value) }
                }
                ToggleRow(stringResource(R.string.publication_sterilized), form.sterilized, !locked) { value ->
                    onFormChange { it.copy(sterilized = value) }
                }
                ToggleRow(stringResource(R.string.publication_good_with_children), form.goodWithChildren, !locked) { value ->
                    onFormChange { it.copy(goodWithChildren = value) }
                }
                ToggleRow(stringResource(R.string.publication_good_with_other_pets), form.goodWithOtherPets, !locked) { value ->
                    onFormChange { it.copy(goodWithOtherPets = value) }
                }
                TextField(
                    state, PublicationField.HEALTH_CONDITION, stringResource(R.string.publication_field_health),
                    form.healthCondition, max = PublicationFormValidator.HEALTH_CONDITION_MAX, locked = locked,
                    imeAction = ImeAction.Done,
                    onChange = { value -> onFormChange { it.copy(healthCondition = value) } },
                )
            }

            FormCard {
                FormSectionTitle(stringResource(R.string.publication_section_home))
                FormQuestion(stringResource(R.string.publication_housing)) {
                    ChoiceChips(
                        options = HousingType.entries,
                        selected = form.idealHousing,
                        label = { it.label() },
                        onSelect = { value -> onFormChange { it.copy(idealHousing = value) } },
                        enabled = !locked,
                    )
                }
                FormQuestion(stringResource(R.string.publication_energy)) {
                    ChoiceChips(
                        options = ActivityLevel.entries,
                        selected = form.energyLevel,
                        label = { it.label() },
                        onSelect = { value -> onFormChange { it.copy(energyLevel = value) } },
                        enabled = !locked,
                    )
                }
            }
        }

        BottomBar(state = state, onSubmit = onSubmit)
    }
}

@Composable
private fun Header(onBack: () -> Unit, enabled: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        val backLabel = stringResource(R.string.pet_back)
        Icon(
            painter = painterResource(R.drawable.ic_pet_back),
            contentDescription = backLabel,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .size(Sizes.headerButton)
                .clickable(enabled = enabled, onClick = onBack)
                .padding(Spacing.l),
        )
        Column {
            Text(
                text = stringResource(R.string.publication_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.publication_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Campo de texto del formulario con su error (o contador de caracteres, o ayuda). */
@Composable
private fun TextField(
    state: CreatePublicationUiState,
    field: PublicationField,
    label: String,
    value: String,
    onChange: (String) -> Unit,
    locked: Boolean,
    max: Int? = null,
    lines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    hint: String? = null,
) {
    FormTextField(
        value = value,
        onValueChange = onChange,
        label = label,
        error = state.fieldErrors[field]?.asText(),
        supportingText = if (max != null) "${value.length}/$max" else hint,
        enabled = !locked,
        keyboardType = keyboardType,
        imeAction = if (lines > 1) ImeAction.Default else imeAction,
        maxLines = lines,
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun BottomBar(state: CreatePublicationUiState, onSubmit: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = Spacing.xs) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.screen, vertical = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            state.error?.let {
                Text(
                    text = it.asText(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            when (state.phase) {
                PublishPhase.CompressingPhotos -> PhaseText(stringResource(R.string.publication_preparing))
                PublishPhase.Publishing -> PhaseText(stringResource(R.string.publication_publishing))
                PublishPhase.Idle -> Unit
            }
            PrimaryGradientButton(
                text = stringResource(R.string.publication_submit),
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canSubmit || state.isSubmitting,
                loading = state.isSubmitting,
            )
        }
    }
}

@Composable
private fun PhaseText(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PublishError.asText(): String = when (this) {
    PublishError.Network -> stringResource(R.string.publication_error_network)
    PublishError.InvalidPhoto -> stringResource(R.string.photo_error_unreadable)
    PublishError.Forbidden -> stringResource(R.string.publication_error_forbidden)
    PublishError.Generic -> stringResource(R.string.publication_error_generic)
}

// --- Previews de los estados (spec 10) ---

private val previewPhotos = List(3) { Uri.parse("content://preview/foto$it") }

private val previewForm = PublicationForm(
    title = "Canela busca hogar", detail = "Rescatada en Miraflores, muy cariñosa con niños.", name = "Canela",
    breed = "Mestiza", age = "2", weight = "12,5", description = "Juguetona, sociable y muy tranquila en casa.",
    specie = Specie.DOG, gender = Gender.FEMALE, idealHousing = HousingType.HOUSE, energyLevel = ActivityLevel.MEDIUM,
    vaccinated = true, goodWithChildren = true,
)

@Composable
private fun PublicationPreview(state: CreatePublicationUiState) = AdoptyTheme {
    CreatePublicationScreen(
        state, onFormChange = {}, onAddPhotos = {}, onRemovePhoto = {}, onMakePrimary = {}, onSubmit = {}, onBack = {},
    )
}

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun PublicationEmptyPreview() = PublicationPreview(CreatePublicationUiState())

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun PublicationReadyPreview() = PublicationPreview(CreatePublicationUiState(previewForm, previewPhotos))

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun PublicationErrorsPreview() = PublicationPreview(
    CreatePublicationUiState(
        form = previewForm.copy(age = "60", weight = "-2", title = "a".repeat(151)),
        photos = previewPhotos.take(1),
    ),
)

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun PublicationPreparingPreview() =
    PublicationPreview(CreatePublicationUiState(previewForm, previewPhotos, phase = PublishPhase.CompressingPhotos))

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun PublicationPublishingPreview() =
    PublicationPreview(CreatePublicationUiState(previewForm, previewPhotos, phase = PublishPhase.Publishing))

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun PublicationNetworkErrorPreview() =
    PublicationPreview(CreatePublicationUiState(previewForm, previewPhotos, error = PublishError.Network))
