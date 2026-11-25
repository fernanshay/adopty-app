package com.adopty.app.feature.map

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Solo enlaza el repositorio del mapa: `FeedApi` y `PetApi` ya los provee `NetworkModule`. */
@Module
@InstallIn(SingletonComponent::class)
abstract class MapCasesModule {

    @Binds
    abstract fun bindMapCasesRepository(remote: RemoteMapCasesRepository): MapCasesRepository
}
