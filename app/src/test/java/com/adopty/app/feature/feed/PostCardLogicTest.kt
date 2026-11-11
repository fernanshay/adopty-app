package com.adopty.app.feature.feed

import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class PostCardLogicTest {

    private val adoption = FakeData.posts.first { it.type == PostType.ADOPTION }
    private val report = FakeData.posts.first { it.type == PostType.REPORT }

    @Test
    fun FEED_CA08_laInsigniaDeCompatibilidadSoloApareceEnAdopcionesConPuntaje() {
        assertTrue(adoption.copy(compatibilityScore = 96).showsCompatibilityBadge)
        assertFalse(adoption.copy(compatibilityScore = null).showsCompatibilityBadge)
        assertFalse(report.copy(compatibilityScore = 96).showsCompatibilityBadge)
    }

    @Test
    fun elChipDeEstadoDependeDelTipoDePublicacion() {
        assertEquals(PostStatus.ADOPTION, adoption.status)
        assertEquals(PostStatus.LOST, report.copy(reportType = ReportType.LOST).status)
        assertEquals(PostStatus.FOUND, report.copy(reportType = ReportType.FOUND).status)
    }

    private val now = LocalDateTime.of(2026, 11, 10, 18, 0)

    @Test
    fun tiempoRelativo() {
        assertEquals(RelativeTime.JustNow, relativeTime(now.minusSeconds(30), now))
        assertEquals(RelativeTime.Minutes(5), relativeTime(now.minusMinutes(5), now))
        assertEquals(RelativeTime.Hours(2), relativeTime(now.minusMinutes(150), now))
        assertEquals(RelativeTime.Days(1), relativeTime(now.minusHours(30), now))
        assertEquals(RelativeTime.Weeks(2), relativeTime(now.minusDays(15), now))
    }

    @Test
    fun unaFechaFuturaCuentaComoRecien() {
        // el reloj del celular puede ir atrasado respecto del servidor
        assertEquals(RelativeTime.JustNow, relativeTime(now.plusMinutes(3), now))
    }
}

class ShouldLoadMoreTest {
    @Test
    fun FEED_CA07_pideMasCercaDelFinal() {
        assertFalse(shouldLoadMore(lastVisibleIndex = 2, totalItems = 10))
        assertTrue(shouldLoadMore(lastVisibleIndex = 7, totalItems = 10))
        assertTrue(shouldLoadMore(lastVisibleIndex = 9, totalItems = 10))
    }

    @Test
    fun sinElementosVisiblesNoPide() {
        assertFalse(shouldLoadMore(lastVisibleIndex = -1, totalItems = 0))
        assertFalse(shouldLoadMore(lastVisibleIndex = -1, totalItems = 3))
    }
}
