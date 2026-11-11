package com.adopty.app.feature.petprofile

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.adopty.app.R
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.ui.ErrorState
import com.adopty.app.core.ui.LoadingState
import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Compatibility
import com.adopty.app.domain.model.CompatibilityCategory
import com.adopty.app.domain.model.CompatibilityItem
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.Pet
import com.adopty.app.domain.model.PetSize
import com.adopty.app.domain.model.PetStatus
import com.adopty.app.ui.theme.AdoptionBorder
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.AdoptyTheme
import com.adopty.app.ui.theme.Blush
import com.adopty.app.ui.theme.Mist
import com.adopty.app.ui.theme.OnPeach
import com.adopty.app.ui.theme.Peach
import com.adopty.app.ui.theme.Rust
import com.adopty.app.ui.theme.Scrim
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Sizes
import com.adopty.app.ui.theme.Spacing
import com.adopty.app.ui.theme.Taupe
import com.adopty.app.ui.theme.WarmBorder
import kotlinx.coroutines.launch

/** Perfil de mascota conectado a su ViewModel (spec 02, Figma 71:2). */
@Composable
fun PetProfileScreen(
    onBack: () -> Unit,
    onOpenAdoptionTest: () -> Unit,
    viewModel: PetProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PetProfileScreen(
        state = state,
        onBack = onBack,
        onFavoriteClick = viewModel::onFavoriteClick,
        onRetry = viewModel::retry,
        onOpenAdoptionTest = onOpenAdoptionTest,
    )
}

/** Versión sin lógica: dibuja [state] y avisa los eventos. */
@Composable
fun PetProfileScreen(
    state: PetProfileUiState,
    onBack: () -> Unit,
    onFavoriteClick: () -> Unit,
    onRetry: () -> Unit,
    onOpenAdoptionTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loaded = state.pet as? PetContent.Success
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PetTopBar(
                title = loaded?.pet?.name.orEmpty(),
                isFavorite = loaded?.pet?.isFavorite,
                onBack = onBack,
                onFavoriteClick = onFavoriteClick,
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val content = state.pet) {
                PetContent.Loading -> LoadingState()
                is PetContent.Error -> ErrorState(onRetry = onRetry)
                is PetContent.Success -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    PhotoGallery(content.pet)
                    PetInfo(content.pet)
                    CompatibilitySection(
                        content = state.compatibility,
                        petName = content.pet.name,
                        onOpenAdoptionTest = onOpenAdoptionTest,
                        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xl * 2),
                    )
                }
            }
        }
    }
}

// --- Barra superior (71:210) ---

@Composable
private fun PetTopBar(title: String, isFavorite: Boolean?, onBack: () -> Unit, onFavoriteClick: () -> Unit) {
    val divider = WarmBorder.copy(alpha = 0.3f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.95f))
            .drawBehind { drawLine(divider, Offset(0f, size.height), Offset(size.width, size.height), Sizes.hairline.toPx()) }
            .padding(horizontal = Spacing.xl, vertical = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(Sizes.headerButton).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_pet_back),
                contentDescription = stringResource(R.string.pet_back),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )
        if (isFavorite != null) {
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier
                    .size(Sizes.headerButton)
                    .clip(CircleShape)
                    .background(Blush.copy(alpha = 0.5f))
                    .border(Sizes.hairline, WarmBorder.copy(alpha = 0.6f), CircleShape),
            ) {
                Icon(
                    painter = painterResource(if (isFavorite) R.drawable.ic_pet_favorite else R.drawable.ic_post_like_outline),
                    contentDescription = stringResource(if (isFavorite) R.string.pet_favorite_remove else R.string.pet_favorite_add),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            Box(Modifier.size(Sizes.headerButton)) // mantiene el título centrado mientras carga
        }
    }
}

// --- Galería de fotos (71:49) ---

