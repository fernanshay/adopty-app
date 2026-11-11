package com.adopty.app.feature.petprofile

import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.Pet
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Chips de características del perfil (spec 02, elemento 5). Se arman desde los booleanos del backend. */
enum class PetTrait { STERILIZED, VACCINATED, APARTMENT_FRIENDLY, GOOD_WITH_CHILDREN, GOOD_WITH_PETS }

val Pet.traits: List<PetTrait>
    get() = buildList {
        if (sterilized) add(PetTrait.STERILIZED)
        if (vaccinated) add(PetTrait.VACCINATED)
        if (idealHousing == HousingType.APARTMENT) add(PetTrait.APARTMENT_FRIENDLY)
        if (goodWithChildren) add(PetTrait.GOOD_WITH_CHILDREN)
        if (goodWithOtherPets) add(PetTrait.GOOD_WITH_PETS)
    }

/** Peso para "Mediana (14 kg)": sin decimales si es entero; separador decimal de es-PE (punto, como en Perú). */
fun formatWeightKg(kg: Double): String =
    DecimalFormat("#.#", DecimalFormatSymbols(Locale.forLanguageTag("es-PE"))).format(kg)
