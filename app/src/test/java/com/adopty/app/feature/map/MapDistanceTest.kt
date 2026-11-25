package com.adopty.app.feature.map

import com.adopty.app.domain.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class MapDistanceTest {

    @Test
    fun MAP_CA10_calculaLaDistanciaEnLineaRecta() {
        val a = GeoPoint(-12.0, -77.0)
        // Una centésima de grado de latitud son unos 1112 m.
        assertEquals(1112.0, distanceInMeters(a, GeoPoint(-12.01, -77.0)), 2.0)
        assertEquals(0.0, distanceInMeters(a, a), 0.001)
    }

    @Test
    fun MAP_CA10_menosDeUnKilometroSeMuestraEnMetrosRedondeadosADiez() {
        assertEquals(MapDistance.Meters(850), mapDistanceOf(847.0))
        assertEquals(MapDistance.Meters(0), mapDistanceOf(3.0))
        assertEquals(MapDistance.Meters(990), mapDistanceOf(994.0))
    }

    @Test
    fun MAP_CA10_desdeUnKilometroSeMuestraConUnDecimal() {
        assertEquals(MapDistance.Kilometers("1.0"), mapDistanceOf(996.0))
        assertEquals(MapDistance.Kilometers("2.3"), mapDistanceOf(2_340.0))
    }
}
