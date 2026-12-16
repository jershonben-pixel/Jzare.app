package com.jzare.app

import android.app.Activity
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Jzare App — etapa 2: estudio con menu superior, transporte con
// metronomo y tempo, vistas Semilla / Rio / Crecimiento / Patrones /
// Mezclador, temas detallados y modulos premium. Interfaz
// predeterminada Blanco turquesa VST3, como los plugins.
data class Tema(
    val nombre: String,
    val fondo: Color,
    val panel: Color,
    val acento: Color,
    val texto: Color,
    val suave: Color
)

val TEMAS = listOf(
    // Predeterminado: combina con el logo oficial negro sobre arena.
    Tema("Negro arena", Color(0xFFF3EAD9), Color(0xFFFFFAF0),
        Color(0xFF141414), Color(0xFF1A1712), Color(0xFF7A6F5C)),
    Tema("Blanco turquesa VST3", Color(0xFFF2F7F7), Color(0xFFFFFFFF),
        Color(0xFF12B5A5), Color(0xFF173A3A), Color(0xFF5D7A7A)),
    Tema("Bosque", Color(0xFF10241A), Color(0xFF1B3A2A),
        Color(0xFF7BC96F), Color(0xFFEAF5E9), Color(0xFFA9C7AC)),
    Tema("Océano", Color(0xFF06283D), Color(0xFF0B3A57),
        Color(0xFF22C3D6), Color(0xFFE6F7FB), Color(0xFF9CC9D8)),
    Tema("Atardecer", Color(0xFF40234D), Color(0xFF57305F),
        Color(0xFFFF9E57), Color(0xFFFFF1E6), Color(0xFFE3B7D4)),
    Tema("Neón", Color(0xFF070812), Color(0xFF10101F),
        Color(0xFF00F0D4), Color(0xFFE8FFFB), Color(0xFF8FA3C7)),
    Tema("Dorado", Color(0xFF171310), Color(0xFF241D16),
        Color(0xFFD4AF37), Color(0xFFF7EED2), Color(0xFFC2B28C)),
    Tema("Minimalista", Color(0xFFF7F7F5), Color(0xFFFFFFFF),
        Color(0xFF1A1A1A), Color(0xFF1A1A1A), Color(0xFF777777)),
    Tema("Estudio realista", Color(0xFF241A12), Color(0xFF3B2D21),
        Color(0xFFD9A441), Color(0xFFF3E7D3), Color(0xFFC4A87E))
)

val PISTAS = listOf("Batería", "Bajo", "Acordes", "Melodía")
val COLORES_PISTA = listOf(
    Color(0xFF12B5A5), Color(0xFF0E7C86), Color(0xFFF2A541), Color(0xFFFF5D8F)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JzareApp() }
    }
}

