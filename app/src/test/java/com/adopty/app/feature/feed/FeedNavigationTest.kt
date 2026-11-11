package com.adopty.app.feature.feed

import com.adopty.app.data.repository.FakeData
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.PostType
import org.junit.Assert.assertEquals
import org.junit.Test

class FeedNavigationTest {

    private var openedPet: Long? = null
    private var openedReport: Long? = null

    private fun open(post: FeedPost) =
        post.openWith(onOpenPet = { openedPet = it }, onOpenReport = { openedReport = it })

    @Test
    fun FEED_CA09_verFichaAbreElPerfilConElIdDeLaMascota() {
        val canela = FakeData.posts.first { it.type == PostType.ADOPTION }
        open(canela)
        assertEquals(canela.pet.id, openedPet)
        assertEquals(null, openedReport)
    }

    @Test
    fun FEED_CA09_verReporteAbreElDetalleConElIdDelReporte() {
        val pelusa = FakeData.posts.first { it.type == PostType.REPORT }
        open(pelusa)
        assertEquals(pelusa.id, openedReport)
        assertEquals(null, openedPet)
    }
}
