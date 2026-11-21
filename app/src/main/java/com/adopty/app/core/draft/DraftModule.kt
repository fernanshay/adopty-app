package com.adopty.app.core.draft

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.adopty.app.feature.publication.PublicationForm
import com.adopty.app.feature.report.ReportForm
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

/** El DataStore de los borradores (aparte del de la sesión). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DraftsDataStore

@Module
@InstallIn(SingletonComponent::class)
object DraftModule {

    @Provides
    @Singleton
    @DraftsDataStore
    fun provideDraftsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("drafts") }

    @Provides
    @Singleton
    fun providePublicationDraftStore(@DraftsDataStore dataStore: DataStore<Preferences>): DraftStore<PublicationForm> =
        DataStoreDraftStore(dataStore, "publication", PublicationForm.serializer())

    @Provides
    @Singleton
    fun provideReportDraftStore(@DraftsDataStore dataStore: DataStore<Preferences>): DraftStore<ReportForm> =
        DataStoreDraftStore(dataStore, "report", ReportForm.serializer())
}
