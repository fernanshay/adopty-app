package com.adopty.app.data.repository

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Qué implementación de cada repositorio usa la app. En S1 todo es Fake; en S2 se cambia
 * la línea de cada repositorio a su versión Remote (docs/arquitectura.md).
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideFeedRepository(): FeedRepository = FakeFeedRepository()

    @Provides
    @Singleton
    fun providePetRepository(): PetRepository = FakePetRepository()
}
