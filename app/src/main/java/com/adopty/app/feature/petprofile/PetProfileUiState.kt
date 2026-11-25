package com.adopty.app.feature.petprofile

import com.adopty.app.core.network.ApiError
import com.adopty.app.domain.model.Compatibility
import com.adopty.app.domain.model.Pet
import com.adopty.app.domain.model.PetStatus

/**
 * Estado del perfil de mascota (spec 02). La ficha (P1), la compatibilidad (P2) y las similares (P3)
 * se cargan por separado: cada parte tiene su propio estado.
 */
data class PetProfileUiState(
    val pet: PetContent = PetContent.Loading,
    val compatibility: CompatibilityContent = CompatibilityContent.Loading,
    /** Si falla o está vacía, la sección se oculta (spec 02). */
    val similarPets: List<Pet> = emptyList(),
    /** Barrio o distrito de su publicación (PET_CA08); `null` si no hay. */
    val location: String? = null,
)

sealed interface PetContent {
    data object Loading : PetContent
    data class Error(val error: ApiError) : PetContent
    data class Success(val pet: Pet) : PetContent {
        /** PET_CA06: solo se puede solicitar la adopción si la mascota está disponible. */
        val canRequestAdoption: Boolean get() = pet.status == PetStatus.AVAILABLE
    }
}

sealed interface CompatibilityContent {
    data object Loading : CompatibilityContent
    data class Success(val compatibility: Compatibility) : CompatibilityContent
    /** PET_CA02: el usuario no hizo el test de adopción (la API responde 409). */
    data object TestRequired : CompatibilityContent
    /** El backend la niega (403): es una cuenta de albergue. La tarjeta no se muestra. */
    data object Hidden : CompatibilityContent

    /** Error discreto: no tapa el resto de la ficha. */
    data object Error : CompatibilityContent
}
