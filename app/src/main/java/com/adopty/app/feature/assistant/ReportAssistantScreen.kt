package com.adopty.app.feature.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adopty.app.R
import com.adopty.app.core.location.rememberLocationPermissionRequester
import com.adopty.app.core.ui.ChoiceChips
import com.adopty.app.core.ui.FormTextField
import com.adopty.app.core.ui.LocationSection
import com.adopty.app.core.ui.PhotoPickerSection
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.core.ui.rememberPhotoPickerLauncher
import com.adopty.app.domain.model.ReportType
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Spacing

/** Reporte guiado con botones (HU-08, spec 13). */
@Composable
fun ReportAssistantScreen(
    onReview: (ReportPrefill) -> Unit,
    onSkip: () -> Unit,
    viewModel: ReportAssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val openPhotoPicker = rememberPhotoPickerLauncher(state.remainingPhotos) { viewModel.onPhotosPicked(it) }
    val requestLocation = rememberLocationPermissionRequester(
        onGranted = viewModel::onLocationRequested,
        onDenied = viewModel::onLocationPermissionDenied,
    )

    val title = stringResource(
        if (state.type == ReportType.LOST) R.string.assistant_title_lost else R.string.assistant_title_found,
    )
    val aiLines = (state.analysis as? PhotoAnalysis.Done)?.traits?.lines().orEmpty()
    val answers = listOfNotNull(
        state.health?.let { stringResource(R.string.assistant_line_health, stringResource(it.label)) },
        state.collar?.let { stringResource(R.string.assistant_line_collar, stringResource(it.label)) },
        state.time?.let { stringResource(R.string.assistant_line_time, stringResource(it.label)) },
        state.urgency?.let { stringResource(R.string.assistant_line_urgency, stringResource(it.label)) },
    )
    // HU-10: lo reconocido por la IA también precarga el reporte, donde se puede editar.
    val lines = if (aiLines.isEmpty()) answers else answers + stringResource(R.string.assistant_ai_header) + aiLines

    val scroll = rememberScrollState()
    // Cada pregunta nueva queda a la vista.
    LaunchedEffect(state.step, scroll.maxValue) { scroll.animateScrollTo(scroll.maxValue) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(scroll)
            .padding(Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(stringResource(R.string.assistant_title), style = MaterialTheme.typography.headlineSmall)
        TextButton(onClick = onSkip) { Text(stringResource(R.string.assistant_skip)) }

        AssistantStep.entries.filter { it <= state.step }.forEach { step ->
            Bubble(stringResource(step.question), mine = false)
            val current = step == state.step
            when (step) {
                AssistantStep.TYPE -> Choices(current, ReportType.entries, state.type, { it.label }, viewModel::onType)
                AssistantStep.HEALTH -> Choices(current, Health.entries, state.health, { it.label }, viewModel::onHealth)
                AssistantStep.COLLAR -> Choices(current, Collar.entries, state.collar, { it.label }, viewModel::onCollar)
                AssistantStep.TIME -> Choices(current, SeenTime.entries, state.time, { it.label }, viewModel::onTime)
                AssistantStep.URGENCY -> Choices(current, Urgency.entries, state.urgency, { it.label }, viewModel::onUrgency)
                AssistantStep.LOCATION -> if (current) {
                    FormTextField(
                        value = state.place,
                        onValueChange = viewModel::onPlaceChange,
                        label = stringResource(R.string.report_field_location),
                    )
                    LocationSection(status = state.locationStatus, point = state.point, onUseLocation = requestLocation)
                    PrimaryGradientButton(
                        text = stringResource(R.string.assistant_continue),
                        onClick = viewModel::onPlaceConfirmed,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.place.isNotBlank(),
                    )
                } else {
                    Bubble(state.place, mine = true)
                }
                AssistantStep.PHOTO -> {
                    PhotoPickerSection(
                        photos = state.photos,
                        remaining = state.remainingPhotos,
                        onAdd = openPhotoPicker,
                        onRemove = viewModel::onPhotoRemoved,
                        onMakePrimary = {},
                        enabled = current,
                        showPrimary = false,
                    )
                    AnalysisCard(state.analysis)
                    if (current) {
                        PrimaryGradientButton(
                            text = stringResource(R.string.assistant_continue),
                            onClick = viewModel::onPhotosConfirmed,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = state.photos.isNotEmpty(),
                        )
                    }
                }
                AssistantStep.DONE -> {
                    PrimaryGradientButton(
                        text = stringResource(R.string.assistant_review),
                        onClick = { onReview(viewModel.prefill(title, lines)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = viewModel::restart) { Text(stringResource(R.string.assistant_restart)) }
                }
            }
        }
    }
}

/** HU-09: lo que la IA reconoció en la foto, para revisarlo antes de usarlo. */
@Composable
private fun AnalysisCard(analysis: PhotoAnalysis) {
    when (analysis) {
        PhotoAnalysis.None -> Unit
        PhotoAnalysis.Analyzing -> Bubble(stringResource(R.string.assistant_ai_analyzing), mine = false)
        PhotoAnalysis.Failed -> Bubble(stringResource(R.string.assistant_ai_failed), mine = false)
        is PhotoAnalysis.Done -> {
            val lines = analysis.traits.lines()
            val text = if (lines.isEmpty()) {
                stringResource(R.string.assistant_ai_nothing)
            } else {
                (listOf(stringResource(R.string.assistant_ai_header)) + lines +
                    stringResource(R.string.assistant_ai_review)).joinToString("\n")
            }
            Bubble(text, mine = false)
        }
    }
}

@Composable
private fun PhotoTraits.lines(): List<String> = listOfNotNull(
    species?.let { stringResource(R.string.assistant_ai_species, it) },
    age?.let { stringResource(R.string.assistant_ai_age, it) },
    size?.let { stringResource(R.string.assistant_ai_size, it) },
    color?.let { stringResource(R.string.assistant_ai_color, it) },
    health?.let { stringResource(R.string.assistant_ai_health, it) },
    collar?.let { stringResource(R.string.assistant_ai_collar, it) },
)

/** Respuestas rápidas de la pregunta actual, o la respuesta ya dada. */
@Composable
private fun <T> Choices(current: Boolean, options: List<T>, selected: T?, label: (T) -> Int, onSelect: (T) -> Unit) {
    if (current) {
        ChoiceChips(options = options, selected = selected, label = { stringResource(label(it)) }, onSelect = onSelect)
    } else if (selected != null) {
        Bubble(stringResource(label(selected)), mine = true)
    }
}

@Composable
private fun Bubble(text: String, mine: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (mine) colors.onPrimary else colors.onSurface,
            modifier = Modifier
                .background(if (mine) colors.primary else colors.surfaceVariant, Shapes.item)
                .padding(Spacing.l),
        )
    }
}

private val AssistantStep.question: Int
    get() = when (this) {
        AssistantStep.TYPE -> R.string.assistant_q_type
        AssistantStep.HEALTH -> R.string.assistant_q_health
        AssistantStep.COLLAR -> R.string.assistant_q_collar
        AssistantStep.TIME -> R.string.assistant_q_time
        AssistantStep.URGENCY -> R.string.assistant_q_urgency
        AssistantStep.LOCATION -> R.string.assistant_q_location
        AssistantStep.PHOTO -> R.string.assistant_q_photo
        AssistantStep.DONE -> R.string.assistant_q_done
    }

private val ReportType.label: Int
    get() = if (this == ReportType.LOST) R.string.report_type_lost else R.string.report_type_found

private val Health.label: Int
    get() = when (this) {
        Health.FINE -> R.string.assistant_health_fine
        Health.INJURED -> R.string.assistant_health_injured
        Health.SICK -> R.string.assistant_health_sick
        Health.UNKNOWN -> R.string.assistant_unknown
    }

private val Collar.label: Int
    get() = when (this) {
        Collar.YES -> R.string.answer_yes
        Collar.NO -> R.string.answer_no
        Collar.UNKNOWN -> R.string.assistant_unknown
    }

private val SeenTime.label: Int
    get() = when (this) {
        SeenTime.NOW -> R.string.assistant_time_now
        SeenTime.TODAY -> R.string.assistant_time_today
        SeenTime.YESTERDAY -> R.string.assistant_time_yesterday
        SeenTime.EARLIER -> R.string.assistant_time_earlier
    }

private val Urgency.label: Int
    get() = when (this) {
        Urgency.LOW -> R.string.assistant_urgency_low
        Urgency.MEDIUM -> R.string.assistant_urgency_medium
        Urgency.HIGH -> R.string.assistant_urgency_high
    }
