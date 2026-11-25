package com.adopty.app.data.repository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Módulo propio (sprint 5: no se edita `RepositoryModule`). */
@Module
@InstallIn(SingletonComponent::class)
abstract class PublicationLocationModule {

    @Binds
    abstract fun bindPublicationLocationRepository(remote: RemotePublicationLocationRepository): PublicationLocationRepository
}
