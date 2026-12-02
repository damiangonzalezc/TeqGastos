package cl.duoc.teqgastos.ui.screens.detail

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.EventoHistorial
import cl.duoc.teqgastos.domain.FlujoAprobacion
import cl.duoc.teqgastos.domain.Gasto
import cl.duoc.teqgastos.domain.GastoValidator
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.domain.formatoClp
import cl.duoc.teqgastos.ui.AppViewModelProvider
import cl.duoc.teqgastos.ui.components.BannerEstado
import cl.duoc.teqgastos.ui.components.EstadoChip
import cl.duoc.teqgastos.ui.components.ValidatedTextField
import cl.duoc.teqgastos.ui.components.icono
import cl.duoc.teqgastos.ui.components.rememberShake
import cl.duoc.teqgastos.ui.theme.TeqTheme
import cl.duoc.teqgastos.util.Lugares
import coil.compose.AsyncImage
import java.time.format.DateTimeFormatter

private val FORMATO_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetalleScreen(
    onVolver: () -> Unit,
    onCorregir: (Long) -> Unit,
    vm: DetalleViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val shake = rememberShake(ui.revision.intentosFallidos)
    val paleta = TeqTheme.estados

    LaunchedEffect(ui.revision.eliminado) { if (ui.revision.eliminado) onVolver() }

    if (ui.revision.confirmandoEliminar) {
        AlertDialog(
            onDismissRequest = vm::cancelarEliminar,
            icon = { Icon(Icons.Filled.Delete, null, tint = paleta.rechazado.acento) },
            title = { Text("¿Eliminar el gasto?") },
            text = { Text("Se borrará del servidor y no podrá recuperarse.") },
            confirmButton = {
                Button(
                    onClick = vm::eliminar,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = paleta.rechazado.acento, contentColor = paleta.rechazado.sobreAcento
                    )
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = vm::cancelarEliminar) { Text("Cancelar") } }
        )
    }

    var verFoto by rememberSaveable { mutableStateOf(false) }
    if (verFoto) ui.gasto?.let { VisorFoto(it.fotoUri) { verFoto = false } }

    // Toda decisión se confirma; observar y rechazar piden el motivo dentro del mismo diálogo
    ui.revision.confirmando?.let { destino ->
        ui.gasto?.let { g ->
            DialogoDecision(
                destino = destino,
                gasto = g,
                observacion = ui.revision.observacion,
                error = ui.revision.error,
                shake = shake,
                onObservacion = vm::onObservacion,
                onConfirmar = vm::confirmar,
                onCancelar = vm::cancelarConfirmacion
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Detalle del gasto") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
                },
                actions = {
                    if (ui.puedeEliminar) {
                        IconButton(onClick = vm::pedirEliminar) { Icon(Icons.Filled.Delete, "Eliminar gasto") }
                    }
                }
            )
        },
        bottomBar = {
            // Panel de decisión fijo abajo: siempre a mano, sin campos que el teclado pueda tapar
            AnimatedVisibility(
                visible = ui.acciones.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                PanelDecision(
                    titulo = if (ui.usuario?.rol == Rol.FINANZAS) "Registro de pago" else "Tu decisión",
                    ayuda = if (ui.pideComentario) "Para observar o rechazar se te pedirá el motivo"
                    else "Se te pedirá confirmar antes de registrar",
                    acciones = ui.acciones,
                    habilitado = !ui.revision.enviando,
                    enviando = ui.revision.enviando,
                    onAccion = vm::solicitar
                )
            }
        }
    ) { padding ->
        val gasto = ui.gasto
        if (gasto == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (ui.revision.errorServidor != null) {
                    Text(ui.revision.errorServidor.orEmpty(), modifier = Modifier.padding(24.dp))
                } else {
                    CircularProgressIndicator()
                }
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FotoComprobante(gasto) { verFoto = true }

            // Aviso según el estado actual (observado / rechazado muestran el motivo)
            BannerEstado(
                colores = paleta.de(gasto.estado),
                icono = gasto.estado.icono(),
                titulo = gasto.estado.descripcion,
                detalle = gasto.observacion?.let { "Comentario de revisión: $it" }
            )

            DatosGasto(gasto, ui.equivalencias)

            AnimatedVisibility(
                visible = ui.revision.errorServidor != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                BannerEstado(
                    colores = paleta.rechazado,
                    icono = Icons.Filled.CloudOff,
                    titulo = "Problema con el servidor",
                    detalle = ui.revision.errorServidor
                )
            }

            AnimatedVisibility(visible = ui.puedeCorregir, enter = fadeIn() + expandVertically()) {
                Button(
                    onClick = { onCorregir(gasto.id) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Filled.Edit, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Corregir y reenviar", fontWeight = FontWeight.SemiBold)
                }
            }

            AnimatedVisibility(
                visible = ui.revision.resultado != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                ui.revision.resultado?.let { r ->
                    BannerEstado(
                        colores = paleta.de(r),
                        icono = r.icono(),
                        titulo = "Gasto marcado como ${r.etiqueta.lowercase()}"
                    )
                }
            }

            Historial(ui.historial)
        }
    }
}

