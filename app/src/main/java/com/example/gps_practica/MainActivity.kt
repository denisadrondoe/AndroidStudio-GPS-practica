package com.example.gps_practica

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.os.Looper //pt a specifica pe ce thread vin update-urile de locatie
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent //pentru a seta UI -ul cu jetpack compose in setContent{}
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.location.* // pachetul FusedLocationProvider (pentru locatie)
import org.osmdroid.config.Configuration //biblioteca osmdroid
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint //un punct pe harta (lat, lon)
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker //pin pe harta
import org.osmdroid.views.overlay.Polyline //linia pe harta
import com.example.gps_practica.ui.theme.GPSPracticaTheme

import android.graphics.Bitmap //importuri pentru a desena bulinele cu index pe harta
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.ui.Alignment

import okhttp3.OkHttpClient
import okhttp3.Request
import androidx.compose.foundation.layout.Box
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.views.overlay.MapEventsOverlay
import org.json.JSONObject
class MainActivity : ComponentActivity() { //clasa principala a aplicatiei, "ecranul" aplicatiei. Android are mai multe tipuri de Activity-uri( printre care si ComponentActivity) Pe scurt: e clasa părinte din care moștenești ca să ai un ecran pe care rulează logica ta.

    override fun onCreate(savedInstanceState: Bundle?) { //metoda chemata. Budle este folosit pentru a sallva si restaura starea aplicatiei
        super.onCreate(savedInstanceState)  //super.oncreate se refera la clasa parinte ComponentActivity si ii spune acesteia sa faca initializarile de baza ale unui ecran inainte sa incep eu logica mea

        // Initializam osmdroid, incarc configurarea osmdroid, setarile globale pentru harta
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))

        setContent {
            //porneste UI-ul Compose
            GPSPracticaTheme { //tema aplicatiei
                Column(modifier = Modifier.fillMaxSize()) {
                    MapTopBar() // bara de meniu
                    MapScreen(
                        modifier = Modifier.weight(1f) // ocupă tot spațiul rămas
                    )
                }

            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    locationViewModel: LocationViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel()
) {
    //cererea de permisiune pentru locatia exacta
    val context = LocalContext.current
    val permissionState = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)

    LaunchedEffect(Unit) {
        permissionState.launchPermissionRequest()
    }

    val allLocations: List<LocationEntity> by locationViewModel.allLocations.observeAsState(emptyList())

    // Setările din SettingsViewModel
    val minDistance = settingsViewModel.minDistanceMeters.value

    // State pentru construirea rutei manuale
    var isBuildingRoute by remember { mutableStateOf(false) }
    var customRoutePoints by remember { mutableStateOf(listOf<GeoPoint>()) }
    var savedManualRoutePoints by remember { mutableStateOf(listOf<GeoPoint>()) }

    Box(modifier = modifier ) { //folosim modifier-ul primit, nu fillMaxSize
        AndroidView(
            modifier = Modifier.fillMaxSize(), // harta umple doar spațiul Box-ului
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    controller.setZoom(18.0)
                    overlays.clear()
                }
            },
            update = { mapView ->
                mapView.overlays.clear()

                // ================= RUTA DIN DB (allLocations) =================
                if (allLocations.isNotEmpty()) { //afisarea locatiilor din DB
                    //transforma locatiile din baza de date in geoPoint
                    val geoPoints = allLocations.map { GeoPoint(it.latitude, it.longitude) }
                    //adaugam markere numerotate pentru fiecare locatie din data base
                    allLocations.forEachIndexed { index, loc ->
                        val point = GeoPoint(loc.latitude, loc.longitude)
                        val marker = Marker(mapView).apply {
                            position = point
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = BitmapDrawable(context.resources, createNumberedMarker(context, index + 1, Color.BLUE))
                            title = "Al ${index + 1}-lea punct"
                        }
                        mapView.overlays.add(marker)
                    }

                    // Centrare doar dacă nu construim ruta manuală
                    if (!isBuildingRoute && geoPoints.isNotEmpty()) {
                        mapView.controller.setCenter(geoPoints.last())
                    }

                    // OSRM pentru ruta DB
                    if (allLocations.size > 1) {
                        val coordinates = geoPoints.joinToString(";") { "${it.longitude},${it.latitude}" }
                        val url = "https://router.project-osrm.org/route/v1/driving/$coordinates?overview=full&geometries=geojson&steps=true&continue_straight=true"

                        val client = OkHttpClient()
                        val request = Request.Builder().url(url).build()
                        client.newCall(request).enqueue(object : okhttp3.Callback {
                            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                                val json = response.body?.string()
                                if (json != null) {
                                    try {
                                        val jsonObject = JSONObject(json)
                                        val routes = jsonObject.getJSONArray("routes")
                                        if (routes.length() > 0) {
                                            val geometry = routes.getJSONObject(0).getJSONObject("geometry")
                                            val coords = geometry.getJSONArray("coordinates")
                                            val routePoints = mutableListOf<GeoPoint>()
                                            for (i in 0 until coords.length()) {
                                                val coord = coords.getJSONArray(i)
                                                val lon = coord.getDouble(0)
                                                val lat = coord.getDouble(1)
                                                routePoints.add(GeoPoint(lat, lon))
                                            }
                                            (context as ComponentActivity).runOnUiThread {
                                                val polyline = Polyline().apply {
                                                    setPoints(routePoints)
                                                    outlinePaint.color = Color.BLUE
                                                    outlinePaint.strokeWidth = 10f
                                                }
                                                mapView.overlays.add(polyline)
                                                mapView.invalidate()
                                            }
                                        }
                                    } catch (e: Exception) { e.printStackTrace() }
                                }
                            }

                            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) { e.printStackTrace() }
                        })
                    }
                }

                // ================= RUTA MANUALA =================
                if (isBuildingRoute) { //traseu manual
                    // Tap pentru adaugare punct manual
                    val mapEventsReceiver = object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                            if (p != null) {
                                customRoutePoints = customRoutePoints + p
                                mapView.invalidate()
                            }
                            return true
                        }

                        override fun longPressHelper(p: GeoPoint?) = false
                    }
                    mapView.overlays.add(MapEventsOverlay(mapEventsReceiver))

                    // Afisare puncte manuale si linie verde
                    if (customRoutePoints.isNotEmpty()) {
                        val polyline = Polyline().apply {
                            setPoints(customRoutePoints)
                            outlinePaint.color = Color.GREEN
                            outlinePaint.strokeWidth = 8f
                        }
                        mapView.overlays.add(polyline)

                        customRoutePoints.forEachIndexed { index, point ->
                            val marker = Marker(mapView).apply {
                                position = point
                                title = "Punct Manual ${index + 1}"
                            }
                            mapView.overlays.add(marker)
                        }
                    }
                }

                // Afisare traseu manual salvat (dupa terminarea desenarii)
                if (!isBuildingRoute && savedManualRoutePoints.size > 1) {
                    val polyline = Polyline().apply {
                        setPoints(savedManualRoutePoints)
                        outlinePaint.color = Color.GREEN
                        outlinePaint.strokeWidth = 8f
                    }
                    //mapView.overlays.clear() // sterge vechile linii
                    mapView.overlays.add(polyline)

                    savedManualRoutePoints.forEachIndexed { index, point ->
                        val marker = Marker(mapView).apply {
                            position = point
                            title = "Punct Salvat ${index + 1}"
                        }
                        mapView.overlays.add(marker)
                    }

                    // OSRM pentru traseu manual
                    val coordinates = savedManualRoutePoints.joinToString(";") { "${it.longitude},${it.latitude}" }
                    //val url = "https://router.project-osrm.org/route/v1/driving/$coordinates?overview=full&geometries=geojson"
                    val url = "https://router.project-osrm.org/route/v1/driving/$coordinates?overview=full&geometries=geojson&steps=true&continue_straight=true"

                    val client = OkHttpClient()
                    val request = Request.Builder().url(url).build()
                    client.newCall(request).enqueue(object : okhttp3.Callback {
                        override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                            val json = response.body?.string()
                            if (json != null) {
                                try {
                                    val jsonObject = JSONObject(json)
                                    val routes = jsonObject.getJSONArray("routes")
                                    if (routes.length() > 0) {
                                        val geometry = routes.getJSONObject(0).getJSONObject("geometry")
                                        val coords = geometry.getJSONArray("coordinates")
                                        val routePoints = mutableListOf<GeoPoint>()
                                        for (i in 0 until coords.length()) {
                                            val coord = coords.getJSONArray(i)
                                            val lon = coord.getDouble(0)
                                            val lat = coord.getDouble(1)
                                            routePoints.add(GeoPoint(lat, lon))
                                        }
                                        (context as ComponentActivity).runOnUiThread {
                                            val polyline = Polyline().apply {
                                                setPoints(routePoints)
                                                outlinePaint.color = Color.GREEN
                                                outlinePaint.strokeWidth = 8f
                                            }
                                            mapView.overlays.add(polyline)
                                            mapView.invalidate()
                                        }
                                    }
                                } catch (e: Exception) { e.printStackTrace() }
                            }
                        }

                        override fun onFailure(call: okhttp3.Call, e: java.io.IOException) { e.printStackTrace() }
                    })
                }

                mapView.invalidate()
            }
        )


        // Butonul deasupra hărții
        Column(modifier = Modifier.align(Alignment.TopCenter)) {
            Row {
                Button(onClick = {
                    if (isBuildingRoute) {
                        // Terminăm desenarea -> salvăm punctele și cerem ruta OSRM
                        savedManualRoutePoints = customRoutePoints
                        customRoutePoints = emptyList()
                    } else {
                        // Începem un traseu nou -> resetăm punctele salvate
                        savedManualRoutePoints = emptyList()
                    }
                    isBuildingRoute = !isBuildingRoute
                }) {
                    Text(if (isBuildingRoute) "Termină construirea rutei" else "Construiește rută")
                }
            }
        }
    }

    if (permissionState.status is PermissionStatus.Granted && !isBuildingRoute) { //startlocationupdate
        StartLocationUpdates(context, locationViewModel, settingsViewModel)
    }
}

