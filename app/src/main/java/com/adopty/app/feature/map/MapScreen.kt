package com.adopty.app.feature.map

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.adopty.app.R
import com.adopty.app.core.location.rememberLocationPermissionRequester
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.ui.FilterChipItem
import com.adopty.app.core.ui.FilterChipRow
import com.adopty.app.core.ui.PrimaryGradientButton
import com.adopty.app.domain.model.GeoPoint
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.MapAdoptionMarker
import com.adopty.app.ui.theme.MapFoundMarker
import com.adopty.app.ui.theme.MapLand
import com.adopty.app.ui.theme.MapLostMarker
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing

/** Mapa comunitario conectado a su ViewModel (HU-12, spec 03, Figma 71:243). */
@Composable
fun MapScreen(
    onOpenPet: (petId: Long) -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val requestLocation = rememberLocationPermissionRequester(
        onGranted = viewModel::onPermissionGranted,
        onDenied = viewModel::onPermissionDenied,
    )
    // Cada vez que se entra a la pestaña se vuelven a pedir los casos.
    LaunchedEffect(viewModel) { viewModel.onScreenShown() }
    // MAP_CA01: el permiso se pide solo la primera vez.
    LaunchedEffect(state.askLocationPermission) {
        if (state.askLocationPermission) {
            viewModel.onPermissionAsked()
            requestLocation()
        }
    }

    MapContent(
        state = state,
        onFilterSelected = viewModel::onFilterSelected,
        onRetry = viewModel::loadCases,
        onRetryPet = viewModel::retryPetPreview,
        onRetryMap = viewModel::retryMap,
        onOpenPet = onOpenPet,
        onMyLocation = requestLocation,
        map = { modifier ->
            key(state.mapAttempt) {
                MapLibreCanvas(
                    cases = state.visibleCases,
                    selectedKey = state.preview?.case?.key,
                    userLocation = state.userLocation,
                    camera = state.camera,
                    onMarkerClick = viewModel::onMarkerClick,
                    onMapClick = viewModel::onMapClick,
                    onLoadFailed = viewModel::onMapLoadFailed,
                    modifier = modifier,
                )
            }
        },
    )
}

/** Versión sin lógica. [map] es el dibujo del mapa: así previews y tests no necesitan motor gráfico ni red. */
@Composable
fun MapContent(
    state: MapUiState,
    onFilterSelected: (MapCaseFilter) -> Unit,
    onRetry: () -> Unit,
    onRetryPet: () -> Unit,
    onRetryMap: () -> Unit,
    onOpenPet: (petId: Long) -> Unit,
    onMyLocation: () -> Unit,
    modifier: Modifier = Modifier,
    map: @Composable (Modifier) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        map(Modifier.fillMaxSize())

        Column(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            TitleCard(count = state.visibleCases.size)
            FilterChipRow(
                items = filterChips(total = state.cases.size),
                selectedIndex = MapCaseFilter.entries.indexOf(state.filter),
                onSelect = { index -> onFilterSelected(MapCaseFilter.entries[index]) },
            )
            Notices(state, onRetry, onRetryMap)
        }

        // Atribución y botón van encima de la tarjeta, en la misma columna: nunca quedan tapados (MAP_CA11).
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Attribution(Modifier.weight(1f, fill = false))
                SmallFloatingActionButton(
                    onClick = onMyLocation,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = Spacing.m),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_map_my_location),
                        contentDescription = stringResource(R.string.map_my_location),
                    )
                }
            }
            state.preview?.let { preview ->
                PreviewCard(preview, state.previewDistance, onRetryPet, onOpenPet)
            }
        }
    }
}

