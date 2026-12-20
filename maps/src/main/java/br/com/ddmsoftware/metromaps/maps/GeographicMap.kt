package br.com.ddmsoftware.metromaps.maps

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ddmsoftware.metromaps.domain.model.CityMap
import br.com.ddmsoftware.metromaps.domain.model.StationSummary
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Projection from longitude/latitude to flat "world" units: equirectangular, scaled by the
 * cosine of the city's latitude so a city-sized area keeps its true shape.
 */
class GeoProjection(map: CityMap) {
    private val cosLat = cos(Math.toRadians((map.bounds.south + map.bounds.north) / 2))
    val minX = (map.bounds.west * cosLat).toFloat()
    val maxX = (map.bounds.east * cosLat).toFloat()
    val minY = (-map.bounds.north).toFloat()
    val maxY = (-map.bounds.south).toFloat()
    val width = max(maxX - minX, 1e-4f)
    val height = max(maxY - minY, 1e-4f)
    val center = Offset((minX + maxX) / 2, (minY + maxY) / 2)

    fun project(lon: Double, lat: Double) = Offset((lon * cosLat).toFloat(), (-lat).toFloat())
}

/** Zoom and pan of the map, kept across recompositions and animated when focusing a station. */
@Stable
class GeoMapState {
    var zoom by mutableFloatStateOf(1f)
        internal set
    var pan by mutableStateOf(Offset.Zero)
        internal set
    internal var viewport by mutableStateOf(Size.Zero)
    internal var fitScale = 1f
    internal var worldCenter = Offset.Zero

    fun reset() {
        zoom = 1f
        pan = Offset.Zero
    }

    internal fun toScreen(world: Offset): Offset {
        val s = fitScale * zoom
        return Offset(
            (world.x - worldCenter.x) * s + viewport.width / 2 + pan.x,
            (world.y - worldCenter.y) * s + viewport.height / 2 + pan.y,
        )
    }

    internal fun zoomAround(focus: Offset, factor: Float) {
        val newZoom = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val applied = newZoom / zoom
        val center = Offset(viewport.width / 2, viewport.height / 2)
        // Keep the point under the fingers still while zooming.
        pan = (pan + center - focus) * applied + focus - center
        zoom = newZoom
    }

    /** Animates so that [world] is centred at [targetZoom]. */
    suspend fun focusOn(world: Offset, targetZoom: Float = 6f) {
        val startZoom = zoom
        val startPan = pan
        val endZoom = targetZoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val endPan = (worldCenter - world) * (fitScale * endZoom)
        val progress = Animatable(0f)
        progress.animateTo(1f, tween(450)) {
            zoom = startZoom + (endZoom - startZoom) * value
            pan = startPan + (endPan - startPan) * value
        }
    }

    /** Centres the map on [station] of [map]. */
    suspend fun focusOnStation(map: CityMap, station: StationSummary, targetZoom: Float = 6f) =
        focusOn(GeoProjection(map).project(station.lon, station.lat), targetZoom)

    companion object {
        const val MIN_ZOOM = 0.6f
        const val MAX_ZOOM = 60f
    }
}

@Composable
fun rememberGeoMapState(): GeoMapState = remember { GeoMapState() }

/**
 * Offline geographic metro map drawn from the bundled line geometry. Supports pinch zoom,
 * pan, double-tap zoom, station tap, line highlight and station highlight. Draws only
 * local data; no tiles, no network.
 */
