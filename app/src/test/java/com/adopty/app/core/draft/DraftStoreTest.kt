package com.adopty.app.core.draft

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.ReportType
import com.adopty.app.domain.model.Specie
import com.adopty.app.feature.publication.PublicationForm
import com.adopty.app.feature.report.ReportForm
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** PUB_CA10 y REP_CA09: el borrador de texto se guarda y se recupera de un DataStore real en un archivo temporal. */
class DraftStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val reportForm = ReportForm(
        type = ReportType.FOUND, title = "Gato encontrado", description = "Siamés con collar", location = "Parque Kennedy",
    )
    private val publicationForm = PublicationForm(
        title = "Canela busca hogar", detail = "Rescatada", name = "Canela", breed = "Mestiza", age = "2", weight = "12,5",
        description = "Juguetona", healthCondition = "Sana", specie = Specie.DOG, gender = Gender.FEMALE,
        idealHousing = HousingType.HOUSE_WITH_GARDEN, energyLevel = ActivityLevel.HIGH,
        vaccinated = true, sterilized = true, goodWithChildren = true, goodWithOtherPets = false,
    )

    private fun TestScope.dataStore() = PreferenceDataStoreFactory.create(scope = backgroundScope) {
        File(folder.root, "drafts.preferences_pb")
    }

    @Test
    fun sinBorradorGuardadoNoHayNada() = runTest {
        assertNull(DataStoreDraftStore(dataStore(), "report", ReportForm.serializer()).load())
    }

    @Test
    fun REP_CA09_guardaYRecuperaElBorradorDeUnReporte() = runTest {
        val store = DataStoreDraftStore(dataStore(), "report", ReportForm.serializer())

        store.save(reportForm)

        assertEquals(reportForm, store.load())
    }

    @Test
    fun PUB_CA10_guardaYRecuperaTodosLosCamposDeUnaPublicacion() = runTest {
        val store = DataStoreDraftStore(dataStore(), "publication", PublicationForm.serializer())

        store.save(publicationForm)

        assertEquals(publicationForm, store.load())
    }

    @Test
    fun guardarDeNuevoReemplazaElBorradorAnterior() = runTest {
        val store = DataStoreDraftStore(dataStore(), "report", ReportForm.serializer())
        store.save(reportForm)

        store.save(reportForm.copy(title = "Otro título"))

        assertEquals("Otro título", store.load()!!.title)
    }

    @Test
    fun borrarDejaSinBorrador() = runTest {
        val store = DataStoreDraftStore(dataStore(), "report", ReportForm.serializer())
        store.save(reportForm)

        store.clear()

        assertNull(store.load())
    }

    @Test
    fun elBorradorDeReporteYElDePublicacionNoSeMezclan() = runTest {
        val dataStore = dataStore()
        val reports = DataStoreDraftStore(dataStore, "report", ReportForm.serializer())
        val publications = DataStoreDraftStore(dataStore, "publication", PublicationForm.serializer())
        reports.save(reportForm)
        publications.save(publicationForm)

        reports.clear()

        assertNull(reports.load())
        assertEquals(publicationForm, publications.load())
    }

    @Test
    fun unBorradorDanadoSeIgnoraEnVezDeCerrarLaApp() = runTest {
        val dataStore = dataStore()
        dataStore.edit { it[stringPreferencesKey("report")] = "esto no es json {" }

        assertNull(DataStoreDraftStore(dataStore, "report", ReportForm.serializer()).load())
    }

    @Test
    fun unBorradorDeUnaVersionAnteriorConCamposDeMasSeLee() = runTest {
        val dataStore = dataStore()
        dataStore.edit {
            it[stringPreferencesKey("report")] = """{"type":"LOST","title":"T","description":"D","location":"L","campoNuevo":1}"""
        }

        assertEquals(
            ReportForm(ReportType.LOST, "T", "D", "L"),
            DataStoreDraftStore(dataStore, "report", ReportForm.serializer()).load(),
        )
    }
}
