package com.adopty.app.core.image

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ImageModule {

    /** Comprimir es trabajo de CPU: va en `Dispatchers.Default`, nunca en el hilo principal (IMG_CA07). */
    @Provides
    @Singleton
    fun provideImageCompressor(@ApplicationContext context: Context): ImageCompressor =
        AndroidImageCompressor(context, Dispatchers.Default, ImageCompressionConfig())
}