@Composable
private fun FotoComprobante(gasto: Gasto, onAmpliar: () -> Unit) {
    Box {
        AsyncImage(
            model = gasto.fotoUri,
            contentDescription = "Comprobante",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onAmpliar)
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ZoomIn, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Toca para ampliar", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Foto del comprobante a pantalla completa; se puede ampliar con dos dedos. */
@Composable
private fun VisorFoto(fotoUri: String, onCerrar: () -> Unit) {
    var escala by remember { mutableFloatStateOf(1f) }
    var desX by remember { mutableFloatStateOf(0f) }
    var desY by remember { mutableFloatStateOf(0f) }
    val gesto = rememberTransformableState { zoom, mov, _ ->
        escala = (escala * zoom).coerceIn(1f, 5f)
        desX += mov.x
        desY += mov.y
    }
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Black)
        ) {
            AsyncImage(
                model = fotoUri,
                contentDescription = "Comprobante ampliado",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .transformable(gesto)
                    .graphicsLayer {
                        scaleX = escala; scaleY = escala
                        translationX = if (escala > 1f) desX else 0f
                        translationY = if (escala > 1f) desY else 0f
                    }
            )
            IconButton(
                onClick = onCerrar,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Icon(Icons.Filled.Close, "Cerrar", tint = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}

@Composable
private fun DatosGasto(gasto: Gasto, equivalencias: String?) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatoClp(gasto.monto),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                EstadoChip(gasto.estado)
            }
            // Conversión con los valores del día (API externa mindicador.cl)
            if (equivalencias != null) {
                Text(
                    equivalencias,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Fila("Categoría", gasto.categoria.etiqueta)
            Fila("Medio de pago", gasto.medioPago.etiqueta)
            Fila("Proveedor", gasto.proveedor)
            Fila("N° comprobante", gasto.numeroComprobante)
            Fila("Fecha", gasto.fecha.format(GastoValidator.FORMATO_FECHA))
            Fila("Técnico", gasto.tecnicoEmail)

            val lat = gasto.latitud
            val lon = gasto.longitud
            if (lat != null && lon != null) {
                val direccion by produceState<String?>(null, lat, lon) { value = Lugares.direccion(context, lat, lon) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Place, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        direccion ?: "Lugar registrado",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (gasto.latitud != null && gasto.longitud != null) {
                OutlinedButton(
                    onClick = {
                        // Abre la app de mapas del dispositivo en el punto donde se registró el gasto
                        val uri = Uri.parse("geo:${gasto.latitud},${gasto.longitud}?q=${gasto.latitud},${gasto.longitud}")
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(context, "No hay app de mapas instalada", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Map, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Ver ubicación en el mapa")
                }
            }
        }
    }
}

@Composable
private fun Fila(etiqueta: String, valor: String) {
    Row {
        Text(
            etiqueta,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(130.dp)
        )
        Text(valor, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BotonDecision(
    destino: EstadoGasto,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    onClick: () -> Unit
) {
    val c = TeqTheme.estados.de(destino)
    val texto = when (destino) {
        EstadoGasto.APROBADO -> "Aprobar"
        EstadoGasto.OBSERVADO -> "Observar"
        EstadoGasto.RECHAZADO -> "Rechazar"
        EstadoGasto.PAGADO -> "Registrar pago"
        EstadoGasto.PENDIENTE -> "Reabrir"
    }
    Button(
        onClick = onClick,
        enabled = habilitado,
        colors = ButtonDefaults.buttonColors(containerColor = c.acento, contentColor = c.sobreAcento),
        contentPadding = ButtonDefaults.TextButtonContentPadding,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(48.dp)
    ) {
        Icon(destino.icono(), null, Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(texto, maxLines = 1)
    }
}

/** Línea de tiempo de auditoría: cada punto tiene el color de su estado. */
@Composable
private fun Historial(eventos: List<EventoHistorial>) {
    if (eventos.isEmpty()) return
    val paleta = TeqTheme.estados
    Column {
        Text("Historial", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        eventos.forEachIndexed { i, e ->
            val c = paleta.de(e.estado)
            Row(Modifier.height(IntrinsicSize.Min)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .background(c.contenedor, CircleShape)
                    ) {
                        Icon(e.estado.icono(), null, tint = c.acento, modifier = Modifier.size(14.dp))
                    }
                    if (i < eventos.lastIndex) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.padding(bottom = 16.dp)) {
                    Text(e.estado.etiqueta, fontWeight = FontWeight.SemiBold, color = c.acento)
                    Text(
                        "${e.usuarioEmail} · ${e.fecha.format(FORMATO_HORA)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    e.comentario?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

/** Barra inferior con los botones de decisión del rol (Jefatura o Finanzas). */
@Composable
private fun PanelDecision(
    titulo: String,
    ayuda: String,
    acciones: List<EstadoGasto>,
    habilitado: Boolean,
    enviando: Boolean,
    onAccion: (EstadoGasto) -> Unit
) {
    Surface(
        tonalElevation = 3.dp,
        shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(titulo, style = MaterialTheme.typography.titleMedium)
                    Text(ayuda, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (enviando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                acciones.forEach { destino ->
                    BotonDecision(destino, Modifier.weight(1f), habilitado = habilitado) { onAccion(destino) }
                }
            }
        }
    }
}

private data class TextosDecision(val titulo: String, val consecuencia: String, val boton: String)

private fun textosDe(destino: EstadoGasto) = when (destino) {
    EstadoGasto.APROBADO -> TextosDecision(
        "¿Aprobar este gasto?", "Pasará a Finanzas para que registre el pago.", "Aprobar"
    )
    EstadoGasto.OBSERVADO -> TextosDecision(
        "¿Observar este gasto?",
        "El técnico verá tu comentario y deberá corregirlo y reenviarlo.",
        "Enviar observación"
    )
    EstadoGasto.RECHAZADO -> TextosDecision(
        "¿Rechazar este gasto?",
        "Es definitivo: el técnico no podrá corregirlo y no será reembolsado.",
        "Rechazar"
    )
    EstadoGasto.PAGADO -> TextosDecision(
        "¿Registrar el pago?", "El gasto quedará como pagado y listo para la contabilidad.", "Registrar pago"
    )
    EstadoGasto.PENDIENTE -> TextosDecision("¿Reabrir el gasto?", "Volverá a revisión.", "Reabrir")
}

/** Motivos frecuentes para no tener que escribirlos completos. */
private fun motivosSugeridos(destino: EstadoGasto): List<String> = when (destino) {
    EstadoGasto.OBSERVADO -> listOf(
        "Foto del comprobante ilegible",
        "Falta el RUT del proveedor",
        "El monto no coincide con la boleta",
        "Falta indicar la visita técnica asociada"
    )
    EstadoGasto.RECHAZADO -> listOf(
        "No corresponde a una visita técnica",
        "Comprobante fuera del plazo de rendición",
        "Excede el tope de la categoría",
        "Comprobante ya rendido anteriormente"
    )
    else -> emptyList()
}

/**
 * Diálogo de confirmación de la decisión. Si se necesita motivo, el campo va aquí:
 * el diálogo se reubica sobre el teclado, así que lo escrito siempre queda visible.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoDecision(
    destino: EstadoGasto,
    gasto: Gasto,
    observacion: String,
    error: String?,
    shake: Float,
    onObservacion: (String) -> Unit,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    val c = TeqTheme.estados.de(destino)
    val textos = textosDe(destino)
    val pideMotivo = FlujoAprobacion.requiereComentario(destino)

    AlertDialog(
        onDismissRequest = onCancelar,
        modifier = Modifier.graphicsLayer { translationX = shake },
        icon = { Icon(destino.icono(), null, tint = c.acento) },
        title = { Text(textos.titulo) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Resumen del gasto para decidir sin volver atrás
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(gasto.categoria.icono(), null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(gasto.proveedor, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(
                                "${gasto.categoria.etiqueta} · ${gasto.tecnicoEmail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Text(formatoClp(gasto.monto), fontWeight = FontWeight.Bold)
                    }
                }
                Text(textos.consecuencia, style = MaterialTheme.typography.bodyMedium)
                if (pideMotivo) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        motivosSugeridos(destino).forEach { m ->
                            SuggestionChip(onClick = { onObservacion(m) }, label = { Text(m) })
                        }
                    }
                    ValidatedTextField(
                        value = observacion,
                        onValueChange = onObservacion,
                        label = "Motivo",
                        placeholder = "Escribe o elige un motivo",
                        icon = Icons.AutoMirrored.Filled.Comment,
                        error = error,
                        ayuda = "${observacion.length}/200",
                        singleLine = false
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(containerColor = c.acento, contentColor = c.sobreAcento)
            ) { Text(textos.boton) }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
