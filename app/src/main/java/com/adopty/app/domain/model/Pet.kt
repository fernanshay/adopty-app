package com.adopty.app.domain.model

/**
 * Mascota en adopción (spec 02). Los campos marcados como "Fake" no existen todavía en el backend
 * (`GET /api/pets/{id}`) y por eso son opcionales: el remoto del S2 los dejará en nulo.
 * Los chips de características ("Esterilizado", "Apto para departamento"…) los arma la UI desde los booleanos.
 */
data class Pet(
    val id: Long,
    val name: String,
    val specie: Specie,
    val breed: String,
    val ageYears: Int,
    val weightKg: Double?,
    val gender: Gender,
    val status: PetStatus,
    val energyLevel: ActivityLevel,
    val description: String,
    val vaccinated: Boolean,
    val sterilized: Boolean,
    val goodWithChildren: Boolean,
    val goodWithOtherPets: Boolean,
    val idealHousing: HousingType?,
    val healthCondition: String?,
    val photoUrls: List<String>,
    /** Fake. */
    val size: PetSize? = null,
    /** Fake. */
    val district: String? = null,
    /** Fake: el albergue no está ligado a la mascota en el backend. */
    val shelter: Shelter? = null,
    /** Fake: no hay favoritos en el backend (P4). */
    val isFavorite: Boolean = false,
)

/** Albergue (S1 del contrato, PENDIENTE): hoy solo existe en el Fake. */
data class Shelter(
    val id: Long,
    val name: String,
    val district: String,
    val verified: Boolean,
    val lat: Double,
    val lng: Double,
)