@Composable
private fun TitleCard(count: Int) {
    Surface(shape = Shapes.pill, shadowElevation = Spacing.xs, modifier = Modifier.padding(horizontal = Spacing.xl)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.l),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.map_title), style = MaterialTheme.typography.titleSmall)
            Text(
                text = pluralStringResource(R.plurals.map_case_count, count, count),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun filterChips(total: Int): List<FilterChipItem> = MapCaseFilter.entries.map { filter ->
    when (filter) {
        MapCaseFilter.ALL -> FilterChipItem(stringResource(R.string.map_filter_all, total), R.drawable.ic_chip_all)
        MapCaseFilter.ADOPTION ->
            FilterChipItem(stringResource(R.string.map_filter_adoption), R.drawable.ic_chip_adoption)
        MapCaseFilter.LOST -> FilterChipItem(stringResource(R.string.map_filter_lost), R.drawable.ic_chip_lost)
        MapCaseFilter.FOUND -> FilterChipItem(stringResource(R.string.map_filter_found), R.drawable.ic_chip_rescued)
    }
}

/** MAP_CA01, CA07, CA08 y CA12: avisos sobre el mapa, que sigue usable. */
@Composable
private fun Notices(state: MapUiState, onRetry: () -> Unit, onRetryMap: () -> Unit) {
    val retry = stringResource(R.string.map_retry)
    if (state.mapFailed) {
        Notice(stringResource(R.string.map_tiles_error), action = retry, onAction = onRetryMap)
    }
    when (val load = state.load) {
        MapLoad.Loading -> Notice(stringResource(R.string.map_loading), loading = true)
        is MapLoad.Failed -> Notice(stringResource(R.string.map_error), action = retry, onAction = onRetry)
        is MapLoad.Ready -> {
            if (load.partial) Notice(stringResource(R.string.map_partial), action = retry, onAction = onRetry)
            if (state.visibleCases.isEmpty()) {
                val message = if (state.filter == MapCaseFilter.ALL) R.string.map_empty else R.string.map_empty_filter
                Notice(stringResource(message))
            }
        }
    }
    when (state.locationNotice) {
        MapLocationNotice.PermissionDenied -> {
            val context = LocalContext.current
            Notice(
                message = stringResource(R.string.map_permission_denied),
                action = stringResource(R.string.map_open_settings),
                onAction = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            )
        }
        MapLocationNotice.Unavailable -> Notice(stringResource(R.string.map_location_unavailable))
        null -> Unit
    }
}

@Composable
private fun Notice(message: String, loading: Boolean = false, action: String? = null, onAction: () -> Unit = {}) {
    Surface(
        shape = Shapes.panel,
        shadowElevation = Spacing.xxs,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(Sizes.icon), strokeWidth = Spacing.xxs)
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (action != null) {
                TextButton(onClick = onAction) { Text(action, style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

/** MAP_CA11: atribución obligatoria de los datos y del estilo del mapa. */
@Composable
private fun Attribution(modifier: Modifier = Modifier) {
    Surface(shape = Shapes.tag, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), modifier = modifier) {
        Text(
            text = stringResource(R.string.map_attribution),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xxs),
        )
    }
}

/** MAP_CA04, CA05, CA09 y CA10. */
@Composable
private fun PreviewCard(
    preview: MapPreview,
    distance: MapDistance?,
    onRetryPet: () -> Unit,
    onOpenPet: (petId: Long) -> Unit,
) {
    val case = preview.case
    val pet = (preview.detail as? MapPreviewDetail.Pet)?.pet
    Surface(shape = Shapes.card, shadowElevation = Spacing.s, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.cardPadding), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            when (preview.detail) {
                MapPreviewDetail.LoadingPet -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                MapPreviewDetail.PetFailed -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.map_pet_error), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onRetryPet) { Text(stringResource(R.string.map_retry)) }
                }
                MapPreviewDetail.Report, is MapPreviewDetail.Pet -> Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                ) {
                    val name = pet?.name ?: case.title
                    CasePhoto(url = if (pet != null) pet.photoUrl else case.photoUrl, name = name)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        TypeLabel(case.type)
                        pet?.let { PetFacts(it) }
                        PlaceAndDistance(case.place, distance)
                        if (case.type != MapCaseType.ADOPTION && case.description != null) {
                            Text(
                                text = case.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            // La ficha tiene su propio "Reintentar": se puede abrir aunque la vista previa haya fallado.
            if (case.type == MapCaseType.ADOPTION) {
                PrimaryGradientButton(
                    text = stringResource(R.string.map_view_pet),
                    onClick = { onOpenPet(case.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun CasePhoto(url: String?, name: String) {
    val shape = Modifier.size(Sizes.photoThumb).clip(Shapes.panel).background(MaterialTheme.colorScheme.surfaceVariant)
    Box(modifier = shape, contentAlignment = Alignment.Center) {
        // La huella queda debajo: se ve si no hay foto o no carga.
        Icon(
            painter = painterResource(R.drawable.ic_brand_paw),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Sizes.stateIcon),
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = stringResource(R.string.map_photo_description, name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun TypeLabel(type: MapCaseType) {
    val (color: Color, label: Int) = when (type) {
        MapCaseType.ADOPTION -> MapAdoptionMarker to R.string.map_type_adoption
        MapCaseType.LOST -> MapLostMarker to R.string.map_type_lost
        MapCaseType.FOUND -> MapFoundMarker to R.string.map_type_found
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Box(Modifier.size(Sizes.statusDot).background(color, Shapes.pill))
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PetFacts(pet: MapPetPreview) {
    val weight = pet.weightKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }
    val text = if (weight != null && pet.breed.isNotBlank()) {
        stringResource(R.string.map_pet_breed_weight, pet.breed, weight)
    } else {
        pet.breed
    }
    if (text.isNotBlank()) Text(text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun PlaceAndDistance(place: String?, distance: MapDistance?) {
    val distanceText = when (distance) {
        is MapDistance.Meters -> stringResource(R.string.map_distance_meters, distance.value)
        is MapDistance.Kilometers -> stringResource(R.string.map_distance_km, distance.value)
        null -> null
    }
    if (place == null && distanceText == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        if (place != null) {
            Text(
                text = place,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        if (distanceText != null) {
            Text(distanceText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- Previews de los 4 estados (DoD). El mapa se reemplaza por un fondo plano. ---

private val previewCase = MapCase(
    id = 2,
    type = MapCaseType.LOST,
    point = GeoPoint(-12.14, -77.01),
    title = "Perro perdido en Surco",
    place = "Parque de Surco",
    description = "Collar rojo, responde a su nombre.",
    photoUrl = null,
)

@Composable
private fun MapPreviewSample(state: MapUiState) = AdoptyTheme {
    MapContent(
        state = state,
        onFilterSelected = {}, onRetry = {}, onRetryPet = {}, onRetryMap = {}, onOpenPet = {}, onMyLocation = {},
        map = { Box(it.background(MapLand)) },
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 700, name = "Éxito")
@Composable
private fun MapSuccessPreview() = MapPreviewSample(
    MapUiState(
        cases = listOf(previewCase),
        load = MapLoad.Ready(partial = false),
        userLocation = LIMA_CENTER,
        preview = MapPreview(previewCase, MapPreviewDetail.Report),
    ),
)

@Preview(showBackground = true, widthDp = 390, heightDp = 700, name = "Cargando")
@Composable
private fun MapLoadingPreview() = MapPreviewSample(MapUiState())

@Preview(showBackground = true, widthDp = 390, heightDp = 700, name = "Vacío")
@Composable
private fun MapEmptyPreview() = MapPreviewSample(
    MapUiState(load = MapLoad.Ready(partial = false), locationNotice = MapLocationNotice.PermissionDenied),
)

@Preview(showBackground = true, widthDp = 390, heightDp = 700, name = "Error")
@Composable
private fun MapErrorPreview() = MapPreviewSample(MapUiState(load = MapLoad.Failed(ApiError.Network)))
