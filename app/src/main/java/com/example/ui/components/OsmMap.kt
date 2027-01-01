package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

data class GeoPoint(val latitude: Double, val longitude: Double)

/** Pure slippy-map math (unit-tested in MapMathTest). */
object MapMath {
    fun worldX(lng: Double, zoom: Float): Double =
        (lng + 180.0) / 360.0 * 256.0 * 2.0.pow(zoom.toDouble())

    fun worldY(lat: Double, zoom: Float): Double {
        val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * 256.0 * 2.0.pow(zoom.toDouble())
    }

    fun tileX(lng: Double, zoom: Int): Int =
        floor((lng + 180.0) / 360.0 * (1 shl zoom)).toInt().coerceIn(0, (1 shl zoom) - 1)

    fun tileY(lat: Double, zoom: Int): Int {
        val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        return floor((1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * (1 shl zoom))
            .toInt().coerceIn(0, (1 shl zoom) - 1)
    }

    /** Ground metres per world pixel at this latitude/zoom. */
    fun metersPerPixel(lat: Double, zoom: Float): Double =
        156543.03392 * cos(Math.toRadians(lat)) / 2.0.pow(zoom.toDouble())

    fun tileUrl(zoom: Int, x: Int, y: Int): String =
        "https://tile.openstreetmap.org/$zoom/$x/$y.png"
}

/**
 * Keyless OpenStreetMap tile map (v1.3.3 rewrite).
 *
 * v1.3.2 problems fixed here:
 *  - Tiles were stretched to 256dp (~666px) each: blurry, only ~2x3 tiles.
 *    Now tiles render at a retina scale (fetch zoom+1, draw at half size).
 *  - A brand-new Coil ImageRequest was built on every recomposition with no
 *    key/cache-key, so frequent GPS updates kept restarting tile loads and
 *    the map could stay blank on slow networks. Tiles are now keyed,
 *    requests remembered, and memory+disk cache keys are stable.
 *  - No loading/error state: failures were a silent pale blank. Now there
 *    is a tile status chip (loaded/failed) with tap-to-retry.
 *  - Follow mode fought pan/pinch; gestures now win and notify onUserPan.
 * Tiles: (c) OpenStreetMap contributors, ODbL.
 */
@Composable
fun OsmMap(
    center: GeoPoint?,
    route: List<GeoPoint> = emptyList(),
    modifier: Modifier = Modifier,
    followCenter: Boolean = true,
    initialZoom: Float = 17f,
    accuracyMeters: Float? = null,
    onUserPan: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var zoom by remember { mutableFloatStateOf(initialZoom) }
    // Centre in world-pixel coordinates at the current (fractional) zoom.
    var centerX by remember { mutableDoubleStateOf(Double.NaN) }
    var centerY by remember { mutableDoubleStateOf(Double.NaN) }
    var gesturing by remember { mutableStateOf(false) }
    var tilesLoaded by remember { mutableIntStateOf(0) }
    var tilesFailed by remember { mutableIntStateOf(0) }
    var retryKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(center, followCenter) {
        if (center != null && !gesturing && (followCenter || centerX.isNaN())) {
            centerX = MapMath.worldX(center.longitude, zoom)
            centerY = MapMath.worldY(center.latitude, zoom)
        }
    }
    // Keep centre valid when follow is re-enabled (recenter button).
    LaunchedEffect(followCenter) {
        if (followCenter && center != null) {
            centerX = MapMath.worldX(center.longitude, zoom)
            centerY = MapMath.worldY(center.latitude, zoom)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .background(Color(0xFFE8EEF2))
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, gestureZoom, _ ->
                    if (centerX.isNaN()) return@detectTransformGestures
                    gesturing = true
                    // Screen px per world px: tiles drawn at 256dp per
                    // zoom-level tile (retina fetch, see below).
                    val scale = 256.dp.toPx() / 256.0
                    if (gestureZoom != 1f) {
                        val newZoom = (zoom + ln(gestureZoom.toDouble()).toFloat() / ln(2.0).toFloat())
                            .coerceIn(3f, 19f)
                        // Zoom around the pinch centroid, not screen centre.
                        val dxWorld = (centroid.x - size.width / 2.0) / scale
                        val dyWorld = (centroid.y - size.height / 2.0) / scale
                        val factor = 2.0.pow((newZoom - zoom).toDouble())
                        centerX = (centerX + dxWorld) * factor - dxWorld
                        centerY = (centerY + dyWorld) * factor - dyWorld
                        zoom = newZoom
                    }
                    if (pan != Offset.Zero) {
                        centerX -= pan.x / scale
                        centerY -= pan.y / scale
                    }
                    if (pan != Offset.Zero || gestureZoom != 1f) onUserPan()
                    gesturing = false
                }
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val scale = with(density) { 256.dp.toPx() } / 256.0 // screen px per world px

        if (!centerX.isNaN() && !centerY.isNaN()) {
            // Retina trick: fetch one zoom level deeper, draw at half size
            // so labels stay sharp on high-density phones.
            val tileZoom = (floor(zoom.toDouble()).toInt() + 1).coerceIn(3, 19)
            val fracScale = 2.0.pow((tileZoom - zoom).toDouble())
            val cxTiles = centerX * fracScale / 256.0
            val cyTiles = centerY * fracScale / 256.0
            val tileScreenSize = (256.0 * scale) / fracScale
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
                    val url = MapMath.tileUrl(tileZoom, wrappedX, ty)
                    key("$tileZoom/$wrappedX/$ty/$retryKey") {
                        val request = remember(url, retryKey) {
                            ImageRequest.Builder(context)
                                .data(url)
                                .setHeader(
                                    "User-Agent",
                                    "MotionIQ/1.3.3 (Android fitness app; github.com/HarishLingam1008/MotionIQ_Healthyfit)"
                                )
                                .memoryCacheKey(url)
                                .diskCacheKey(url)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .networkCachePolicy(
                                    if (retryKey > 0) CachePolicy.ENABLED else CachePolicy.ENABLED
                                )
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = request,
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            onState = { state ->
                                when (state) {
                                    is AsyncImagePainter.State.Success -> tilesLoaded++
                                    is AsyncImagePainter.State.Error -> tilesFailed++
                                    else -> {}
                                }
                            },
                            modifier = Modifier
                                .offset { IntOffset(left, top) }
                                .size(sizeDp + 1.dp)
                                .background(Color(0xFFDDE6EC))
                        )
                    }
                }
            }

            // Route + markers overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                fun project(p: GeoPoint): Offset {
                    val wx = MapMath.worldX(p.longitude, zoom)
                    val wy = MapMath.worldY(p.latitude, zoom)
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
                    drawCircle(Color(0xFFE63946), radius = 11f, center = project(route.last()))
                    drawCircle(Color.White, radius = 11f, center = project(route.last()), style = Stroke(4f))
                }
                center?.let { c ->
                    val o = project(c)
                    val acc = accuracyMeters
                    if (acc != null && acc > 0f) {
                        val radiusPx = (acc / MapMath.metersPerPixel(c.latitude, zoom) * scale)
                            .toFloat().coerceIn(24f, 420f)
                        drawCircle(Color(0xFF00A8E8).copy(alpha = 0.16f), radius = radiusPx, center = o)
                        drawCircle(
                            Color(0xFF00A8E8).copy(alpha = 0.45f), radius = radiusPx, center = o,
                            style = Stroke(width = 2.5f)
                        )
                    } else {
                        drawCircle(Color(0xFF00A8E8).copy(alpha = 0.25f), radius = 34f, center = o)
                    }
                    drawCircle(Color(0xFF0284C7), radius = 15f, center = o)
                    drawCircle(Color.White, radius = 15f, center = o, style = Stroke(5f))
                }
            }
        }

        // Zoom controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
        ) {
            Text(
                text = "+",
                fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A),
                modifier = Modifier
                    .clickable {
                        val newZoom = (zoom + 1f).coerceAtMost(19f)
                        val factor = 2.0.pow((newZoom - zoom).toDouble())
                        if (!centerX.isNaN()) { centerX *= factor; centerY *= factor }
                        zoom = newZoom
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
            Text(
                text = "−",
                fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A),
                modifier = Modifier
                    .clickable {
                        val newZoom = (zoom - 1f).coerceAtLeast(3f)
                        val factor = 2.0.pow((newZoom - zoom).toDouble())
                        if (!centerX.isNaN()) { centerX *= factor; centerY *= factor }
                        zoom = newZoom
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        // Tile status / retry chip: never a silent blank map.
        val statusText = when {
            centerX.isNaN() -> "Waiting for GPS…"
            tilesLoaded == 0 && tilesFailed > 0 -> "Map tiles failed — tap to retry"
            tilesLoaded == 0 -> "Loading map…"
            tilesFailed > 0 -> "Map loaded ($tilesFailed tiles failed — tap to retry)"
            else -> "© OpenStreetMap contributors"
        }
        Text(
            text = statusText,
            fontSize = 10.sp,
            color = Color(0xFF334155),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                .clickable(enabled = tilesFailed > 0) {
                    tilesFailed = 0
                    tilesLoaded = 0
                    retryKey++
                }
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
