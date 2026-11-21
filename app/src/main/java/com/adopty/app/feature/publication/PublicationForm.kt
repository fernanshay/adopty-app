package com.adopty.app.feature.publication

import com.adopty.app.core.form.FieldError
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewPet
import com.adopty.app.domain.model.NewPublication
import com.adopty.app.domain.model.Specie
import kotlinx.serialization.Serializable
import com.adopty.app.domain.model.GeoPoint

/** Campos de texto del formulario que pueden mostrar error. */
enum class PublicationField { TITLE, DETAIL, LOCATION, NAME, BREED, AGE, WEIGHT, DESCRIPTION, HEALTH_CONDITION }

/**
 * Lo que el albergue escribe y elige (spec 10). Es serializable porque se guarda como borrador (PUB_CA10).
 * Edad y peso se guardan como texto mientras se escriben.
 * Las cuatro elecciones son `null` hasta que el usuario elige.
 */
@Serializable
data class PublicationForm(
    val title: String = "",
    val detail: String = "",
    val name: String = "",
    val breed: String = "",
    val age: String = "",
    val weight: String = "",
    val description: String = "",
    val healthCondition: String = "",
    /** Referencia en texto (barrio o distrito) de la publicación. */
    val location: String = "",
    /** Coordenadas obtenidas con "Usar mi ubicación actual" (PUB_CA12); el backend las exige. */
    val point: GeoPoint? = null,
    val specie: Specie? = null,
    val gender: Gender? = null,
    val idealHousing: HousingType? = null,
    val energyLevel: ActivityLevel? = null,
    val vaccinated: Boolean = false,
    val sterilized: Boolean = false,
    val goodWithChildren: Boolean = false,
    val goodWithOtherPets: Boolean = false,
) {
    val hasAllChoices: Boolean
        get() = specie != null && gender != null && idealHousing != null && energyLevel != null

    fun value(field: PublicationField): String = when (field) {
        PublicationField.TITLE -> title
        PublicationField.DETAIL -> detail
        PublicationField.LOCATION -> location
        PublicationField.NAME -> name
        PublicationField.BREED -> breed
        PublicationField.AGE -> age
        PublicationField.WEIGHT -> weight
        PublicationField.DESCRIPTION -> description
        PublicationField.HEALTH_CONDITION -> healthCondition
    }

    /** Lo que se guarda como borrador: sin las coordenadas, que se vuelven a obtener (PUB_CA12). */
    fun forDraft(): PublicationForm = copy(point = null)

    /** Datos limpios para el backend, o `null` si algo falta o es inválido. */
    fun toNewPublicationOrNull(): NewPublication? {
        if (PublicationFormValidator.validate(this).isNotEmpty()) return null
        return NewPublication(
            title = title.trim(),
            detail = detail.trim(),
            location = location.trim(),
            point = point ?: return null,
            pet = NewPet(
                name = name.trim(),
                breed = breed.trim(),
                age = PublicationFormValidator.parseAge(age) ?: return null,
                weight = PublicationFormValidator.parseWeight(weight) ?: return null,
                description = description.trim(),
                vaccinated = vaccinated,
                sterilized = sterilized,
                goodWithChildren = goodWithChildren,
                goodWithOtherPets = goodWithOtherPets,
                healthCondition = healthCondition.trim().ifEmpty { null },
                specie = specie ?: return null,
                gender = gender ?: return null,
                idealHousing = idealHousing ?: return null,
                energyLevel = energyLevel ?: return null,
            ),
        )
    }
}

/** Reglas del formulario con los mismos límites del backend (`PublicationCreationRequestDTO`, `PetRequestDTO`). */
object PublicationFormValidator {

    const val TITLE_MAX = 150
    const val DETAIL_MAX = 500
    const val LOCATION_MAX = 200
    const val NAME_MAX = 120
    const val BREED_MAX = 80
    const val DESCRIPTION_MAX = 500
    const val HEALTH_CONDITION_MAX = 200
    const val AGE_MAX = 50

    private val AGE_REGEX = Regex("""^\d{1,3}$""")
    private val WEIGHT_REGEX = Regex("""^\d+([.,]\d+)?$""")

    /** Errores de los campos de texto. Vacío = todo válido (las cuatro elecciones se revisan aparte). */
    fun validate(form: PublicationForm): Map<PublicationField, FieldError> = buildMap {
        text(form.title, TITLE_MAX)?.let { put(PublicationField.TITLE, it) }
        text(form.detail, DETAIL_MAX)?.let { put(PublicationField.DETAIL, it) }
        text(form.location, LOCATION_MAX)?.let { put(PublicationField.LOCATION, it) }
        text(form.name, NAME_MAX)?.let { put(PublicationField.NAME, it) }
        text(form.breed, BREED_MAX)?.let { put(PublicationField.BREED, it) }
        number(form.age, FieldError.InvalidAge) { parseAge(it) }?.let { put(PublicationField.AGE, it) }
        number(form.weight, FieldError.InvalidWeight) { parseWeight(it) }?.let { put(PublicationField.WEIGHT, it) }
        text(form.description, DESCRIPTION_MAX)?.let { put(PublicationField.DESCRIPTION, it) }
        text(form.healthCondition, HEALTH_CONDITION_MAX, optional = true)?.let { put(PublicationField.HEALTH_CONDITION, it) }
    }

    /** Edad entera de 0 a [AGE_MAX], o `null` si no es válida. */
    fun parseAge(text: String): Int? =
        text.trim().takeIf { AGE_REGEX.matches(it) }?.toIntOrNull()?.takeIf { it in 0..AGE_MAX }

    /** Peso mayor que 0; acepta coma o punto decimal. `null` si no es válido. */
    fun parseWeight(text: String): Double? =
        text.trim().takeIf { WEIGHT_REGEX.matches(it) }?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it > 0 }

    private fun text(value: String, max: Int, optional: Boolean = false): FieldError? = value.trim().let {
        when {
            it.isEmpty() -> if (optional) null else FieldError.Required
            it.length > max -> FieldError.TooLong(max)
            else -> null
        }
    }

    private fun number(value: String, invalid: FieldError, parse: (String) -> Any?): FieldError? = when {
        value.trim().isEmpty() -> FieldError.Required
        parse(value) == null -> invalid
        else -> null
    }
}
