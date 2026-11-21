package com.adopty.app.core.session

import com.adopty.app.domain.model.Role
import com.adopty.app.testutil.fakeJwt
import org.junit.Assert.assertEquals
import org.junit.Test

/** AUTH_CA11 — El rol sale del claim `role` del token; si falta o no se reconoce, es `USER`. */
class JwtRoleParserTest {

    @Test
    fun AUTH_CA11_leeElRolShelterDelToken() {
        assertEquals(Role.SHELTER, JwtRoleParser.roleOf(fakeJwt("""{"sub":"7","iss":"adopty","role":"SHELTER"}""")))
    }

    @Test
    fun AUTH_CA11_leeLosRolesUserYAdmin() {
        assertEquals(Role.USER, JwtRoleParser.roleOf(fakeJwt("""{"role":"USER"}""")))
        assertEquals(Role.ADMIN, JwtRoleParser.roleOf(fakeJwt("""{"role":"ADMIN"}""")))
    }

    @Test
    fun AUTH_CA11_sinClaimRolEsUser() {
        assertEquals(Role.USER, JwtRoleParser.roleOf(fakeJwt("""{"sub":"7"}""")))
    }

    @Test
    fun AUTH_CA11_rolDesconocidoOConTipoIncorrectoEsUser() {
        assertEquals(Role.USER, JwtRoleParser.roleOf(fakeJwt("""{"role":"ROOT"}""")))
        assertEquals(Role.USER, JwtRoleParser.roleOf(fakeJwt("""{"role":3}""")))
    }

    @Test
    fun AUTH_CA11_tokenMalformadoEsUser() {
        assertEquals(Role.USER, JwtRoleParser.roleOf("no-es-un-jwt"))
        assertEquals(Role.USER, JwtRoleParser.roleOf("a.%%%.c"))
        assertEquals(Role.USER, JwtRoleParser.roleOf(""))
    }
}
