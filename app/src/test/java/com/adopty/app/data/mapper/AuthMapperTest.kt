package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.UserRequestDto
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.NewAccount
import org.junit.Assert.assertEquals
import org.junit.Test

/** A1: [NewAccount] → cuerpo de `POST /api/users` (UserRequestDTO del backend). */
class AuthMapperTest {

    @Test
    fun toDto_usaLosNombresDelBackendYLosEnumsComoTexto() {
        val account = NewAccount(
            firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com", phone = "+51987654321",
            password = "secreta123", hoursAwayPerDay = 6, hasChildren = false, hasOtherPets = true,
            housingType = HousingType.HOUSE_WITH_GARDEN, activityLevel = ActivityLevel.HIGH,
        )

        assertEquals(
            UserRequestDto(
                firstName = "Mariana", lastName = "Gómez", email = "mariana@mail.com", phone = "+51987654321",
                password = "secreta123", hoursAwayPerDay = 6, hasChildren = false, hasOtherPets = true,
                housingType = "HOUSE_WITH_GARDEN", activityLevel = "HIGH",
            ),
            account.toDto(),
        )
    }
}
