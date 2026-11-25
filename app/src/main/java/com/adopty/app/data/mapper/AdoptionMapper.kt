package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.AdoptionRequestResponseDto
import com.adopty.app.data.remote.dto.UserMeResponseDto
import com.adopty.app.data.remote.dto.UserUpdateRequestDto
import com.adopty.app.domain.model.ProfileUpdate
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.AdoptionRequest
import com.adopty.app.domain.model.AdoptionStatus
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.UserProfile
import kotlinx.serialization.SerializationException

/** Sin id, mascota o un estado conocido la respuesta no sirve y se trata como inesperada. */
fun AdoptionRequestResponseDto.toAdoptionRequest() = AdoptionRequest(
    id = idAdoptionRequest ?: throw SerializationException("Falta idAdoptionRequest"),
    petId = idPet ?: throw SerializationException("Falta idPet"),
    status = adoptionRequestStatus.toEnum<AdoptionStatus>("adoptionRequestStatus"),
)

/** Nombre y apellido se unen; un teléfono vacío es `null`. Un enum desconocido no rompe el resumen. */
fun UserMeResponseDto.toUserProfile() = UserProfile(
    fullName = listOfNotNull(firstName, lastName).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" "),
    phone = phone?.trim()?.takeIf { it.isNotEmpty() },
    housingType = housingType.toEnumOrNull<HousingType>(),
    hoursAwayPerDay = hoursAwayPerDay,
    hasChildren = hasChildren,
    hasOtherPets = hasOtherPets,
    activityLevel = activityLevel.toEnumOrNull<ActivityLevel>(),
    firstName = firstName?.trim().orEmpty(),
    lastName = lastName?.trim().orEmpty(),
    email = email?.trim().orEmpty(),
)

fun ProfileUpdate.toDto() = UserUpdateRequestDto(
    firstName = firstName,
    lastName = lastName,
    phone = phone,
    hoursAwayPerDay = hoursAwayPerDay,
    hasChildren = hasChildren,
    hasOtherPets = hasOtherPets,
    housingType = housingType.name,
    activityLevel = activityLevel.name,
)
