package cl.duoc.teqgastos.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import cl.duoc.teqgastos.util.LocationHelper
import cl.duoc.teqgastos.util.Lugar
import cl.duoc.teqgastos.util.Lugares
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import java.io.File
import java.util.Locale

/** Plaza de Armas de Santiago: punto de partida si el gasto aún no tiene ubicación. */
private val CENTRO_POR_DEFECTO = GeoPoint(-33.4378, -70.6504)

/**
 * Mapa a pantalla completa (OpenStreetMap) para elegir dónde se hizo el gasto.
 * El usuario mueve el mapa bajo el pin central o busca una dirección; al confirmar
 * se devuelven las coordenadas y la dirección aproximada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorMapa(
    latitudInicial: Double?,
    longitudInicial: Double?,
    onElegir: (lat: Double, lon: Double, direccion: String?) -> Unit,
    onCerrar: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    val inicio = if (latitudInicial != null && longitudInicial != null) GeoPoint(latitudInicial, longitudInicial)
    else CENTRO_POR_DEFECTO

    var centro by remember { mutableStateOf(inicio) }
    var direccion by remember { mutableStateOf<String?>(null) }
    var buscandoDireccion by remember { mutableStateOf(false) }
    var consulta by remember { mutableStateOf("") }
    var resultados by remember { mutableStateOf<List<Lugar>>(emptyList()) }
    var sinResultados by remember { mutableStateOf(false) }

    val mapa = remember {
        configurarOsmdroid(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(if (latitudInicial != null) 17.0 else 13.0)
            controller.setCenter(inicio)
            addMapListener(DelayedMapListener(object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    centro = GeoPoint(mapCenter.latitude, mapCenter.longitude); return true
                }
                override fun onZoom(event: ZoomEvent?): Boolean {
                    centro = GeoPoint(mapCenter.latitude, mapCenter.longitude); return true
                }
            }, 350))
        }
    }
    DisposableEffect(Unit) {
        mapa.onResume()
        onDispose {
            mapa.onPause()
            mapa.onDetach()
        }
    }

    // Dirección aproximada del punto bajo el pin (se recalcula cuando el mapa deja de moverse)
    LaunchedEffect(centro) {
        buscandoDireccion = true
        delay(250)
        direccion = Lugares.direccion(context, centro.latitude, centro.longitude)
        buscandoDireccion = false
    }

    fun irA(lat: Double, lon: Double) {
        mapa.controller.animateTo(GeoPoint(lat, lon), 17.0, 600L)
        centro = GeoPoint(lat, lon)
    }

    fun buscar() {
        focus.clearFocus()
        scope.launch {
            resultados = Lugares.buscar(context, consulta)
            sinResultados = resultados.isEmpty()
        }
    }

    val tienePermisoGps = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

    // Pantalla completa dentro de la misma ventana de la app (no un diálogo):
    // así respeta la barra de estado y la de navegación igual que el resto de las pantallas.
    BackHandler(onBack = onCerrar)
    run {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text("Lugar del gasto") },
                    navigationIcon = { IconButton(onClick = onCerrar) { Icon(Icons.Filled.Close, "Cerrar") } }
                )
            }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                AndroidView(factory = { mapa }, modifier = Modifier.fillMaxSize())

                // Pin fijo en el centro: la punta marca el lugar elegido
                Icon(
                    Icons.Filled.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(48.dp)
                        .offset(y = (-24).dp)
                )

                // Buscador de direcciones
                Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Surface(shape = RoundedCornerShape(16.dp), shadowElevation = 6.dp) {
                        OutlinedTextField(
                            value = consulta,
                            onValueChange = { consulta = it; sinResultados = false },
                            placeholder = { Text("Buscar dirección o lugar") },
                            leadingIcon = { Icon(Icons.Filled.Search, null) },
                            trailingIcon = {
                                if (consulta.isNotEmpty()) {
                                    IconButton(onClick = { consulta = ""; resultados = emptyList() }) {
                                        Icon(Icons.Filled.Close, "Borrar búsqueda")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { buscar() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (resultados.isNotEmpty() || sinResultados) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(6.dp),
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .fillMaxWidth()
                        ) {
                            if (sinResultados) {
                                Text(
                                    "Sin resultados. Prueba con calle y comuna, o mueve el mapa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            resultados.forEachIndexed { i, lugar ->
                                if (i > 0) HorizontalDivider()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            irA(lugar.latitud, lugar.longitud)
                                            resultados = emptyList()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Icon(Icons.Filled.Place, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Text(lugar.nombre, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Panel inferior: dirección del punto + confirmar
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    if (tienePermisoGps) {
                        SmallFloatingActionButton(
                            onClick = {
                                LocationHelper.obtenerUbicacion(context) { loc ->
                                    loc?.let { irA(it.latitude, it.longitude) }
                                }
                            }
                        ) { Icon(Icons.Filled.MyLocation, "Ir a mi ubicación") }
                        Spacer(Modifier.height(10.dp))
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Mueve el mapa para ubicar el pin donde hiciste el gasto",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (buscandoDireccion) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    direccion ?: String.format(Locale.US, "%.5f, %.5f", centro.latitude, centro.longitude),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onElegir(centro.latitude, centro.longitude, direccion) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Filled.Check, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Usar este lugar", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** osmdroid guarda el caché de mapas en la carpeta privada de la app (sin permisos de almacenamiento). */
private fun configurarOsmdroid(context: Context) {
    val cfg = Configuration.getInstance()
    cfg.userAgentValue = context.packageName
    val base = File(context.cacheDir, "osmdroid").apply { mkdirs() }
    cfg.osmdroidBasePath = base
    cfg.osmdroidTileCache = File(base, "tiles").apply { mkdirs() }
}
