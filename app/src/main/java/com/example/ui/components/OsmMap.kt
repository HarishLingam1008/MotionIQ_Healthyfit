package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * Keyless OpenStreetMap tile map.
 *
 * The previous GoogleMap never rendered because the manifest API key was the
 * placeholder "YOUR_GOOGLE_MAPS_API_KEY" (blank map, onMapLoaded never fired,
 * "Locating..." overlay stuck forever). OSM tiles need no key.
 * Tiles: (c) OpenStreetMap contributors, ODbL.
 */
@Composable
fun OsmMap(
    center: GeoPoint?,
    route: List<GeoPoint> = emptyList(),
    modifier: Modifier = Modifier,
    followCenter: Boolean = true,
    initialZoom: Float = 17f,
    onUserPan: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var zoom by remember { mutableFloatStateOf(initialZoom) }
    // Centre in world-pixel coordinates at the current zoom.
    var centerX by remember { mutableDoubleStateOf(Double.NaN) }
    var centerY by remember { mutableDoubleStateOf(Double.NaN) }
    var userMoved by remember { mutableStateOf(false) }

    fun worldX(lng: Double, z: Float): Double = (lng + 180.0) / 360.0 * 256.0 * 2.0.pow(z.toDouble())
    fun worldY(lat: Double, z: Float): Double {
        val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * 256.0 * 2.0.pow(z.toDouble())
    }

    LaunchedEffect(center, followCenter) {
        if (center != null && (followCenter || centerX.isNaN())) {
            centerX = worldX(center.longitude, zoom)
            centerY = worldY(center.latitude, zoom)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .background(Color(0xFFE8EEF2))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    if (centerX.isNaN()) return@detectTransformGestures
                    val tilePx = 256.dp.toPx()
                    val scale = tilePx / 256.0 // screen px per world px
                    if (pan != Offset.Zero) {
                        centerX -= pan.x / scale
                        centerY -= pan.y / scale
                        if (!userMoved) { userMoved = true; onUserPan() }
                    }
                    if (gestureZoom != 1f) {
                        val newZoom = (zoom + ln(gestureZoom.toDouble()).toFloat() / ln(2.0).toFloat())
                            .coerceIn(3f, 19f)
                        val factor = 2.0.pow((newZoom - zoom).toDouble())
                        centerX *= factor
                        centerY *= factor
                        zoom = newZoom
                    }
                }
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val tileDisplayPx = with(density) { 256.dp.toPx() }
        val scale = tileDisplayPx / 256.0

        if (!centerX.isNaN() && !centerY.isNaN()) {
            val tileZoom = floor(zoom.toDouble()).toInt().coerceIn(3, 19)
            // World px at fractional zoom -> tile coords at integer zoom.
            val fracScale = 2.0.pow((tileZoom - zoom).toDouble())
            val cxTiles = centerX * fracScale / 256.0
            val cyTiles = centerY * fracScale / 256.0
            val tileScreenSize = tileDisplayPx / fracScale // px per tile on screen
            val tilesAcross = (widthPx / tileScreenSize).toInt() + 2
            val tilesDown = (heightPx / tileScreenSize).toInt() + 2
            val startTileX = floor(cxTiles).toInt() - tilesAcross / 2
            val startTileY = floor(cyTiles).toInt() - tilesDown / 2
            val maxTile = 1 shl tileZoom

            for (tx in startTileX..(startTileX + tilesAcross)) {
                for (ty in startTileY..(startTileY + tilesDown)) {
                    if (ty < 0 || ty >= maxTile) continue
                    val wrappedX = ((tx % maxTile) + maxTile) % maxTile
                    val left = (widthPx / 2 + (tx - cxTiles) * tileScreenSize).roundToInt()
                    val top = (heightPx / 2 + (ty - cyTiles) * tileScreenSize).roundToInt()
                    val sizeDp = with(density) { tileScreenSize.toFloat().toDp() }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data("https://tile.openstreetmap.org/$tileZoom/$wrappedX/$ty.png")
                            .setHeader(
                                "User-Agent",
                                "MotionIQ/1.3.2 (Android fitness app; github.com/HarishLingam1008/MotionIQ_Healthyfit)"
                            )
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .offset { IntOffset(left, top) }
                            .size(sizeDp + 1.dp)
                    )
                }
            }

            // Route + markers overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                fun project(p: GeoPoint): Offset {
                    val wx = worldX(p.longitude, zoom)
                    val wy = worldY(p.latitude, zoom)
                    return Offset(
                        (size.width / 2 + (wx - centerX) * scale).toFloat(),
                        (size.height / 2 + (wy - centerY) * scale).toFloat()
                    )
                }
                if (route.size >= 2) {
                    val path = Path()
                    route.forEachIndexed { i, p ->
                        val o = project(p)
                        if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
                    }
                    drawPath(path, Color.White, style = Stroke(width = 14f))
                    drawPath(path, Color(0xFF00A8E8), style = Stroke(width = 9f))
                    drawCircle(Color(0xFF16A34A), radius = 13f, center = project(route.first()))
                    drawCircle(Color.White, radius = 13f, center = project(route.first()), style = Stroke(4f))
                }
                center?.let { c ->
                    val o = project(c)
                    drawCircle(Color(0xFF00A8E8).copy(alpha = 0.25f), radius = 34f, center = o)
                    drawCircle(Color(0xFF0284C7), radius = 15f, center = o)
                    drawCircle(Color.White, radius = 15f, center = o, style = Stroke(5f))
                }
            }
        }

        Text(
            text = "© OpenStreetMap contributors",
            fontSize = 10.sp,
            color = Color(0xFF334155),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
