package com.adopty.app.data.remote

import com.adopty.app.data.remote.dto.PetResponseDto
import com.adopty.app.data.remote.dto.PublicationResponseDto
import com.adopty.app.data.remote.dto.ReportResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints públicos que arman el Feed (F1, ver api-contract.md). */
interface FeedApi {

    /** Solo publicaciones activas. El backend solo tiene el tipo `ADOPTION`. */
    @GET("api/publications/type")
    suspend fun getPublications(@Query("publicationType") type: String = "ADOPTION"): List<PublicationResponseDto>

    @GET("api/reports")
    suspend fun getReports(): List<ReportResponseDto>

    /** [type] = `LOST` | `FOUND`. */
    @GET("api/reports/type")
    suspend fun getReportsByType(@Query("type") type: String): List<ReportResponseDto>
}

/** Mascotas (P1 y lista por estado). Públicos. */
interface PetApi {

    @GET("api/pets/{idPet}")
    suspend fun getPet(@Path("idPet") idPet: Long): PetResponseDto

    /** [status] = `AVAILABLE` | `ADOPTED`. */
    @GET("api/pets/status")
    suspend fun getPetsByStatus(@Query("petStatus") status: String): List<PetResponseDto>
}