@Composable
fun GeographicMap(
    map: CityMap,
    contentDescription: String,
    modifier: Modifier = Modifier,
    state: GeoMapState = rememberGeoMapState(),
    selectedLineId: String? = null,
    highlightedStationId: String? = null,
    onStationClick: (StationSummary) -> Unit = {},
) {
    val projection = remember(map) { GeoProjection(map) }
    val paths = remember(map) {
        map.lines.map { line ->
            val path = Path()
            line.paths.forEach { pts ->
                for (i in 0 until pts.size / 2) {
                    val p = projection.project(pts[2 * i], pts[2 * i + 1])
                    if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
            }
            Triple(line.id, Color(line.colour.toInt()), path)
        }
    }
    val stationPoints = remember(map) { map.stations.map { it to projection.project(it.lon, it.lat) } }
    val lineColour = remember(map) { map.lines.associate { it.id to Color(it.colour.toInt()) } }

    val density = LocalDensity.current
    val lineWidthPx = with(density) { 4.dp.toPx() }
    val stationRadiusPx = with(density) { 3.5.dp.toPx() }
    val interchangeRadiusPx = with(density) { 5.5.dp.toPx() }
    val tapSlopPx = with(density) { 24.dp.toPx() }
    val labelGapPx = with(density) { 6.dp.toPx() }

    val textMeasurer = rememberTextMeasurer(cacheSize = 256)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surface = MaterialTheme.colorScheme.surface
    val highlight = MaterialTheme.colorScheme.tertiary
    val labelStyle = TextStyle(fontSize = 11.sp, color = onSurface, fontWeight = FontWeight.Medium)
    val labelCache = remember(map, labelStyle) { HashMap<String, TextLayoutResult>() }

    Canvas(
        modifier = modifier
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(map) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    state.pan += pan
                    if (zoom != 1f) state.zoomAround(centroid, zoom)
                }
            }
            .pointerInput(map) {
                detectTapGestures(
                    onDoubleTap = { state.zoomAround(it, 2f) },
                    onTap = { tap ->
                        stationPoints
                            .map { (st, w) -> st to state.toScreen(w) }
                            .minByOrNull { (_, s) -> hypot(s.x - tap.x, s.y - tap.y) }
                            ?.takeIf { (_, s) -> hypot(s.x - tap.x, s.y - tap.y) <= tapSlopPx }
                            ?.let { onStationClick(it.first) }
                    },
                )
            },
    ) {
        state.viewport = size
        state.worldCenter = projection.center
        state.fitScale = 0.92f * min(size.width / projection.width, size.height / projection.height)
        val scale = state.fitScale * state.zoom

        drawRect(surface)
        withTransform({
            translate(size.width / 2 + state.pan.x, size.height / 2 + state.pan.y)
            scale(scale, scale, pivot = Offset.Zero)
            translate(-projection.center.x, -projection.center.y)
        }) {
            paths.forEach { (id, colour, path) ->
                val dimmed = selectedLineId != null && id != selectedLineId
                drawPath(
                    path = path,
                    color = if (dimmed) colour.copy(alpha = 0.18f) else colour,
                    style = Stroke(width = lineWidthPx / scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }

        val showAllLabels = state.zoom >= 3.5f
        val showInterchangeLabels = state.zoom >= 1.6f
        stationPoints.forEach { (st, world) ->
            val p = state.toScreen(world)
            if (p.x < -50 || p.y < -50 || p.x > size.width + 50 || p.y > size.height + 50) return@forEach
            val onSelected = selectedLineId == null || selectedLineId in st.lineIds
            val alpha = if (onSelected) 1f else 0.25f
            val r = if (st.isInterchange) interchangeRadiusPx else stationRadiusPx
            val ring = if (st.isInterchange) onSurface else (st.lineIds.firstOrNull()?.let { lineColour[it] } ?: onSurface)
            drawCircle(surface.copy(alpha = alpha), r, p)
            drawCircle(ring.copy(alpha = alpha), r, p, style = Stroke(width = r * 0.45f))
            if (st.id == highlightedStationId) {
                drawCircle(highlight, r * 2.4f, p, style = Stroke(width = r * 0.6f))
            }
            val labelled = st.id == highlightedStationId || (onSelected && (showAllLabels || (showInterchangeLabels && st.isInterchange)))
            if (labelled) {
                val layout = labelCache.getOrPut(st.id) { textMeasurer.measure(st.name, labelStyle) }
                val topLeft = Offset(p.x + r + labelGapPx / 2, p.y - layout.size.height / 2f)
                drawRect(surface.copy(alpha = 0.75f), topLeft, Size(layout.size.width.toFloat(), layout.size.height.toFloat()))
                drawText(layout, topLeft = topLeft)
            }
        }
    }
}