fun createNumberedMarker(context: Context, number: Int, circleColor: Int): Bitmap {
    val size = 80
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paintCircle = Paint().apply {
        color = circleColor
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    val paintText = Paint().apply {
        color = Color.WHITE
        textSize = 30f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paintCircle)

    val textY = size / 2f - (paintText.descent() + paintText.ascent()) / 2
    canvas.drawText(number.toString(), size / 2f, textY, paintText)

    return bitmap
}
@Suppress("MissingPermission")
@Composable
fun StartLocationUpdates(
    context: Context,
    locationViewModel: LocationViewModel,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    var lastSavedLocation by remember { mutableStateOf<android.location.Location?>(null) }

    val minDistance = settingsViewModel.minDistanceMeters.value

    val deviceIds by locationViewModel.deviceIds.observeAsState(emptyList())
    val currentDeviceId = deviceIds.firstOrNull() ?: 1 // fallback

    LaunchedEffect(minDistance) { //incepe monitorizarea locatiei
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context) //ofera locatia device-ului

        val locationRequest = LocationRequest.Builder(  //cererea de locatie
            Priority.PRIORITY_HIGH_ACCURACY,
            1000L //1 sec
        ).setMinUpdateDistanceMeters(minDistance)
            .build()

        fusedLocationClient.requestLocationUpdates( //cererea de update-uri de locatie
            locationRequest,
            object : LocationCallback() {  //location callback va fi apelata de fiecare data cand exista o noua locatie
                override fun onLocationResult(result: LocationResult) {

                    result.locations.forEach { location ->  //procesarea rezultatelor
                        val shouldSave = lastSavedLocation == null ||
                                lastSavedLocation!!.distanceTo(location) > minDistance


                        if (shouldSave) {
                            val currentDateTime = java.text.SimpleDateFormat(
                                "yyyy-MM-dd HH:mm:ss",
                                java.util.Locale.getDefault()
                            ).format(java.util.Date())

                            locationViewModel.addLocation(
                                latitude = location.latitude,
                                longitude = location.longitude,
                                timestamp = currentDateTime,
                                deviceId = currentDeviceId
                            )
                            lastSavedLocation = location
                        }
                    }
                }
            },
            Looper.getMainLooper()


        )
    }
}