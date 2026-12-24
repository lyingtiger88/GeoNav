package com.geonav.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.tile.TileOperation
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private val Bg = Color(0xFF081426)
private val Panel = Color(0xF2111F34)
private val Panel2 = Color(0xFF192A42)
private val Cyan = Color(0xFF00D9F5)
private val Mint = Color(0xFF62D8C7)
private val Muted = Color(0xFF9BAEC5)
private val Txt = Color(0xFFF3F7FC)
private const val MAP_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private val DEFAULT_LAT = 35.6892
private val DEFAULT_LON = 51.3890

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(applicationContext)
        setContent { GeoNav() }
    }
}

private enum class WorkspaceTool(val title: String) {
    TRIP("برنامه‌ریزی سفر"),
    ROUTE("مسیریابی"),
    CHECKLIST("چک‌لیست سفر"),
    PLACES("مکان‌های ذخیره‌شده")
}

private data class WeatherInfo(
    val latitude: Double,
    val longitude: Double,
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val wind: Double,
    val precipitation: Double,
    val code: Int,
    val description: String,
    val icon: String
) {
    val mapLabel: String get() = "$icon ${temperature.toInt()}°"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeoNav() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var weatherVisible by rememberSaveable { mutableStateOf(true) }
    var selectedTool by remember { mutableStateOf<WorkspaceTool?>(null) }
    val openTools = remember { mutableStateListOf<WorkspaceTool>() }
    var mapObject by remember { mutableStateOf<MapLibreMap?>(null) }
    var weather by remember { mutableStateOf<WeatherInfo?>(null) }
    var loadingWeather by remember { mutableStateOf(false) }
    var weatherError by remember { mutableStateOf<String?>(null) }
    var mapStatus by remember { mutableStateOf("در حال بارگذاری نقشه…") }
    var mapTransferState by remember { mutableStateOf(MapTransferState()) }
    var transferPanelExpanded by rememberSaveable { mutableStateOf(true) }

    fun recordTransfer(event: MapTransferEvent) {
        mapTransferState = mapTransferState.record(event)
    }
    var selectedLat by rememberSaveable { mutableDoubleStateOf(DEFAULT_LAT) }
    var selectedLon by rememberSaveable { mutableDoubleStateOf(DEFAULT_LON) }

    fun loadWeather(lat: Double, lon: Double) {
        selectedLat = lat
        selectedLon = lon
        scope.launch {
            loadingWeather = true
            weatherError = null
            recordTransfer(MapTransferEvent(MapTransferEventType.INFO, "Open-Meteo: شروع درخواست آب‌وهوا برای %.4f, %.4f".format(Locale.US, lat, lon)))
            try {
                weather = fetchWeather(lat, lon)
                recordTransfer(MapTransferEvent(MapTransferEventType.INFO, "Open-Meteo: پاسخ دریافت و داده‌ها با موفقیت خوانده شد"))
            } catch (e: Exception) {
                weatherError = "دریافت اطلاعات هواشناسی ممکن نشد"
                recordTransfer(MapTransferEvent(MapTransferEventType.WEATHER_FAILED, "Open-Meteo: خطا در اتصال یا دریافت داده: ${e.message?.take(100) ?: "unknown"}"))
            } finally {
                loadingWeather = false
            }
        }
    }

    LaunchedEffect(mapObject) {
        if (mapObject != null && weather == null) loadWeather(selectedLat, selectedLon)
    }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            val location = lastKnownLocation(context)
            if (location != null) {
                mapObject?.animateCamera(
                    org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(
                        LatLng(location.latitude, location.longitude), 13.5
                    )
                )
                loadWeather(location.latitude, location.longitude)
            }
        }
    }

    fun locateMe() {
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            val location = lastKnownLocation(context)
            if (location != null) {
                mapObject?.animateCamera(
                    org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(
                        LatLng(location.latitude, location.longitude), 13.5
                    )
                )
                loadWeather(location.latitude, location.longitude)
            } else {
                weatherError = "موقعیت فعلی هنوز در دسترس نیست"
            }
        } else {
            locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, secondary = Mint, background = Bg, surface = Panel, onBackground = Txt, onSurface = Txt)) {
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            LaunchedEffect(drawerOpen) {
                if (drawerOpen) drawerState.open() else drawerState.close()
            }
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = Panel2, drawerContentColor = Txt) {
                        Spacer(Modifier.height(20.dp))
                        Text("GeoNav", modifier = Modifier.padding(horizontal = 22.dp), fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = Cyan)
                        Text("ابزارهای نقشه و سفر", modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp), color = Muted, fontSize = 11.sp)
                        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Color(0xFF30435B))
                        NavigationDrawerItem(
                            label = { Text("نقشه اصلی") },
                            selected = selectedTool == null,
                            onClick = { selectedTool = null; drawerOpen = false },
                            icon = { Icon(Icons.Default.Map, null) },
                            colors = drawerColors()
                        )
                        NavigationDrawerItem(
                            label = { Text("برنامه‌ریزی سفر") },
                            selected = selectedTool == WorkspaceTool.TRIP,
                            onClick = { openTool(WorkspaceTool.TRIP, openTools) { selectedTool = it }; drawerOpen = false },
                            icon = { Icon(Icons.Default.Luggage, null) },
                            colors = drawerColors()
                        )
                        NavigationDrawerItem(
                            label = { Text("مسیریابی") },
                            selected = selectedTool == WorkspaceTool.ROUTE,
                            onClick = { openTool(WorkspaceTool.ROUTE, openTools) { selectedTool = it }; drawerOpen = false },
                            icon = { Icon(Icons.Default.Route, null) },
                            colors = drawerColors()
                        )
                        NavigationDrawerItem(
                            label = { Text("چک‌لیست سفر") },
                            selected = selectedTool == WorkspaceTool.CHECKLIST,
                            onClick = { openTool(WorkspaceTool.CHECKLIST, openTools) { selectedTool = it }; drawerOpen = false },
                            icon = { Icon(Icons.Default.Checklist, null) },
                            colors = drawerColors()
                        )
                        NavigationDrawerItem(
                            label = { Text("مکان‌های ذخیره‌شده") },
                            selected = selectedTool == WorkspaceTool.PLACES,
                            onClick = { openTool(WorkspaceTool.PLACES, openTools) { selectedTool = it }; drawerOpen = false },
                            icon = { Icon(Icons.Default.Bookmark, null) },
                            colors = drawerColors()
                        )
                        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Color(0xFF30435B))
                        NavigationDrawerItem(
                            label = { Text("نمایش آب‌وهوا روی نقشه") },
                            selected = weatherVisible,
                            onClick = { weatherVisible = !weatherVisible; drawerOpen = false },
                            icon = { Icon(Icons.Default.Cloud, null) },
                            badge = { Text(if (weatherVisible) "روشن" else "خاموش", color = if (weatherVisible) Mint else Muted, fontSize = 10.sp) },
                            colors = drawerColors()
                        )
                        NavigationDrawerItem(
                            label = { Text("موقعیت من") },
                            selected = false,
                            onClick = { locateMe(); drawerOpen = false },
                            icon = { Icon(Icons.Default.MyLocation, null) },
                            colors = drawerColors()
                        )
                        Spacer(Modifier.height(20.dp))
                    }
                },
                gesturesEnabled = true
            ) {
                Box(Modifier.fillMaxSize().background(Bg)) {
                    MapCanvas(
                        weatherLabel = if (weatherVisible) weather?.mapLabel else null,
                        weatherLat = weather?.latitude ?: selectedLat,
                        weatherLon = weather?.longitude ?: selectedLon,
                        onMapReady = { mapObject = it },
                        onMapStatus = { mapStatus = it },
                        onTransferEvent = { recordTransfer(it) },
                        onMapTap = { lat, lon -> loadWeather(lat, lon) }
                    )

                    if (mapStatus != "نقشه آماده است") {
                        Surface(
                            color = Panel,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.align(Alignment.Center).padding(20.dp)
                        ) {
                            Text(mapStatus, color = Txt, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                        }
                    }

                    Column(Modifier.fillMaxSize()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = Panel, shape = RoundedCornerShape(15.dp), shadowElevation = 8.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { drawerOpen = true }) { Icon(Icons.Default.Menu, "منو", tint = Txt) }
                                    Column(Modifier.padding(end = 14.dp)) {
                                        Text("GeoNav", color = Txt, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                                        Text("نقشه زنده", color = Muted, fontSize = 10.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(color = Panel, shape = CircleShape, shadowElevation = 8.dp) {
                                IconButton(onClick = { locateMe() }) { Icon(Icons.Default.MyLocation, "موقعیت من", tint = Cyan) }
                            }
                        }

                        MapTransferPanel(
                            state = mapTransferState,
                            expanded = transferPanelExpanded,
                            onToggle = { transferPanelExpanded = !transferPanelExpanded },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )

                        if (openTools.isNotEmpty()) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                openTools.toList().forEach { tool ->
                                    Surface(
                                        color = if (selectedTool == tool) Color(0xFF164255) else Panel,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.clickable { selectedTool = tool }
                                    ) {
                                        Row(Modifier.padding(start = 11.dp, end = 5.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(tool.title, color = if (selectedTool == tool) Cyan else Txt, fontSize = 11.sp)
                                            IconButton(
                                                onClick = {
                                                    openTools.remove(tool)
                                                    if (selectedTool == tool) selectedTool = openTools.lastOrNull()
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) { Icon(Icons.Default.Close, "بستن", tint = Muted, modifier = Modifier.size(14.dp)) }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        if (selectedTool == null) {
                            WeatherOverlay(
                                weather = weather,
                                loading = loadingWeather,
                                error = weatherError,
                                visible = weatherVisible,
                                onRefresh = { loadWeather(selectedLat, selectedLon) },
                                modifier = Modifier.align(Alignment.Start).padding(start = 12.dp, bottom = 14.dp)
                            )
                        } else {
                            WorkspacePanel(
                                tool = selectedTool!!,
                                onClose = {
                                    openTools.remove(selectedTool)
                                    selectedTool = openTools.lastOrNull()
                                },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(bottom = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun drawerColors() = NavigationDrawerItemDefaults.colors(
    selectedContainerColor = Color(0xFF164255),
    selectedTextColor = Cyan,
    selectedIconColor = Cyan,
    unselectedTextColor = Txt,
    unselectedIconColor = Muted
)

private fun openTool(tool: WorkspaceTool, tools: MutableList<WorkspaceTool>, select: (WorkspaceTool) -> Unit) {
    if (!tools.contains(tool)) tools.add(tool)
    select(tool)
}

@Composable
private fun MapCanvas(
    weatherLabel: String?,
    weatherLat: Double,
    weatherLon: Double,
    onMapReady: (MapLibreMap) -> Unit,
    onMapStatus: (String) -> Unit,
    onTransferEvent: (MapTransferEvent) -> Unit,
    onMapTap: (Double, Double) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestTap by rememberUpdatedState(onMapTap)
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapView by remember { mutableStateOf<MapView?>(null) }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            MapView(ctx).also { view ->
                mapView = view
                view.onCreate(null)
                view.addOnDidFinishLoadingMapListener {
                    onMapStatus("نقشه آماده است")
                    onTransferEvent(MapTransferEvent(MapTransferEventType.INFO, "MapLibre: بارگذاری نقشه کامل شد"))
                }
                view.addOnDidFailLoadingMapListener { error ->
                    onMapStatus("بارگذاری نقشه ناموفق بود: ${error.take(100)}")
                    onTransferEvent(MapTransferEvent(MapTransferEventType.FAILED, "MapLibre: خطای بارگذاری نقشه: ${error.take(140)}"))
                }
                view.addOnTileActionListener { operation, x, y, z, _, _, sourceId ->
                    val tile = "tile $z/$x/$y [$sourceId]"
                    when (operation) {
                        TileOperation.RequestedFromNetwork -> onTransferEvent(MapTransferEvent(MapTransferEventType.NETWORK_REQUEST, "شبکه: درخواست $tile"))
                        TileOperation.LoadFromNetwork -> onTransferEvent(MapTransferEvent(MapTransferEventType.NETWORK_LOADED, "دریافت موفق از شبکه: $tile"))
                        TileOperation.RequestedFromCache -> onTransferEvent(MapTransferEvent(MapTransferEventType.CACHE_REQUEST, "حافظه نهان: درخواست $tile"))
                        TileOperation.LoadFromCache -> onTransferEvent(MapTransferEvent(MapTransferEventType.CACHE_LOADED, "بارگذاری از حافظه نهان: $tile"))
                        TileOperation.Error -> onTransferEvent(MapTransferEvent(MapTransferEventType.FAILED, "خطای دریافت/پردازش $tile"))
                        TileOperation.Cancelled -> onTransferEvent(MapTransferEvent(MapTransferEventType.CANCELLED, "درخواست لغو شد: $tile"))
                        else -> Unit
                    }
                }
                view.addOnSpriteRequestedListener { id, url ->
                    onTransferEvent(MapTransferEvent(MapTransferEventType.INFO, "Sprite درخواست شد: $id"))
                }
                view.addOnSpriteLoadedListener { id, url ->
                    onTransferEvent(MapTransferEvent(MapTransferEventType.INFO, "Sprite دریافت شد: $id"))
                }
                view.addOnSpriteErrorListener { id, url ->
                    onTransferEvent(MapTransferEvent(MapTransferEventType.FAILED, "خطای دریافت Sprite: $id"))
                }
                view.getMapAsync { mapLibreMap ->
                    map = mapLibreMap
                    onMapStatus("اتصال به سرویس نقشه…")
                    onTransferEvent(MapTransferEvent(MapTransferEventType.INFO, "MapLibre: درخواست Style از OpenFreeMap"))
                    mapLibreMap.setStyle(Style.Builder().fromUri(MAP_STYLE_URL)) { style ->
                        onMapStatus("استایل نقشه دریافت شد؛ در انتظار کاشی‌ها"))
                        onTransferEvent(MapTransferEvent(MapTransferEventType.INFO, "OpenFreeMap: فایل Style دریافت و پردازش شد"))
                        val initial = weatherFeature(weatherLat, weatherLon, weatherLabel)
                        style.addSource(GeoJsonSource("geonav-weather-source", FeatureCollection.fromFeatures(if (initial == null) emptyArray() else arrayOf(initial))))
                        style.addLayer(
                            SymbolLayer("geonav-weather-label", "geonav-weather-source").withProperties(
                                PropertyFactory.textField("{label}"),
                                PropertyFactory.textSize(13f),
                                PropertyFactory.textColor("#FFFFFF"),
                                PropertyFactory.textHaloColor("#102238"),
                                PropertyFactory.textHaloWidth(2.5f),
                                PropertyFactory.textAllowOverlap(true),
                                PropertyFactory.textIgnorePlacement(true)
                            )
                        )
                        mapLibreMap.addOnMapClickListener { point ->
                            latestTap(point.latitude, point.longitude)
                            true
                        }
                        mapLibreMap.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(DEFAULT_LAT, DEFAULT_LON))
                            .zoom(11.0)
                            .build()
                        onMapReady(mapLibreMap)
                    }
                }
            }
        },
        update = { }
    )

    LaunchedEffect(weatherLabel, weatherLat, weatherLon, map) {
        val style = map?.style ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>("geonav-weather-source") ?: return@LaunchedEffect
        val feature = weatherFeature(weatherLat, weatherLon, weatherLabel)
        source.setGeoJson(FeatureCollection.fromFeatures(if (feature == null) emptyArray() else arrayOf(feature)))
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val view = mapView
        if (view == null) return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view.onDestroy()
            mapView = null
            map = null
        }
    }
}

private fun weatherFeature(lat: Double, lon: Double, label: String?): Feature? {
    if (label.isNullOrBlank()) return null
    return Feature.fromGeometry(Point.fromLngLat(lon, lat)).apply {
        addStringProperty("label", label)
    }
}

@Composable
private fun WeatherOverlay(
    weather: WeatherInfo?,
    loading: Boolean,
    error: String?,
    visible: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), shadowElevation = 10.dp, modifier = modifier.widthIn(max = 270.dp)) {
        Column(Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Cloud, null, tint = Cyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text("آب‌وهوای نقطه انتخاب‌شده", color = Txt, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onRefresh, modifier = Modifier.size(25.dp)) {
                    Icon(Icons.Default.Refresh, "به‌روزرسانی", tint = Muted, modifier = Modifier.size(16.dp))
                }
            }
            when {
                loading -> LinearProgressIndicator(Modifier.fillMaxWidth(), color = Cyan)
                weather != null -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(weather.icon, fontSize = 28.sp)
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text("${weather.temperature.toInt()}°  ·  ${weather.description}", color = Txt, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("احساس می‌شود ${weather.feelsLike.toInt()}°", color = Muted, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WeatherMetric("رطوبت", "${weather.humidity}%")
                        WeatherMetric("باد", "${weather.wind.toInt()} km/h")
                        WeatherMetric("بارش", "${weather.precipitation} mm")
                    }
                    Text(String.format(Locale.US, "%.4f, %.4f", weather.latitude, weather.longitude), color = Muted, fontSize = 9.sp, modifier = Modifier.padding(top = 7.dp))
                }
                else -> Text(error ?: "برای مشاهده وضعیت هوا، روی نقطه‌ای از نقشه بزنید.", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun WeatherMetric(label: String, value: String) {
    Column {
        Text(value, color = Txt, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Text(label, color = Muted, fontSize = 9.sp)
    }
}

@Composable
private fun WorkspacePanel(tool: WorkspaceTool, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Surface(color = Panel, shape = RoundedCornerShape(20.dp), shadowElevation = 12.dp, modifier = modifier.heightIn(max = 330.dp)) {
        Column(Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tool.title, color = Txt, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) { Icon(Icons.Default.Close, "بستن", tint = Muted) }
            }
            when (tool) {
                WorkspaceTool.TRIP -> TripWorkspace()
                WorkspaceTool.ROUTE -> RouteWorkspace()
                WorkspaceTool.CHECKLIST -> ChecklistWorkspace()
                WorkspaceTool.PLACES -> Text("مکان‌های ذخیره‌شده در مرحله بعد به پایگاه داده محلی متصل می‌شوند.", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TripWorkspace() {
    var origin by rememberSaveable { mutableStateOf("موقعیت فعلی") }
    var destination by rememberSaveable { mutableStateOf("") }
    var travelMode by rememberSaveable { mutableStateOf("خودرو") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(origin, { origin = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("مبدأ") })
        OutlinedTextField(destination, { destination = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("مقصد") })
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf("خودرو", "پیاده", "دوچرخه").forEach { mode ->
                FilterChip(selected = travelMode == mode, onClick = { travelMode = mode }, label = { Text(mode, fontSize = 10.sp) }, modifier = Modifier.padding(end = 5.dp))
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = {}, enabled = destination.isNotBlank()) { Text("ایجاد سفر") }
        }
        Text("محاسبه مسیر و زمان رسیدن پس از اتصال سرویس مسیریابی فعال می‌شود.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun RouteWorkspace() {
    Text("برای انتخاب مقصد، روی نقطه موردنظر نقشه بزنید. اتصال موتور مسیریابی در مرحله بعد اضافه می‌شود.", color = Muted, fontSize = 12.sp)
}

@Composable
private fun ChecklistWorkspace() {
    val items = remember { mutableStateListOf("بررسی آب‌وهوا", "شارژ تلفن و پاوربانک", "مدارک شناسایی", "آب و خوراکی مسیر") }
    val checked = remember { mutableStateListOf<Int>() }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items(items.size) { index ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = checked.contains(index), onCheckedChange = { value -> if (value) checked.add(index) else checked.remove(index) })
                Text(items[index], color = Txt, fontSize = 12.sp)
            }
        }
    }
}

private suspend fun fetchWeather(latitude: Double, longitude: Double): WeatherInfo = withContext(Dispatchers.IO) {
    val url = URL(
        "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m" +
            "&timezone=auto"
    )
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12000
        readTimeout = 12000
        setRequestProperty("Accept", "application/json")
    }
    try {
        if (connection.responseCode !in 200..299) error("Weather service HTTP ${connection.responseCode}")
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val current = json.getJSONObject("current")
        val code = current.getInt("weather_code")
        WeatherInfo(
            latitude = latitude,
            longitude = longitude,
            temperature = current.getDouble("temperature_2m"),
            feelsLike = current.getDouble("apparent_temperature"),
            humidity = current.getInt("relative_humidity_2m"),
            wind = current.getDouble("wind_speed_10m"),
            precipitation = current.getDouble("precipitation"),
            code = code,
            description = weatherDescription(code),
            icon = weatherIcon(code)
        )
    } finally {
        connection.disconnect()
    }
}

private fun weatherDescription(code: Int): String = when (code) {
    0 -> "آسمان صاف"
    1, 2 -> "کمی ابری"
    3 -> "ابری"
    45, 48 -> "مه‌آلود"
    51, 53, 55 -> "نم‌نم باران"
    56, 57 -> "باران یخ‌زده"
    61, 63, 65 -> "بارانی"
    66, 67 -> "باران یخ‌زده"
    71, 73, 75, 77 -> "برفی"
    80, 81, 82 -> "رگبار"
    85, 86 -> "رگبار برف"
    95, 96, 99 -> "طوفان تندری"
    else -> "نامشخص"
}

private fun weatherIcon(code: Int): String = when (code) {
    0 -> "☀️"
    1, 2 -> "🌤️"
    3 -> "☁️"
    45, 48 -> "🌫️"
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
    71, 73, 75, 77, 85, 86 -> "❄️"
    95, 96, 99 -> "⛈️"
    else -> "🌡️"
}

@Suppress("MissingPermission")
private fun lastKnownLocation(context: Context): Location? {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return try {
        manager.getProviders(true).asSequence()
            .mapNotNull { provider -> manager.getLastKnownLocation(provider) }
            .maxByOrNull { it.time }
    } catch (_: SecurityException) {
        null
    } catch (_: Exception) {
        null
    }
}
