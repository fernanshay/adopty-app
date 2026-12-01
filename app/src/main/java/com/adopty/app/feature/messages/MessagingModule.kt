package com.adopty.app.feature.messages

import com.adopty.app.data.repository.ConversationRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Qualifier
import javax.inject.Singleton

/** La mensajería real. Sin este calificador se recibe la falsa que todavía declara `RepositoryModule`. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class RemoteMessaging

@Module
@InstallIn(SingletonComponent::class)
object MessagingModule {

    @Provides
    @Singleton
    fun provideMessagingApi(retrofit: Retrofit): MessagingApi = retrofit.create(MessagingApi::class.java)

    @Provides
    @Singleton
    @RemoteMessaging
    fun provideRemoteConversationRepository(remote: RemoteConversationRepository): ConversationRepository = remote
}
