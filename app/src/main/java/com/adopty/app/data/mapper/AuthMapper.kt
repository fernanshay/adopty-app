package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.UserRequestDto
import com.adopty.app.domain.model.NewAccount

fun NewAccount.toDto() = UserRequestDto(
    firstName = firstName,
    lastName = lastName,
    email = email,
    phone = phone,
    password = password,
    hoursAwayPerDay = hoursAwayPerDay,
    hasChildren = hasChildren,
    hasOtherPets = hasOtherPets,
    housingType = housingType.name,
    activityLevel = activityLevel.name,
)
