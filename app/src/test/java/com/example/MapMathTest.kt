package com.example

import com.example.ui.components.MapMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapMathTest {
    @Test
    fun tileForTirunelveliZoom17() {
        // Tirunelveli, Tamil Nadu (Harish's college town)
        assertEquals(93846, MapMath.tileX(77.7567, 17))
        assertEquals(62351, MapMath.tileY(8.7139, 17))
    }

    @Test
    fun tileUrlFormat() {
        assertEquals(
            "https://tile.openstreetmap.org/17/93846/62351.png",
            MapMath.tileUrl(17, 93846, 62351)
        )
    }

    @Test
    fun worldPixelCentreAndEdges() {
        // lng 0 / lat 0 is the centre of the world at any zoom
        assertEquals(256.0 * 128, MapMath.worldX(0.0, 7f), 0.001)
        assertEquals(256.0 * 128, MapMath.worldY(0.0, 7f), 0.001)
        assertEquals(0.0, MapMath.worldX(-180.0, 10f), 0.001)
        // Doubling zoom doubles world coordinates (route projection scaling)
        val x17 = MapMath.worldX(77.7567, 17f)
        val x18 = MapMath.worldX(77.7567, 18f)
        assertEquals(x17 * 2, x18, 0.01)
    }

    @Test
    fun metersPerPixelShrinksWithZoom() {
        val z17 = MapMath.metersPerPixel(8.7139, 17f)
        val z18 = MapMath.metersPerPixel(8.7139, 18f)
        assertTrue(z17 in 1.0..1.4)
        assertEquals(z17 / 2, z18, 0.0001)
    }

    @Test
    fun tileClampsAtPolesAndAntimeridian() {
        assertEquals(0, MapMath.tileY(89.0, 10))
        assertEquals(1023, MapMath.tileX(180.0, 10))
        assertEquals(0, MapMath.tileX(-180.0, 10))
    }
}
