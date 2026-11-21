package com.adopty.app.data.repository

import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.domain.model.Pet
import com.adopty.app.domain.model.PetStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakePetRepositoryTest {

    private val repository = FakePetRepository(delayMillis = 0)

    private suspend fun pet(id: Long): Pet = (repository.getPet(id) as ApiResult.Success).data

    @Test
    fun devuelveLaMascotaPorId() = runTest {
        assertEquals("Canela", pet(FakeData.CANELA_ID).name)
    }

    @Test
    fun idInexistenteDevuelve404() = runTest {
        val result = repository.getPet(9_999)
        assertEquals(404, ((result as ApiResult.Failure).error as ApiError.Http).status)
    }

    @Test
    fun compatibilidadSinTestDevuelve409() = runTest {
        repository.testCompleted = false
        val result = repository.getCompatibility(FakeData.CANELA_ID)
        assertEquals(409, ((result as ApiResult.Failure).error as ApiError.Http).status)
    }

    @Test
    fun compatibilidadTraePuntajeMotivoYRecomendacion() = runTest {
        val compatibility = (repository.getCompatibility(FakeData.CANELA_ID) as ApiResult.Success).data
        assertEquals(96, compatibility.score)
        assertTrue(compatibility.reason.isNotBlank())
        assertTrue(compatibility.recommendation.isNotBlank())
    }

    @Test
    fun unErrorSoloDeCompatibilidadNoAfectaAlRestoDeLaFicha() = runTest {
        repository.compatibilityError = ApiError.Http(403, null)

        assertEquals(ApiResult.Failure(ApiError.Http(403, null)), repository.getCompatibility(FakeData.CANELA_ID))
        assertTrue(repository.getPet(FakeData.CANELA_ID) is ApiResult.Success)
    }

    @Test
    fun similaresNoIncluyenALaMismaMascota() = runTest {
        val similar = (repository.getSimilarPets(FakeData.CANELA_ID) as ApiResult.Success).data
        assertTrue(similar.isNotEmpty())
        assertTrue(similar.none { it.id == FakeData.CANELA_ID })
    }

    @Test
    fun similaresSoloIncluyenMascotasDisponibles() = runTest {
        val similar = (repository.getSimilarPets(FakeData.CANELA_ID) as ApiResult.Success).data
        assertTrue(similar.all { it.status == PetStatus.AVAILABLE })
    }

    @Test
    fun favoritoQuedaGuardado() = runTest {
        repository.setFavorite(FakeData.CANELA_ID, true)
        assertTrue(pet(FakeData.CANELA_ID).isFavorite)
    }

    @Test
    fun devuelveElErrorForzado() = runTest {
        repository.forcedError = ApiError.Network
        assertEquals(ApiResult.Failure(ApiError.Network), repository.getPet(FakeData.CANELA_ID))
        assertEquals(ApiResult.Failure(ApiError.Network), repository.getCompatibility(FakeData.CANELA_ID))
        assertEquals(ApiResult.Failure(ApiError.Network), repository.setFavorite(FakeData.CANELA_ID, true))
    }
}