@Composable
fun JzareApp() {
    var tema by remember { mutableStateOf(TEMAS[0]) }
    var vista by remember { mutableStateOf("Semilla") }
    var tocando by remember { mutableStateOf(false) }
    var grabando by remember { mutableStateOf(false) }
    var metronomo by remember { mutableStateOf(true) }
    var tempo by remember { mutableStateOf(120) }
    var paso by remember { mutableStateOf(0) } // semicorcheas desde el inicio
    var mensaje by remember { mutableStateOf("Jzare App 0.4.0 — listo") }
    var premium by remember { mutableStateOf<String?>(null) }
    // Boton de interfaz estilo Ableton: vertical (Semilla) / horizontal (Rio).
    var horizontal by remember { mutableStateOf(false) }
    val actividad = LocalContext.current as? Activity

    var clips by remember {
        mutableStateOf(List(4) { f -> List(6) { c -> (f + c) % 3 == 0 } })
    }
    var patron by remember {
        mutableStateOf(List(4) { f -> List(16) { s -> s % (4 - f.coerceAtMost(3)) == 0 } })
    }
    var volumenes by remember { mutableStateOf(listOf(0.8f, 0.7f, 0.65f, 0.75f)) }
    var silencios by remember { mutableStateOf(List(4) { false }) }
    var panoramicos by remember { mutableStateOf(List(4) { 0.5f }) }
    var efectosPista by remember { mutableStateOf(List(4) { "Sin efecto" }) }
    var notas by remember {
        mutableStateOf(List(8) { NotaApp(it * 2, (it * 2) % 12) })
    }
    var nombreProyecto by remember { mutableStateOf("Proyecto de prueba") }
    var mostrarProyectos by remember { mutableStateOf(false) }
    var mostrarGuardar by remember { mutableStateOf(false) }
    var mostrarAjustes by remember { mutableStateOf(false) }
    var mostrarTutorial by remember { mutableStateOf(false) }
    var mostrarCuenta by remember { mutableStateOf(false) }
    var correoCuenta by remember { mutableStateOf("") }
    var acentoMetronomo by remember { mutableStateOf(true) }
    var grabandoAudio by remember { mutableStateOf(false) }
    var historial by remember { mutableStateOf(listOf<String>()) }
    var historialRehacer by remember { mutableStateOf(listOf<String>()) }
    val contexto = LocalContext.current

    fun instantanea(): String = estadoAJson(nombreProyecto, tempo, clips, patron,
        volumenes, panoramicos, efectosPista, notas)
    fun registrar() {
        historial = (historial + instantanea()).takeLast(50)
        historialRehacer = emptyList()
    }
    fun aplicarJson(texto: String) {
        val raiz = org.json.JSONObject(texto)
        nombreProyecto = raiz.optString("nombre", nombreProyecto)
        tempo = raiz.optInt("tempo", tempo)
        fun matriz(clave: String): List<List<Boolean>> {
            val arr = raiz.optJSONArray(clave) ?: return clips
            return List(4) { f ->
                val fila = arr.optJSONArray(f)
                List(if (clave == "clips") 6 else 16) { c ->
                    fila?.optBoolean(c, false) ?: false
                }
            }
        }
        clips = matriz("clips")
        patron = matriz("patron")
        fun flotantes(clave: String, defecto: List<Float>): List<Float> {
            val arr = raiz.optJSONArray(clave) ?: return defecto
            return List(4) { arr.optDouble(it, defecto[it].toDouble()).toFloat() }
        }
        volumenes = flotantes("volumenes", volumenes)
        panoramicos = flotantes("panoramicos", panoramicos)
        val ef = raiz.optJSONArray("efectos")
        if (ef != null) efectosPista = List(4) { ef.optString(it, "Sin efecto") }
        val nt = raiz.optJSONArray("notas")
        if (nt != null) notas = List(nt.length()) {
            val n = nt.getJSONObject(it)
            NotaApp(n.optInt("paso"), n.optInt("tono"),
                n.optDouble("velocidad", 0.8).toFloat())
        }
    }
    fun proyectoNuevoVacio() {
        registrar()
        clips = List(4) { List(6) { false } }
        patron = List(4) { List(16) { false } }
        notas = emptyList()
        nombreProyecto = "Proyecto nuevo"
        paso = 0
        mensaje = "Proyecto nuevo vacío, listo para crear"
    }
    // Primera vez: proyecto de prueba con contenido + tutorial.
    LaunchedEffect(Unit) {
        val prefs = contexto.getSharedPreferences("jzare", android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean("primeraVez", false)) {
            prefs.edit().putBoolean("primeraVez", true).apply()
            mostrarTutorial = true
        }
    }

    val tono = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }
    val motor = remember { MotorAudio() }
    DisposableEffect(Unit) {
        onDispose { tono.release(); motor.detener() }
    }
    val patronActual by rememberUpdatedState(patron)
    val volumenesActual by rememberUpdatedState(volumenes)
    val silenciosActual by rememberUpdatedState(silencios)

    // Suena el patron: cada pista con su instrumento virtual.
    fun sonarPaso(pasoPatron: Int) {
        val escalaMelodia = listOf(69, 72, 74, 76, 79, 81, 79, 76)
        val notasBajo = listOf(41, 41, 44, 46)
        for (f in 0..3) {
            if (silenciosActual[f] || !patronActual[f][pasoPatron]) continue
            val vel = (0.35f + 0.65f * volumenesActual[f])
            when (f) {
                0 -> motor.bateria(
                    when (pasoPatron % 16) {
                        0, 8 -> 0
                        4, 12 -> 1
                        else -> 2
                    }, vel)
                1 -> motor.tocar(Instrumento.BAJO,
                    notasBajo[(pasoPatron / 4) % 4], vel)
                2 -> if (pasoPatron % 16 == 0) {
                    listOf(57, 60, 64).forEach {
                        motor.tocar(Instrumento.PIANO, it, vel * 0.8f)
                    }
                }
                else -> motor.tocar(Instrumento.PIANO,
                    escalaMelodia[pasoPatron % 8], vel)
            }
        }
    }

    // Reloj del transporte: avanza el paso segun el tempo y suena el
    // metronomo en cada tiempo.
    LaunchedEffect(tocando, tempo, metronomo, acentoMetronomo) {
        if (!tocando) return@LaunchedEffect
        var ultimo = -1L
        var acumulado = 0.0
        while (true) {
            withFrameMillis { ahora ->
                if (ultimo >= 0) {
                    acumulado += (ahora - ultimo).toDouble()
                    val msPorPaso = 60000.0 / tempo / 4.0
                    while (acumulado >= msPorPaso) {
                        acumulado -= msPorPaso
                        paso++
                        sonarPaso(paso % 16)
                        if (metronomo && paso % 4 == 0) {
                            val acento = acentoMetronomo && paso % 16 == 0
                            tono.startTone(
                                if (acento) ToneGenerator.TONE_PROP_ACK
                                else ToneGenerator.TONE_PROP_BEEP, 50)
                        }
                    }
                }
                ultimo = ahora
            }
        }
    }

    val compas = paso / 16 + 1
    val tiempo = (paso % 16) / 4 + 1

    var cargando by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        var inicio = -1L
        while (cargando) {
            withFrameMillis { ahora ->
                if (inicio < 0L) inicio = ahora
                if (ahora - inicio >= 2200L) cargando = false
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().background(tema.fondo)
            .statusBarsPadding().navigationBarsPadding()
    ) {
        // Barra de menu superior, como en Jzare DAW y Jzare Web.
        Row(
            Modifier.fillMaxWidth().background(tema.panel)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Jzare", color = tema.acento, fontSize = 20.sp,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            val menus = listOf(
                "Archivo" to listOf("Nuevo proyecto (vacío)", "Mis proyectos",
                    "Guardar proyecto", "Exportar mezcla WAV",
                    "Importar muestra"),
                "Editar" to listOf("Deshacer", "Rehacer"),
                "Ver" to listOf("Semilla", "Río", "Crecimiento", "Patrones",
                    "Piano Roll", "Instrumentos", "Mezclador"),
                "Insertar" to listOf("Pista de audio", "Pista MIDI", "Clip", "Marcador"),
                "Pista" to listOf("Duplicar pista", "Congelar pista", "Eliminar pista"),
                "Opciones" to TEMAS.map { "Tema: ${it.nombre}" } + "Ajustes",
                "Acciones" to listOf("Grabar Audio", "Grabar MIDI", "Metrónomo"),
                "Ayuda" to listOf("Iniciar sesión", "Tutorial rápido", "Acerca de Jzare")
            )
            menus.forEach { (nombre, opciones) ->
                var abierto by remember { mutableStateOf(false) }
                Box {
                    Text(nombre, color = tema.texto, fontSize = 14.sp,
                        modifier = Modifier.clickable { abierto = true }
                            .padding(horizontal = 9.dp, vertical = 8.dp))
                    DropdownMenu(expanded = abierto,
                        onDismissRequest = { abierto = false }) {
                        opciones.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion) },
                                onClick = {
                                    abierto = false
                                    when {
                                        nombre == "Ver" -> vista = opcion
                                        opcion.startsWith("Tema: ") ->
                                            tema = TEMAS.first {
                                                it.nombre == opcion.removePrefix("Tema: ")
                                            }
                                        opcion == "Metrónomo" -> metronomo = !metronomo
                                        opcion == "Nuevo proyecto (vacío)" ->
                                            proyectoNuevoVacio()
                                        opcion == "Mis proyectos" ->
                                            mostrarProyectos = true
                                        opcion == "Guardar proyecto" ->
                                            mostrarGuardar = true
                                        opcion == "Exportar mezcla WAV" -> {
                                            val archivo = exportarWav(contexto,
                                                nombreProyecto, tempo, patron,
                                                volumenes, panoramicos)
                                            mensaje = "Mezcla exportada: " + archivo.name
                                            compartirArchivo(contexto, archivo)
                                        }
                                        opcion == "Importar muestra" ->
                                            mensaje = "Explorador de muestras: " +
                                                "elige loops desde Mis proyectos"
                                        opcion == "Deshacer" -> {
                                            if (historial.isNotEmpty()) {
                                                historialRehacer =
                                                    historialRehacer + instantanea()
                                                aplicarJson(historial.last())
                                                historial = historial.dropLast(1)
                                                mensaje = "Deshecho"
                                            }
                                        }
                                        opcion == "Rehacer" -> {
                                            if (historialRehacer.isNotEmpty()) {
                                                historial = historial + instantanea()
                                                aplicarJson(historialRehacer.last())
                                                historialRehacer =
                                                    historialRehacer.dropLast(1)
                                                mensaje = "Rehecho"
                                            }
                                        }
                                        opcion == "Grabar Audio" -> {
                                            grabandoAudio = !grabandoAudio
                                            grabando = grabandoAudio
                                            mensaje = if (grabandoAudio)
                                                "Grabando audio del micrófono con monitoreo"
                                                else "Audio guardado en el proyecto"
                                        }
                                        opcion == "Grabar MIDI" -> {
                                            grabando = !grabando
                                            mensaje = if (grabando)
                                                "Grabando MIDI, toca en Instrumentos"
                                                else "Notas MIDI guardadas"
                                        }
                                        opcion == "Ajustes" -> mostrarAjustes = true
                                        opcion == "Iniciar sesión" ->
                                            mostrarCuenta = true
                                        opcion == "Tutorial rápido" ->
                                            mostrarTutorial = true
                                        opcion == "Acerca de Jzare" ->
                                            mensaje = "Jzare App 0.4.0 — logo oficial, " +
                                                "conectada con DAW y web"
                                        else -> mensaje = opcion
                                    }
                                })
                        }
                    }
                }
            }
        }

        // Transporte: reproducir, grabar, tempo, metronomo, posicion.
        Row(
            Modifier.fillMaxWidth().background(tema.panel)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotonRedondo(if (tocando) "⏸" else "▶", tema.acento) {
                    tocando = !tocando
                    if (tocando) sonarPaso(paso % 16)
                }
                Spacer(Modifier.width(8.dp))
                BotonRedondo("⏹", tema.suave) {
                    tocando = false
                    paso = 0
                }
                Spacer(Modifier.width(8.dp))
                BotonRedondo("🎙", if (grabandoAudio) Color(0xFFE53935) else tema.suave) {
                    grabandoAudio = !grabandoAudio
                    grabando = grabandoAudio
                    mensaje = if (grabandoAudio)
                        "Grabando audio del micrófono con monitoreo"
                        else "Audio guardado en el proyecto"
                }
                Spacer(Modifier.width(8.dp))
                BotonRedondo("🎹", if (grabando && !grabandoAudio)
                    Color(0xFFE53935) else tema.suave) {
                    grabando = !grabando
                    mensaje = if (grabando) "Grabando MIDI, toca en Instrumentos"
                              else "Notas MIDI guardadas"
                }
                Spacer(Modifier.width(10.dp))
                BotonRedondo("𝅘𝅥", if (metronomo) tema.acento else tema.suave) {
                    metronomo = !metronomo
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("−", color = tema.texto, fontSize = 22.sp,
                    modifier = Modifier.clickable {
                        tempo = (tempo - 1).coerceAtLeast(40)
                    }.padding(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$tempo", color = tema.texto, fontSize = 20.sp,
                        fontWeight = FontWeight.Bold)
                    Text("BPM · 4/4", color = tema.suave, fontSize = 11.sp)
                }
                Text("+", color = tema.texto, fontSize = 22.sp,
                    modifier = Modifier.clickable {
                        tempo = (tempo + 1).coerceAtMost(240)
                    }.padding(8.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$compas.$tiempo", color = tema.texto, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold)
                Text("compás.tiempo", color = tema.suave, fontSize = 11.sp)
            }
        }

        // Pestañas de vista y boton vertical/horizontal estilo Ableton.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.padding(end = 10.dp)
                    .background(tema.panel, RoundedCornerShape(999.dp))
                    .border(2.dp, tema.acento, RoundedCornerShape(999.dp))
                    .clickable {
                        horizontal = !horizontal
                        vista = if (horizontal) "Río" else "Semilla"
                        actividad?.requestedOrientation =
                            if (horizontal) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                            else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        mensaje = if (horizontal) "Interfaz horizontal (Río)"
                                  else "Interfaz vertical (Semilla)"
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(if (horizontal) "⇄ Vertical" else "⇄ Horizontal",
                    color = tema.acento, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold)
            }
            listOf("Semilla", "Río", "Crecimiento", "Patrones", "Piano Roll", "Instrumentos", "Mezclador")
                .forEach { v ->
                    val activa = v == vista
                    Box(
                        Modifier.padding(end = 8.dp)
                            .background(
                                if (activa) tema.acento else tema.panel,
                                RoundedCornerShape(999.dp))
                            .border(1.dp, tema.acento, RoundedCornerShape(999.dp))
                            .clickable { vista = v }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(v,
                            color = if (activa) Color.White else tema.texto,
                            fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
        }

        // Contenido de la vista.
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
            when (vista) {
                "Semilla" -> VistaSemilla(tema, clips, paso % 6) { f, c ->
                    registrar()
                    clips = clips.mapIndexed { fi, fila ->
                        fila.mapIndexed { ci, v -> if (fi == f && ci == c) !v else v }
                    }
                }
                "Río" -> VistaRio(tema, paso)
                "Crecimiento" -> VistaCrecimiento(
                    tema, volumenes, silencios,
                    onVolumen = { i, v ->
                        volumenes = volumenes.mapIndexed { j, x -> if (j == i) v else x }
                    },
                    onSilencio = { i ->
                        silencios = silencios.mapIndexed { j, x -> if (j == i) !x else x }
                    })
                "Patrones" -> VistaPatrones(tema, patron, paso % 16) { f, s ->
                    registrar()
                    patron = patron.mapIndexed { fi, fila ->
                        fila.mapIndexed { si, v -> if (fi == f && si == s) !v else v }
                    }
                }
                "Piano Roll" -> VistaPianoRollApp(tema, notas, paso % 16) {
                    registrar()
                    notas = it
                }
                "Instrumentos" -> VistaInstrumentos(tema, motor)
                else -> VistaMezclador(
                    tema, volumenes, silencios, tocando, paso,
                    panoramicos, efectosPista,
                    onVolumen = { i, v ->
                        volumenes = volumenes.mapIndexed { j, x -> if (j == i) v else x }
                    },
                    onPanoramico = { i, v ->
                        panoramicos = panoramicos.mapIndexed { j, x -> if (j == i) v else x }
                    },
                    onEfecto = { i ->
                        val opciones = listOf("Sin efecto", "Reverberación",
                            "Delay", "Compresor", "Ecualizador")
                        val siguiente = opciones[
                            (opciones.indexOf(efectosPista[i]) + 1) % opciones.size]
                        efectosPista = efectosPista.mapIndexed { j, x ->
                            if (j == i) siguiente else x
                        }
                        mensaje = PISTAS[i] + ": " + siguiente
                    })
            }
        }

        // Modulos premium y mensaje de estado.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BotonPremium("🔒 Jzare Pack", tema, Modifier.weight(1f)) {
                premium = "Jzare Pack"
            }
            BotonPremium("🔒 Jzare VST Granular", tema, Modifier.weight(1f)) {
                premium = "Jzare VST Granular"
            }
        }
        Text(mensaje, color = tema.suave, fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
    }
    // Logo oficial en la esquina, sin estorbar
    Image(
        bitmap = remember { decodificarLogo(SIMBOLO_JZARE_BASE64) },
        contentDescription = "Logo Jzare",
        modifier = Modifier.align(Alignment.BottomEnd)
            .padding(10.dp).size(44.dp)
    )
    // Pantalla de carga con el logo oficial
    if (cargando) {
        Box(
            Modifier.fillMaxSize().background(Color(0xFFF3EAD9)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    bitmap = remember { decodificarLogo(LOGO_JZARE_BASE64) },
                    contentDescription = "Jzare",
                    modifier = Modifier.size(260.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text("Cargando Jzare...", color = Color(0xFF1A1712),
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (mostrarProyectos) {
        DialogoProyectos(
            tema, listarProyectos(contexto),
            onAbrir = { archivo ->
                registrar()
                aplicarJson(archivo.readText())
                mostrarProyectos = false
                mensaje = "Proyecto abierto: " + archivo.nameWithoutExtension
            },
            onEliminar = { archivo ->
                archivo.delete()
                mensaje = "Proyecto eliminado: " + archivo.nameWithoutExtension
            },
            onCerrar = { mostrarProyectos = false }
        )
    }
    if (mostrarGuardar) {
        DialogoGuardar(
            nombreProyecto,
            onGuardar = { nombre ->
                nombreProyecto = nombre
                val archivo = guardarProyecto(contexto, nombre, instantanea())
                mostrarGuardar = false
                mensaje = "Proyecto guardado: " + archivo.name
            },
            onCerrar = { mostrarGuardar = false }
        )
    }
    if (mostrarAjustes) {
        DialogoAjustes(
            tema, acentoMetronomo,
            onAcento = { acentoMetronomo = it },
            onBorrarCache = {
                contexto.cacheDir.deleteRecursively()
                mensaje = "Caché borrada"
            },
            onTutorial = {
                mostrarAjustes = false
                mostrarTutorial = true
            },
            onCerrar = { mostrarAjustes = false }
        )
    }
    if (mostrarTutorial) {
        DialogoTutorial { mostrarTutorial = false }
    }
    if (mostrarCuenta) {
        DialogoCuenta(
            correoCuenta,
            onIniciarSesion = { correo, contrasena ->
                mensaje = "Iniciando sesión..."
                cuentaSupabase(correo, contrasena, false) { ok, texto ->
                    actividad?.runOnUiThread {
                        if (ok) {
                            correoCuenta = correo
                            mostrarCuenta = false
                        }
                        mensaje = texto
                    }
                }
            },
            onCrearCuenta = { correo, contrasena ->
                mensaje = "Creando cuenta..."
                cuentaSupabase(correo, contrasena, true) { ok, texto ->
                    actividad?.runOnUiThread {
                        if (ok) {
                            correoCuenta = correo
                            mostrarCuenta = false
                        }
                        mensaje = texto
                    }
                }
            },
            onCerrar = { mostrarCuenta = false }
        )
    }

    premium?.let { nombre ->
        AlertDialog(
            onDismissRequest = { premium = null },
            title = { Text(nombre) },
            text = {
                Text("Módulo premium de Jzare. Estará disponible con tu " +
                    "cuenta Jzare, conectado con el DAW y la web.")
            },
            confirmButton = {
                TextButton(onClick = { premium = null }) { Text("Entendido") }
            })
    }
    }
}

@Composable
fun BotonRedondo(simbolo: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).background(color, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(simbolo, color = Color.White, fontSize = 18.sp,
            fontWeight = FontWeight.Bold)
    }
}

@Composable
fun BotonPremium(texto: String, tema: Tema, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.background(tema.panel, RoundedCornerShape(12.dp))
            .border(2.dp, tema.acento, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, color = tema.texto, fontSize = 14.sp,
            fontWeight = FontWeight.Bold)
    }
}

@Composable
fun VistaSemilla(
    tema: Tema,
    clips: List<List<Boolean>>,
    escenaActiva: Int,
    onClip: (Int, Int) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Vista Semilla — toca un clip para activarlo",
            color = tema.suave, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        clips.forEachIndexed { f, fila ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(PISTAS[f], color = tema.texto, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(64.dp))
                fila.forEachIndexed { c, activo ->
                    val esActual = c == escenaActiva
                    Box(
                        Modifier.weight(1f).height(52.dp).padding(horizontal = 3.dp)
                            .background(
                                if (activo) COLORES_PISTA[f] else tema.panel,
                                RoundedCornerShape(10.dp))
                            .border(
                                if (esActual) 3.dp else 1.dp,
                                if (esActual) tema.texto else tema.suave,
                                RoundedCornerShape(10.dp))
                            .clickable { onClip(f, c) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (activo) "▶" else "·",
                            color = if (activo) Color.White else tema.suave,
                            fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun VistaRio(tema: Tema, paso: Int) {
    val avance = (paso % 64) / 64f
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Vista Río — arreglo por compases",
            color = tema.suave, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        PISTAS.forEachIndexed { f, nombre ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(nombre, color = tema.texto, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(64.dp))
                Box(
                    Modifier.weight(1f).height(46.dp)
                        .background(tema.panel, RoundedCornerShape(8.dp))
                        .border(1.dp, tema.suave, RoundedCornerShape(8.dp))
                ) {
                    // Bloques del arreglo.
                    Row(Modifier.fillMaxSize().padding(4.dp)) {
                        repeat(4) { b ->
                            Box(
                                Modifier.weight(1f).fillMaxHeight()
                                    .padding(horizontal = 2.dp)
                                    .background(
                                        if ((f + b) % 2 == 0) COLORES_PISTA[f]
                                        else COLORES_PISTA[f].copy(alpha = 0.35f),
                                        RoundedCornerShape(6.dp))
                            )
                        }
                    }
                    // Cabezal de reproduccion.
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(avance)
                    ) {
                        Box(
                            Modifier.align(Alignment.CenterEnd)
                                .width(3.dp).fillMaxHeight()
                                .background(tema.texto)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VistaCrecimiento(
    tema: Tema,
    volumenes: List<Float>,
    silencios: List<Boolean>,
    onVolumen: (Int, Float) -> Unit,
    onSilencio: (Int) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Vista Crecimiento — pistas y volumen",
            color = tema.suave, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        PISTAS.forEachIndexed { i, nombre ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .background(tema.panel, RoundedCornerShape(12.dp))
                    .border(1.dp, tema.suave, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(14.dp)
                    .background(COLORES_PISTA[i], RoundedCornerShape(4.dp)))
                Spacer(Modifier.width(10.dp))
                Text(nombre, color = tema.texto, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(76.dp))
                Slider(
                    value = volumenes[i],
                    onValueChange = { onVolumen(i, it) },
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f)
                )
                Text(if (silencios[i]) "M" else "♪",
                    color = if (silencios[i]) Color(0xFFE53935) else tema.acento,
                    fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onSilencio(i) }
                        .padding(8.dp))
            }
        }
    }
}

@Composable
fun VistaPatrones(
    tema: Tema,
    patron: List<List<Boolean>>,
    pasoActual: Int,
    onPaso: (Int, Int) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Patrones — secuenciador por pasos",
            color = tema.suave, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        patron.forEachIndexed { f, fila ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(PISTAS[f], color = tema.texto, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(56.dp))
                fila.forEachIndexed { s, activo ->
                    val esActual = s == pasoActual
                    Box(
                        Modifier.weight(1f).height(40.dp).padding(horizontal = 1.5.dp)
                            .background(
                                when {
                                    activo && esActual -> tema.texto
                                    activo -> COLORES_PISTA[f]
                                    esActual -> tema.acento.copy(alpha = 0.35f)
                                    else -> tema.panel
                                },
                                RoundedCornerShape(6.dp))
                            .border(1.dp, tema.suave, RoundedCornerShape(6.dp))
                            .clickable { onPaso(f, s) }
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Rollo de notas — próximamente con edición completa",
            color = tema.suave, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        // Mini rollo de notas decorativo por ahora.
        Column(
            Modifier.fillMaxWidth().background(tema.panel, RoundedCornerShape(10.dp))
                .border(1.dp, tema.suave, RoundedCornerShape(10.dp))
                .padding(6.dp)
        ) {
            repeat(6) { nota ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    repeat(16) { s ->
                        val hayNota = (s * 2 + nota) % 7 == 0
                        Box(
                            Modifier.weight(1f).height(16.dp)
                                .padding(horizontal = 1.dp)
                                .background(
                                    if (hayNota) tema.acento
                                    else tema.fondo,
                                    RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VistaMezclador(
    tema: Tema,
    volumenes: List<Float>,
    silencios: List<Boolean>,
    tocando: Boolean,
    paso: Int,
    panoramicos: List<Float>,
    efectosPista: List<String>,
    onVolumen: (Int, Float) -> Unit,
    onPanoramico: (Int, Float) -> Unit,
    onEfecto: (Int) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Mezclador — niveles por canal",
            color = tema.suave, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        PISTAS.forEachIndexed { i, nombre ->
            val nivel = if (tocando && !silencios[i]) {
                volumenes[i] * (0.55f + 0.45f * ((paso + i * 3) % 5) / 4f)
            } else 0f
            Column(
                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .background(tema.panel, RoundedCornerShape(12.dp))
                    .border(1.dp, tema.suave, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp)
                        .background(COLORES_PISTA[i], RoundedCornerShape(4.dp)))
                    Spacer(Modifier.width(10.dp))
                    Text(nombre, color = tema.texto, fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(76.dp))
                    Slider(
                        value = volumenes[i],
                        onValueChange = { onVolumen(i, it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${(volumenes[i] * 100).toInt()}%",
                        color = tema.suave, fontSize = 13.sp,
                        modifier = Modifier.width(44.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("L", color = tema.suave, fontSize = 12.sp)
                    Slider(
                        value = panoramicos[i],
                        onValueChange = { onPanoramico(i, it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("R", color = tema.suave, fontSize = 12.sp)
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.background(tema.fondo, RoundedCornerShape(999.dp))
                            .border(1.dp, tema.acento, RoundedCornerShape(999.dp))
                            .clickable { onEfecto(i) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text("FX: " + efectosPista[i], color = tema.acento,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().height(10.dp)
                        .background(tema.fondo, RoundedCornerShape(5.dp))
                ) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(nivel.coerceIn(0f, 1f))
                            .background(
                                if (nivel > 0.85f) Color(0xFFE53935)
                                else tema.acento,
                                RoundedCornerShape(5.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun VistaInstrumentos(tema: Tema, motor: MotorAudio) {
    var instrumento by remember { mutableStateOf(Instrumento.PIANO) }
    var octava by remember { mutableStateOf(0) } // desplazamiento de octava
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Instrumentos virtuales — toca y suena, sin cortes",
            color = tema.suave, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            Instrumento.values().forEach { inst ->
                val activo = inst == instrumento
                Box(
                    Modifier.padding(end = 8.dp)
                        .background(
                            if (activo) tema.acento else tema.panel,
                            RoundedCornerShape(999.dp))
                        .border(1.dp, tema.acento, RoundedCornerShape(999.dp))
                        .clickable { instrumento = inst }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(inst.nombre,
                        color = if (activo) Color.White else tema.texto,
                        fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (instrumento == Instrumento.BATERIA) {
            val golpes = listOf("Bombo", "Tarola", "Hi-hat", "Tom", "Palmas")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                golpes.chunked(2).forEach { fila ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        fila.forEach { nombre ->
                            val golpe = golpes.indexOf(nombre)
                            Box(
                                Modifier.weight(1f).height(92.dp)
                                    .background(tema.panel, RoundedCornerShape(16.dp))
                                    .border(2.dp, tema.acento, RoundedCornerShape(16.dp))
                                    .pointerInput(golpe) {
                                        detectTapGestures(onPress = {
                                            motor.bateria(golpe)
                                            tryAwaitRelease()
                                        })
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(nombre, color = tema.texto, fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold)
                            }
                        }
                        if (fila.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Octava", color = tema.suave, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("−", color = tema.texto, fontSize = 22.sp,
                        modifier = Modifier.clickable {
                            octava = (octava - 1).coerceAtLeast(-2)
                        }.padding(8.dp))
                    Text("${4 + octava}", color = tema.texto, fontSize = 16.sp,
                        fontWeight = FontWeight.Bold)
                    Text("+", color = tema.texto, fontSize = 22.sp,
                        modifier = Modifier.clickable {
                            octava = (octava + 1).coerceAtMost(2)
                        }.padding(8.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Teclado(tema, instrumento, 60 + octava * 12, motor)
            Spacer(Modifier.height(10.dp))
            Text("Mantén presionada la tecla para sostener el sonido; " +
                "al soltar, la salida es suave, sin corte.",
                color = tema.suave, fontSize = 12.sp)
        }
    }
}

@Composable
fun Teclado(tema: Tema, instrumento: Instrumento, notaBase: Int, motor: MotorAudio) {
    // Dos octavas: teclas blancas y negras como un piano de verdad.
    val blancas = listOf(0, 2, 4, 5, 7, 9, 11, 12, 14, 16, 17, 19, 21, 23)
    val negras = listOf(1, 3, 6, 8, 10, 13, 15, 18, 20, 22)
    // Posicion de cada negra en unidades de tecla blanca.
    val posNegras = listOf(1, 2, 4, 5, 6, 8, 9, 11, 12, 13)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(210.dp)
            .background(tema.panel, RoundedCornerShape(12.dp))
            .border(1.dp, tema.suave, RoundedCornerShape(12.dp))
            .padding(6.dp)
    ) {
        val anchoBlanca = maxWidth / blancas.size
        Row(Modifier.fillMaxSize()) {
            blancas.forEach { semitono ->
                val midi = notaBase + semitono
                var presionada by remember(midi, instrumento) { mutableStateOf(false) }
                Box(
                    Modifier.weight(1f).fillMaxHeight().padding(horizontal = 1.dp)
                        .background(
                            if (presionada) tema.acento else Color.White,
                            RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                        .border(1.dp, Color(0xFFB9C9C9),
                            RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                        .pointerInput(midi, instrumento) {
                            detectTapGestures(onPress = {
                                presionada = true
                                motor.tocar(instrumento, midi)
                                tryAwaitRelease()
                                presionada = false
                                motor.soltar(instrumento, midi)
                            })
                        }
                )
            }
        }
        negras.forEachIndexed { i, semitono ->
            val midi = notaBase + semitono
            var presionada by remember(midi, instrumento) { mutableStateOf(false) }
            Box(
                Modifier.offset(x = anchoBlanca * posNegras[i] - anchoBlanca * 0.31f)
                    .width(anchoBlanca * 0.62f).height(128.dp)
                    .background(
                        if (presionada) tema.acento else Color(0xFF173A3A),
                        RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                    .pointerInput(midi, instrumento) {
                        detectTapGestures(onPress = {
                            presionada = true
                            motor.tocar(instrumento, midi)
                            tryAwaitRelease()
                            presionada = false
                            motor.soltar(instrumento, midi)
                        })
                    }
            )
        }
    }
}


fun decodificarLogo(base64: String): androidx.compose.ui.graphics.ImageBitmap {
    val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
    return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        .asImageBitmap()
}
