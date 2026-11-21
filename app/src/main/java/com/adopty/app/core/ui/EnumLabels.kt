package com.adopty.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.adopty.app.R
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.Specie

// Textos en español de los enums del backend, para chips y listas de los formularios.

@Composable
fun HousingType.label(): String = stringResource(
    when (this) {
        HousingType.APARTMENT -> R.string.housing_apartment
        HousingType.HOUSE -> R.string.housing_house
        HousingType.HOUSE_WITH_GARDEN -> R.string.housing_house_with_garden
        HousingType.FARM -> R.string.housing_farm
        HousingType.SHELTER -> R.string.housing_shelter
        HousingType.OTHER -> R.string.housing_other
    },
)

/** Bajo / Medio / Alto: sirve para el nivel de actividad del usuario y el nivel de energía de la mascota. */
@Composable
fun ActivityLevel.label(): String = stringResource(
    when (this) {
        ActivityLevel.LOW -> R.string.activity_low
        ActivityLevel.MEDIUM -> R.string.activity_medium
        ActivityLevel.HIGH -> R.string.activity_high
    },
)

@Composable
fun Specie.label(): String = stringResource(if (this == Specie.DOG) R.string.species_dog else R.string.species_cat)

@Composable
fun Gender.label(): String =
    stringResource(if (this == Gender.MALE) R.string.pet_gender_male else R.string.pet_gender_female)
