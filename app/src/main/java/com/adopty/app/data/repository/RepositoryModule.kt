package com.adopty.app.data.repository

import com.adopty.app.data.remote.CompatibilityApi
import com.adopty.app.data.remote.PetApi
import com.adopty.app.feature.favorites.FavoritesRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Qué implementación de cada repositorio usa la app (docs/arquitectura.md). Desde S2 se usa el backend
 * real; lo que el backend aún no tiene sigue en Fake dentro de cada repositorio remoto.
 * Para volver a datos falsos (por ejemplo, sin backend), cambiar la línea por la versión Fake.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideAuthRepository(remote: RemoteAuthRepository): AuthRepository = remote

    @Provides
    @Singleton
    fun provideFeedRepository(remote: RemoteFeedRepository): FeedRepository = remote

    @Provides
    @Singleton
    fun providePetRepository(
        petApi: PetApi,
        compatibilityApi: CompatibilityApi,
        favorites: FavoritesRepository,
    ): PetRepository = RemotePetRepository(petApi, compatibilityApi, favorites)

    @Provides
    @Singleton
    fun provideAdoptionRepository(remote: RemoteAdoptionRepository): AdoptionRepository = remote

    @Provides
    @Singleton
    fun provideUserRepository(remote: RemoteUserRepository): UserRepository = remote

    /** C1–C4 no existen en el backend (`PENDIENTE`): mensajería falsa en memoria. */
    @Provides
    @Singleton
    fun provideConversationRepository(): ConversationRepository = FakeConversationRepository()

    @Provides
    @Singleton
    fun provideReportRepository(remote: RemoteReportRepository): ReportRepository = remote

    @Provides
    @Singleton
    fun providePublicationRepository(remote: RemotePublicationRepository): PublicationRepository = remote
}
