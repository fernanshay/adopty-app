package com.adopty.app.core.network

import com.adopty.app.BuildConfig
import com.adopty.app.core.session.AuthInterceptor
import com.adopty.app.data.remote.AuthApi
import com.adopty.app.data.remote.FeedApi
import com.adopty.app.data.remote.PetApi
import com.adopty.app.data.remote.PublicationApi
import com.adopty.app.data.remote.ReportApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import com.adopty.app.data.remote.AdoptionApi
import com.adopty.app.data.remote.CompatibilityApi
import com.adopty.app.data.remote.UserApi

/**
 * Cliente HTTP de la app. La URL base sale de `BuildConfig.BASE_URL` (nunca fija en el código).
 * El [AuthInterceptor] agrega el token y detecta la sesión vencida (spec 00).
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true // el backend puede agregar campos sin romper la app
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor) // token (AUTH_CA05) y 401 (AUTH_CA06)
        .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
        .writeTimeout(WRITE_TIMEOUT_S, TimeUnit.SECONDS) // subida de fotos (spec 09)
        .apply {
            if (BuildConfig.DEBUG) {
                // BASIC: método, URL, código y tamaño. No registra cuerpos (fotos ni contraseñas).
                addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            }
        }
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideFeedApi(retrofit: Retrofit): FeedApi = retrofit.create(FeedApi::class.java)

    @Provides
    @Singleton
    fun providePetApi(retrofit: Retrofit): PetApi = retrofit.create(PetApi::class.java)

    @Provides
    @Singleton
    fun provideAdoptionApi(retrofit: Retrofit): AdoptionApi = retrofit.create(AdoptionApi::class.java)

    @Provides
    @Singleton
    fun provideUserApi(retrofit: Retrofit): UserApi = retrofit.create(UserApi::class.java)

    @Provides
    @Singleton
    fun provideCompatibilityApi(retrofit: Retrofit): CompatibilityApi = retrofit.create(CompatibilityApi::class.java)

    @Provides
    @Singleton
    fun provideReportApi(retrofit: Retrofit): ReportApi = retrofit.create(ReportApi::class.java)

    @Provides
    @Singleton
    fun providePublicationApi(retrofit: Retrofit): PublicationApi = retrofit.create(PublicationApi::class.java)

    private const val CONNECT_TIMEOUT_S = 15L
    private const val READ_TIMEOUT_S = 30L
    private const val WRITE_TIMEOUT_S = 60L
}
