package com.adopty.app.feature.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.adopty.app.R
import com.adopty.app.core.network.ApiResult
import com.adopty.app.core.network.safeApiCall
import com.adopty.app.core.ui.ErrorState
import com.adopty.app.core.ui.LoadingState
import com.adopty.app.data.remote.dto.ReportResponseDto
import com.adopty.app.ui.theme.AdoptyTextStyles
import com.adopty.app.ui.theme.Shapes
import com.adopty.app.ui.theme.Spacing
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import javax.inject.Inject
import javax.inject.Singleton

/** Detalle de un reporte (`GET /api/reports/{idReport}`). */
data class ReportDetail(
    val title: String,
    val description: String,
    val location: String,
    val lost: Boolean,
    val open: Boolean,
    /** `dd/MM/aaaa`, o vacío si el backend no la envía. */
    val date: String,
    val photoUrls: List<String>,
)

fun ReportResponseDto.toDetail() = ReportDetail(
    title = title,
    description = description.orEmpty(),
    location = location.orEmpty(),
    lost = type == "LOST",
    open = status != "CLOSED",
    date = reportDate?.take(10)?.split("-")?.takeIf { it.size == 3 }?.reversed()?.joinToString("/").orEmpty(),
    photoUrls = photos.map { it.imageUrl },
)

interface ReportDetailApi {
    @GET("api/reports/{idReport}")
    suspend fun get(@Path("idReport") reportId: Long): ReportResponseDto
}

interface ReportDetailRepository {
    suspend fun get(reportId: Long): ApiResult<ReportDetail>
}

class RemoteReportDetailRepository @Inject constructor(private val api: ReportDetailApi) : ReportDetailRepository {
    override suspend fun get(reportId: Long): ApiResult<ReportDetail> = safeApiCall { api.get(reportId).toDetail() }
}

@Module
@InstallIn(SingletonComponent::class)
object ReportDetailModule {
    @Provides
    @Singleton
    fun provideReportDetailApi(retrofit: Retrofit): ReportDetailApi = retrofit.create(ReportDetailApi::class.java)

    @Provides
    @Singleton
    fun provideReportDetailRepository(remote: RemoteReportDetailRepository): ReportDetailRepository = remote
}

sealed interface ReportDetailUiState {
    data object Loading : ReportDetailUiState
    data object Error : ReportDetailUiState
    data class Success(val report: ReportDetail) : ReportDetailUiState
}

@HiltViewModel
class ReportDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReportDetailRepository,
) : ViewModel() {

    private val reportId: Long = checkNotNull(savedStateHandle["reportId"]) { "ReportDetailRoute sin reportId" }

    private val _uiState = MutableStateFlow<ReportDetailUiState>(ReportDetailUiState.Loading)
    val uiState: StateFlow<ReportDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = ReportDetailUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = repository.get(reportId)) {
                is ApiResult.Success -> ReportDetailUiState.Success(result.data)
                is ApiResult.Failure -> ReportDetailUiState.Error
            }
        }
    }
}

@Composable
fun ReportDetailScreen(onBack: () -> Unit, viewModel: ReportDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        IconButton(onClick = onBack, modifier = Modifier.padding(Spacing.m)) {
            Icon(painterResource(R.drawable.ic_pet_back), contentDescription = stringResource(R.string.chat_back))
        }
        when (val content = state) {
            ReportDetailUiState.Loading -> LoadingState()
            ReportDetailUiState.Error -> ErrorState(onRetry = viewModel::load)
            is ReportDetailUiState.Success -> ReportDetailContent(content.report)
        }
    }
}

@Composable
private fun ReportDetailContent(report: ReportDetail) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        if (report.photoUrls.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                items(report.photoUrls) { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = stringResource(R.string.post_photo, report.title),
                        contentScale = ContentScale.Crop,
                        modifier = (if (report.photoUrls.size == 1) Modifier.fillParentMaxWidth() else Modifier.fillParentMaxWidth(0.85f))
                            .height(280.dp)
                            .clip(Shapes.card),
                    )
                }
            }
        }
        Text(
            stringResource(if (report.lost) R.string.post_status_lost else R.string.post_status_found) +
                if (report.open) "" else " · " + stringResource(R.string.report_detail_closed),
            style = MaterialTheme.typography.titleSmall,
            color = colors.primary,
        )
        Text(report.title, style = AdoptyTextStyles.sectionTitle, color = colors.onSurface)
        Section(R.string.report_detail_description, report.description)
        Section(R.string.report_detail_location, report.location)
        Section(R.string.report_detail_date, report.date)
    }
}

@Composable
private fun Section(label: Int, value: String) {
    if (value.isBlank()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
