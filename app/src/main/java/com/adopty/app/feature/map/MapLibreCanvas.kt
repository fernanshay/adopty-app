package com.adopty.app.feature.map

import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.adopty.app.BuildConfig
import com.adopty.app.R
import com.adopty.app.domain.model.GeoPoint
import com.adopty.app.ui.theme.MapAdoptionMarker
import com.adopty.app.ui.theme.MapFoundMarker
import com.adopty.app.ui.theme.MapLostMarker
import com.adopty.app.ui.theme.MapUserDot
import com.adopty.app.ui.theme.White
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/**
 * Mapa de OpenStreetMap dibujado con MapLibre Native (spec 03). Solo pinta marcadores y avisa los toques; no decide nada.
 * La posición de la cámara se guarda para recuperarla al volver a la pestaña; [camera] solo la mueve cuando trae un
 * pedido nuevo.
 */
@Composable
fun MapLibreCanvas(
    cases: List<MapCase>,
    selectedKey: String?,
    userLocation: GeoPoint?,
    camera: MapCameraTarget,
    onMarkerClick: (String) -> Unit,
    onMapClick: () -> Unit,
    onLoadFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    val currentOnLoadFailed by rememberUpdatedState(onLoadFailed)

    // Latitud, longitud y zoom de la última posición.
    var savedCamera by rememberSaveable { mutableStateOf<DoubleArray?>(null) }
    var appliedRequest by rememberSaveable { mutableIntStateOf(0) }

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    val youAreHere = stringResource(R.string.map_you_are_here)
    val touchRadius = with(density) { TOUCH_RADIUS.toPx() }

    val mapView = remember {
        MapLibre.getInstance(context)
        val start = savedCamera
        val position = CameraPosition.Builder()
            .target(if (start != null) LatLng(start[0], start[1]) else camera.point.toLatLng())
            .zoom(start?.get(2) ?: DEFAULT_ZOOM)
            .build()
        // textureMode: la vista se puede animar y superponer con Compose sin parpadeos.
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true).camera(position))
    }

    DisposableEffect(mapView, lifecycle) {
        mapView.onCreate(null)
        mapView.addOnDidFailLoadingMapListener { currentOnLoadFailed() }
        mapView.getMapAsync { ready ->
            // La atribución la dibuja la pantalla, siempre visible (MAP_CA11).
            ready.uiSettings.isLogoEnabled = false
            ready.uiSettings.isAttributionEnabled = false
            ready.uiSettings.isRotateGesturesEnabled = false
            ready.uiSettings.isTiltGesturesEnabled = false
            ready.addOnCameraIdleListener {
                val position = ready.cameraPosition
                position.target?.let { savedCamera = doubleArrayOf(it.latitude, it.longitude, position.zoom) }
            }
            ready.addOnMapClickListener { point ->
                val screen = ready.projection.toScreenLocation(point)
                val area = RectF(
                    screen.x - touchRadius,
                    screen.y - touchRadius,
                    screen.x + touchRadius,
                    screen.y + touchRadius,
                )
                val key = ready.queryRenderedFeatures(area, LAYER_CASES).firstOrNull()?.getStringProperty(PROPERTY_KEY)
                if (key != null) currentOnMarkerClick(key) else currentOnMapClick()
                true
            }
            map = ready
            ready.setStyle(Style.Builder().fromUri(BuildConfig.MAP_STYLE_URL)) { loaded ->
                loaded.addMapLayers(youAreHere)
                style = loaded
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            // Al salir de la pestaña la actividad sigue viva: hay que cerrar el mapa a mano.
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            map = null
            style = null
            mapView.onDestroy()
        }
    }

    LaunchedEffect(style, cases, selectedKey) {
        style?.getSourceAs<GeoJsonSource>(SOURCE_CASES)?.setGeoJson(
            FeatureCollection.fromFeatures(cases.map { it.toFeature(selected = it.key == selectedKey) }),
        )
    }
    LaunchedEffect(style, userLocation) {
        val features = listOfNotNull(userLocation?.let { Feature.fromGeometry(it.toGeoJson()) })
        style?.getSourceAs<GeoJsonSource>(SOURCE_USER)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }
    LaunchedEffect(map, camera) {
        val ready = map ?: return@LaunchedEffect
        if (camera.requestId != appliedRequest) {
            appliedRequest = camera.requestId
            ready.animateCamera(CameraUpdateFactory.newLatLngZoom(camera.point.toLatLng(), USER_ZOOM))
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun Style.addMapLayers(youAreHere: String) {
    addSource(GeoJsonSource(SOURCE_USER))
    addLayer(
        CircleLayer("map-user-halo", SOURCE_USER).withProperties(
            PropertyFactory.circleRadius(16f),
            PropertyFactory.circleColor(MapUserDot.toArgb()),
            PropertyFactory.circleOpacity(0.2f),
        ),
    )
    addLayer(
        CircleLayer("map-user-dot", SOURCE_USER).withProperties(
            PropertyFactory.circleRadius(7f),
            PropertyFactory.circleColor(MapUserDot.toArgb()),
            PropertyFactory.circleStrokeWidth(3f),
            PropertyFactory.circleStrokeColor(White.toArgb()),
        ),
    )
    addLayer(
        SymbolLayer("map-user-label", SOURCE_USER).withProperties(
            PropertyFactory.textField(youAreHere),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")), // incluida en los estilos de OpenFreeMap
            PropertyFactory.textSize(11f),
            PropertyFactory.textOffset(arrayOf(0f, 1.8f)),
            PropertyFactory.textColor(MapUserDot.toArgb()),
            PropertyFactory.textHaloColor(White.toArgb()),
            PropertyFactory.textHaloWidth(2f),
            PropertyFactory.textAllowOverlap(true),
        ),
    )

    addSource(GeoJsonSource(SOURCE_CASES))
    addLayer(
        CircleLayer(LAYER_CASES, SOURCE_CASES).withProperties(
            PropertyFactory.circleRadius(
                Expression.switchCase(
                    Expression.get(PROPERTY_SELECTED), Expression.literal(16f),
                    Expression.literal(11f),
                ),
            ),
            PropertyFactory.circleColor(
                Expression.match(
                    Expression.get(PROPERTY_TYPE),
                    color(MapAdoptionMarker),
                    Expression.stop(MapCaseType.LOST.name, color(MapLostMarker)),
                    Expression.stop(MapCaseType.FOUND.name, color(MapFoundMarker)),
                ),
            ),
            PropertyFactory.circleStrokeWidth(3f),
            PropertyFactory.circleStrokeColor(White.toArgb()),
        ),
    )
}

private fun color(value: Color): Expression = Expression.color(value.toArgb())

private fun MapCase.toFeature(selected: Boolean): Feature = Feature.fromGeometry(point.toGeoJson()).apply {
    addStringProperty(PROPERTY_KEY, key)
    addStringProperty(PROPERTY_TYPE, type.name)
    addBooleanProperty(PROPERTY_SELECTED, selected)
}

private fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

/** GeoJSON usa el orden longitud, latitud. */
private fun GeoPoint.toGeoJson(): Point = Point.fromLngLat(longitude, latitude)

private const val SOURCE_CASES = "map-cases-source"
private const val SOURCE_USER = "map-user-source"
private const val LAYER_CASES = "map-cases"
private const val PROPERTY_KEY = "key"
private const val PROPERTY_TYPE = "type"
private const val PROPERTY_SELECTED = "selected"
private const val DEFAULT_ZOOM = 13.0
private const val USER_ZOOM = 14.0
private val TOUCH_RADIUS = 20.dp
