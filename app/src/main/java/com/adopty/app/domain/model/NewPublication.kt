package com.adopty.app.domain.model

/** Datos que el albergue llena para publicar una mascota en adopción (PC1, spec 09). */
data class NewPublication(
    val title: String,
    val detail: String,
    /** Referencia en texto (barrio o distrito). */
    val location: String,
    /** Coordenadas obtenidas con "Usar mi ubicación actual": el backend las exige. */
    val point: GeoPoint,
    val pet: NewPet,
)

/** Mascota nueva. Mismos campos y límites que `PetRequestDTO` del backend. */
data class NewPet(
    val name: String,
    val breed: String,
    val age: Int,
    val weight: Double,
    val description: String,
    val vaccinated: Boolean,
    val sterilized: Boolean,
    val goodWithChildren: Boolean,
    val goodWithOtherPets: Boolean,
    val healthCondition: String?,
    val specie: Specie,
    val gender: Gender,
    val idealHousing: HousingType,
    val energyLevel: ActivityLevel,
)