@Composable
private fun PhotoGallery(pet: Pet) {
    val photos = pet.photoUrls
    val pagerState = rememberPagerState { photos.size.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(Shapes.gallery)
            .background(Mist),
    ) {
        if (photos.isEmpty()) {
            Icon(
                painter = painterResource(R.drawable.ic_brand_paw),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(Sizes.stateIcon).align(Alignment.Center),
            )
        } else {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                AsyncImage(
                    model = photos[page],
                    contentDescription = stringResource(R.string.post_photo, pet.name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // Velo para que se lean las insignias sobre la foto.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Scrim.copy(alpha = 0.2f),
                    0.5f to Color.Transparent,
                    1f to Scrim.copy(alpha = 0.6f),
                ),
            ),
        )
        if (pet.shelter?.verified == true) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(Spacing.xl)
                    .clip(Shapes.pill)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                    .padding(horizontal = Spacing.l + Sizes.hairline, vertical = Spacing.s + Sizes.hairline),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                Icon(painterResource(R.drawable.ic_pet_verified), null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(gendered(pet.gender, R.string.pet_verified_female, R.string.pet_verified_male)),
                    style = AdoptyTextStyles.photoBadge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        if (photos.size > 1) {
            PhotoArrow(
                icon = R.drawable.ic_pet_photo_previous,
                description = R.string.pet_photo_previous,
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                modifier = Modifier.align(Alignment.CenterStart).padding(start = Spacing.l),
            )
            PhotoArrow(
                icon = R.drawable.ic_pet_photo_next,
                description = R.string.pet_photo_next,
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = Spacing.l),
            )
            PageIndicator(
                count = photos.size,
                current = pagerState.currentPage,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.xl),
            )
        }
    }
}

@Composable
private fun PhotoArrow(icon: Int, @StringRes description: Int, onClick: () -> Unit, modifier: Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(Sizes.iconButton).background(Scrim.copy(alpha = 0.35f), CircleShape),
    ) {
        Icon(painterResource(icon), stringResource(description), tint = MaterialTheme.colorScheme.surface)
    }
}

@Composable
private fun PageIndicator(count: Int, current: Int, modifier: Modifier) {
    val description = stringResource(R.string.pet_photo_page, current + 1, count)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        repeat(count) { index ->
            val active = index == current
            Box(
                Modifier
                    .size(width = if (active) Sizes.pageDotActive else Sizes.pageDot, height = Sizes.pageDot)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = if (active) 1f else 0.6f), Shapes.pill),
            )
        }
    }
}

// --- Información (71:4) ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PetInfo(pet: Pet) {
    Column(
        modifier = Modifier.padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(pet.name, style = AdoptyTextStyles.petName, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                InfoBadge(
                    icon = if (pet.gender == Gender.FEMALE) R.drawable.ic_pet_female else R.drawable.ic_pet_male,
                    text = stringResource(gendered(pet.gender, R.string.pet_gender_female, R.string.pet_gender_male)),
                    container = Peach.copy(alpha = 0.35f), border = Peach, content = OnPeach,
                )
                InfoBadge(
                    icon = R.drawable.ic_pet_status_adoption,
                    text = stringResource(
                        if (pet.status == PetStatus.AVAILABLE) R.string.pet_status_available
                        else gendered(pet.gender, R.string.pet_status_adopted_female, R.string.pet_status_adopted_male),
                    ),
                    container = AdoptyTheme.colors.adoptionContainer, border = AdoptionBorder,
                    content = AdoptyTheme.colors.onAdoptionContainer,
                )
            }
        }
        Text(text = attributesLine(pet), style = AdoptyTextStyles.petAttributes, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LocationLine(pet)
        FlowRow(
            modifier = Modifier.padding(top = Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            pet.traits.forEach { trait -> TraitChip(trait, pet.gender) }
        }
    }
}

@Composable
private fun InfoBadge(icon: Int, text: String, container: Color, border: Color, content: Color) {
    Row(
        modifier = Modifier
            .clip(Shapes.pill)
            .background(container)
            .border(Sizes.hairline, border, Shapes.pill)
            .padding(horizontal = Spacing.l + Sizes.hairline, vertical = Spacing.xs + Sizes.hairline),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(painterResource(icon), null, tint = content)
        Text(text, style = MaterialTheme.typography.titleSmall, color = content)
    }
}

