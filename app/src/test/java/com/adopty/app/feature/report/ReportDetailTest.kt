package com.adopty.app.feature.report

import androidx.lifecycle.SavedStateHandle
import com.adopty.app.core.network.ApiError
import com.adopty.app.core.network.ApiResult
import com.adopty.app.data.remote.dto.ReportResponseDto
import com.adopty.app.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReportDetailTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val detail = ReportResponseDto(
        idReport = 4, title = "Mascota perdida", description = "Collar rojo", location = "Surco", type = "LOST",
        status = "OPEN", reportDate = "2026-11-25T10:00:00",
    ).toDetail()

    private var result: ApiResult<ReportDetail> = ApiResult.Success(detail)
    private var asked = 0L

    private fun viewModel() = ReportDetailViewModel(
        SavedStateHandle(mapOf("reportId" to 4L)),
        object : ReportDetailRepository {
            override suspend fun get(reportId: Long): ApiResult<ReportDetail> {
                asked = reportId
                return result
            }
        },
    )

    @Test
    fun REP_DET_pideElReportePorSuIdYLoMuestra() {
        val viewModel = viewModel()

        assertEquals(4L, asked)
        assertEquals(ReportDetailUiState.Success(detail), viewModel.uiState.value)
        assertEquals("25/11/2026", detail.date)
    }

    @Test
    fun REP_DET_siFallaMuestraErrorYPermiteReintentar() {
        result = ApiResult.Failure(ApiError.Network)
        val viewModel = viewModel()
        assertEquals(ReportDetailUiState.Error, viewModel.uiState.value)

        result = ApiResult.Success(detail)
        viewModel.load()

        assertEquals(ReportDetailUiState.Success(detail), viewModel.uiState.value)
    }
}