/** "Mestiza (Golden Retriever mix) • 2 años • Mediana (14 kg) • Energía moderada" */
@Composable
private fun attributesLine(pet: Pet) = buildAnnotatedString {
    val parts = buildList {
        add(pet.breed)
        add(
            if (pet.ageYears < 1) stringResource(R.string.pet_age_under_one_year)
            else pluralStringResource(R.plurals.pet_age_years, pet.ageYears, pet.ageYears),
        )
        val weight = pet.weightKg?.let(::formatWeightKg)
        val size = pet.size?.let { stringResource(sizeRes(it, pet.gender)) }
        when {
            size != null && weight != null -> add(stringResource(R.string.pet_size_with_weight, size, weight))
            size != null -> add(size)
            weight != null -> add(stringResource(R.string.pet_weight, weight))
        }
        add(stringResource(energyRes(pet.energyLevel)))
    }
    val separator = stringResource(R.string.pet_separator)
    parts.forEachIndexed { index, part ->
        if (index > 0) withStyle(SpanStyle(color = Taupe)) { append(separator) }
        append(part)
    }
}

@Composable
private fun LocationLine(pet: Pet) {
    val district = pet.district ?: pet.shelter?.district ?: return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Icon(painterResource(R.drawable.ic_pet_location), null, tint = MaterialTheme.colorScheme.primary)
        Text(district, style = MaterialTheme.typography.labelLarge, color = Rust)
        pet.shelter?.let { shelter ->
            Text(stringResource(R.string.pet_separator).trim(), style = MaterialTheme.typography.labelLarge, color = Taupe)
            Text(shelter.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TraitChip(trait: PetTrait, gender: Gender) {
    val (icon, text) = when (trait) {
        PetTrait.STERILIZED -> R.drawable.ic_pet_trait_sterilized to
            gendered(gender, R.string.pet_trait_sterilized_female, R.string.pet_trait_sterilized_male)
        PetTrait.VACCINATED -> R.drawable.ic_pet_trait_vaccinated to R.string.pet_trait_vaccinated
        PetTrait.APARTMENT_FRIENDLY -> R.drawable.ic_pet_trait_apartment to
            gendered(gender, R.string.pet_trait_apartment_female, R.string.pet_trait_apartment_male)
        PetTrait.GOOD_WITH_CHILDREN -> R.drawable.ic_pet_trait_children to R.string.pet_trait_children
        PetTrait.GOOD_WITH_PETS -> R.drawable.ic_compat_family to R.string.pet_trait_pets
    }
    Row(
        modifier = Modifier
            .clip(Shapes.pill)
            .background(MaterialTheme.colorScheme.surface)
            .border(Sizes.hairline, Mist, Shapes.pill)
            .padding(horizontal = Spacing.l + Sizes.hairline, vertical = Spacing.s + Sizes.hairline),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(text), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

// --- Compatibilidad (71:68) ---

@Composable
private fun CompatibilitySection(
    content: CompatibilityContent,
    petName: String,
    onOpenAdoptionTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(Shapes.panel)
            .background(Peach.copy(alpha = 0.25f))
            .border(Sizes.hairline, WarmBorder.copy(alpha = 0.6f), Shapes.panel)
            .padding(Spacing.xl + Sizes.hairline),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        when (content) {
            CompatibilityContent.Loading -> Box(Modifier.fillMaxWidth().padding(Spacing.l), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            is CompatibilityContent.Success -> CompatibilityDetail(content.compatibility)
            CompatibilityContent.TestRequired -> {
                // PET_CA02: invitación al test de adopción.
                Text(stringResource(R.string.compat_test_title), style = AdoptyTextStyles.cardTitle, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    stringResource(R.string.compat_test_body, petName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onOpenAdoptionTest) {
                    Text(stringResource(R.string.compat_test_button), style = MaterialTheme.typography.titleSmall)
                }
            }
            CompatibilityContent.Error -> Text(
                stringResource(R.string.compat_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** PET_CA03: puntajes tal como vienen de la API. */
@Composable
private fun CompatibilityDetail(compatibility: Compatibility) {
    val divider = WarmBorder.copy(alpha = 0.4f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(divider, Offset(0f, size.height), Offset(size.width, size.height), Sizes.hairline.toPx()) }
            .padding(bottom = Spacing.l + Sizes.hairline),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Box(
            Modifier.size(Sizes.scoreCircle).background(MaterialTheme.colorScheme.secondary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.compat_score, compatibility.score),
                style = AdoptyTextStyles.cardTitle,
                color = MaterialTheme.colorScheme.onSecondary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text(
                    stringResource(R.string.post_compatibility, compatibility.score),
                    style = AdoptyTextStyles.cardTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(painterResource(R.drawable.ic_pet_sparkle), null, tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                stringResource(R.string.compat_summary, compatibility.summary, compatibility.score, compatibility.maxScore),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        compatibility.items.forEach { CompatibilityRow(it) }
    }
    val topDivider = WarmBorder.copy(alpha = 0.3f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(topDivider, Offset.Zero, Offset(size.width, 0f), Sizes.hairline.toPx()) }
            .padding(top = Spacing.m + Sizes.hairline),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Icon(painterResource(R.drawable.ic_pet_info), null, tint = MaterialTheme.colorScheme.primary)
        Text(
            stringResource(R.string.compat_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CompatibilityRow(item: CompatibilityItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.item)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            .border(Sizes.hairline, WarmBorder.copy(alpha = 0.4f), Shapes.item)
            .padding(Spacing.l + Sizes.hairline),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(Spacing.xxl), contentAlignment = Alignment.CenterStart) {
                Icon(painterResource(categoryIcon(item.category)), null, tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                item.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.compat_points, item.points, item.max),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            item.detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.xxl),
        )
    }
}

private fun categoryIcon(category: CompatibilityCategory) = when (category) {
    CompatibilityCategory.HOUSING -> R.drawable.ic_compat_housing
    CompatibilityCategory.FAMILY -> R.drawable.ic_compat_family
    CompatibilityCategory.TIME -> R.drawable.ic_compat_time
    CompatibilityCategory.PREFERENCES -> R.drawable.ic_compat_preferences
}

// --- Textos según el sexo de la mascota ---

@StringRes
private fun gendered(gender: Gender, @StringRes female: Int, @StringRes male: Int) =
    if (gender == Gender.FEMALE) female else male

@StringRes
private fun sizeRes(size: PetSize, gender: Gender) = when (size) {
    PetSize.SMALL -> gendered(gender, R.string.pet_size_small_female, R.string.pet_size_small_male)
    PetSize.MEDIUM -> gendered(gender, R.string.pet_size_medium_female, R.string.pet_size_medium_male)
    PetSize.LARGE -> R.string.pet_size_large
}

@StringRes
private fun energyRes(level: ActivityLevel) = when (level) {
    ActivityLevel.LOW -> R.string.pet_energy_low
    ActivityLevel.MEDIUM -> R.string.pet_energy_medium
    ActivityLevel.HIGH -> R.string.pet_energy_high
}

// --- Previews ---

@Composable
private fun PetProfilePreview(state: PetProfileUiState) {
    AdoptyTheme {
        PetProfileScreen(state = state, onBack = {}, onFavoriteClick = {}, onRetry = {}, onOpenAdoptionTest = {})
    }
}

private val previewPet = FakeData.pets.first { it.id == FakeData.CANELA_ID }

@Preview(showBackground = true, widthDp = 390, heightDp = 1400, name = "Éxito")
@Composable
private fun PetProfileSuccessPreview() = PetProfilePreview(
    PetProfileUiState(
        pet = PetContent.Success(previewPet),
        compatibility = CompatibilityContent.Success(FakeData.compatibility.getValue(FakeData.CANELA_ID)),
    ),
)

@Preview(showBackground = true, widthDp = 390, heightDp = 1000, name = "Sin test (409)")
@Composable
private fun PetProfileTestRequiredPreview() = PetProfilePreview(
    PetProfileUiState(pet = PetContent.Success(previewPet), compatibility = CompatibilityContent.TestRequired),
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Cargando")
@Composable
private fun PetProfileLoadingPreview() = PetProfilePreview(PetProfileUiState())

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Error")
@Composable
private fun PetProfileErrorPreview() = PetProfilePreview(PetProfileUiState(pet = PetContent.Error(ApiError.Network)))
