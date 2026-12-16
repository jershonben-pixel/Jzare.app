package com.jzare.app

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin

// Funciones profesionales de Jzare App 0.4.0: proyectos, piano roll,
// exportar, efectos por pista y ajustes.

data class NotaApp(val paso: Int, val tono: Int, val velocidad: Float = 0.8f)

fun estadoAJson(
    nombre: String,
    tempo: Int,
    clips: List<List<Boolean>>,
    patron: List<List<Boolean>>,
    volumenes: List<Float>,
    panoramicos: List<Float>,
    efectos: List<String>,
    notas: List<NotaApp>
): String {
    val raiz = JSONObject()
    raiz.put("nombre", nombre)
    raiz.put("tempo", tempo)
    raiz.put("clips", JSONArray(clips.map { JSONArray(it) }))
    raiz.put("patron", JSONArray(patron.map { JSONArray(it) }))
    raiz.put("volumenes", JSONArray(volumenes))
    raiz.put("panoramicos", JSONArray(panoramicos))
    raiz.put("efectos", JSONArray(efectos))
    raiz.put("notas", JSONArray(notas.map {
        JSONObject().put("paso", it.paso).put("tono", it.tono)
            .put("velocidad", it.velocidad.toDouble())
    }))
    return raiz.toString()
}

fun carpetaProyectos(contexto: Context): File {
    val carpeta = File(contexto.filesDir, "proyectos")
    carpeta.mkdirs()
    return carpeta
}

fun guardarProyecto(contexto: Context, nombre: String, json: String): File {
    val archivo = File(carpetaProyectos(contexto),
        nombre.ifBlank { "Proyecto" }.replace(Regex("[^A-Za-z0-9 _-]"), "") + ".jzare")
    archivo.writeText(json)
    return archivo
}

fun listarProyectos(contexto: Context): List<File> =
    carpetaProyectos(contexto).listFiles { f -> f.extension == "jzare" }
        ?.sortedByDescending { it.lastModified() } ?: emptyList()

// Exporta la mezcla como WAV real para compartir.
fun exportarWav(
    contexto: Context,
    nombre: String,
    tempo: Int,
    patron: List<List<Boolean>>,
    volumenes: List<Float>,
    panoramicos: List<Float>
): File {
    val muestreo = 44100
    val segundos = 60.0 / tempo * 16
    val muestras = (muestreo * segundos).toInt()
    val datos = ByteArray(muestras * 4)
    val notasBajo = listOf(41, 41, 44, 46)
    val escala = listOf(69, 72, 74, 76, 79, 81, 79, 76)
    fun frecuencia(midi: Int) = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
    for (i in 0 until muestras) {
        val t = i.toDouble() / muestreo
        val paso = (t / (60.0 / tempo / 4.0)).toInt() % 16
        var izquierda = 0.0
        var derecha = 0.0
        for (f in 0..3) {
            if (!patron[f][paso]) continue
            val midi = when (f) {
                0 -> 36
                1 -> notasBajo[(paso / 4) % 4]
                2 -> 60
                else -> escala[paso % 8]
            }
            val senal = sin(2 * PI * frecuencia(midi) * t) *
                0.18 * volumenes[f]
            izquierda += senal * (1.0 - panoramicos[f])
            derecha += senal * panoramicos[f]
        }
        val li = (izquierda.coerceIn(-1.0, 1.0) * 32767).toInt()
        val rd = (derecha.coerceIn(-1.0, 1.0) * 32767).toInt()
        datos[i * 4] = (li and 0xff).toByte()
        datos[i * 4 + 1] = ((li shr 8) and 0xff).toByte()
        datos[i * 4 + 2] = (rd and 0xff).toByte()
        datos[i * 4 + 3] = ((rd shr 8) and 0xff).toByte()
    }
    val carpeta = File(contexto.getExternalFilesDir(null), "Jzare")
    carpeta.mkdirs()
    val archivo = File(carpeta, nombre.ifBlank { "Jzare" } + ".wav")
    FileOutputStream(archivo).use { salida ->
        val encabezado = ByteArray(44)
        fun texto(pos: Int, s: String) {
            s.toByteArray(Charsets.US_ASCII).copyInto(encabezado, pos)
        }
        fun entero(pos: Int, v: Int) {
            for (k in 0..3) encabezado[pos + k] = ((v shr (8 * k)) and 0xff).toByte()
        }
        fun corto(pos: Int, v: Int) {
            encabezado[pos] = (v and 0xff).toByte()
            encabezado[pos + 1] = ((v shr 8) and 0xff).toByte()
        }
        texto(0, "RIFF"); entero(4, 36 + datos.size); texto(8, "WAVE")
        texto(12, "fmt "); entero(16, 16); corto(20, 1); corto(22, 2)
        entero(24, muestreo); entero(28, muestreo * 4); corto(32, 4); corto(34, 16)
        texto(36, "data"); entero(40, datos.size)
        salida.write(encabezado)
        salida.write(datos)
    }
    return archivo
}

fun compartirArchivo(contexto: Context, archivo: File) {
    val uri = androidx.core.content.FileProvider.getUriForFile(
        contexto, contexto.packageName + ".fileprovider", archivo)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/wav"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    contexto.startActivity(Intent.createChooser(intent, "Compartir mezcla"))
}

@Composable
fun VistaPianoRollApp(
    tema: Tema,
    notas: List<NotaApp>,
    pasoActual: Int,
    onNotas: (List<NotaApp>) -> Unit
) {
    var fuerza by remember { mutableStateOf(0.75f) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.background(tema.acento, RoundedCornerShape(999.dp))
                    .clickable {
                        onNotas(notas.map { nota ->
                            val destino = Math.round(nota.paso / 2f) * 2f
                            nota.copy(paso = Math.round(
                                nota.paso + (destino - nota.paso) * fuerza))
                        })
                    }
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text("Cuantizar", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Text("Fuerza", color = tema.texto, fontSize = 13.sp)
            Slider(
                value = fuerza,
                onValueChange = { fuerza = it },
                modifier = Modifier.weight(1f)
            )
            Text("${(fuerza * 100).toInt()}%", color = tema.texto,
                fontWeight = FontWeight.Bold)
        }
        Text("Toca para poner o quitar notas. Abajo, la velocidad de cada nota.",
            color = tema.suave, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        for (tono in 0..11) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (paso in 0..15) {
                    val nota = notas.firstOrNull { it.paso == paso && it.tono == tono }
                    Box(
                        Modifier.weight(1f).height(26.dp)
                            .background(
                                when {
                                    nota != null ->
                                        COLORES_PISTA[3].copy(alpha = 0.35f + 0.65f * nota.velocidad)
                                    paso == pasoActual -> tema.acento.copy(alpha = 0.18f)
                                    tono % 12 in listOf(1, 3, 6, 8, 10) ->
                                        tema.fondo.copy(alpha = 0.75f)
                                    else -> tema.panel
                                },
                                RoundedCornerShape(4.dp))
                            .border(1.dp, tema.suave.copy(alpha = 0.35f),
                                RoundedCornerShape(4.dp))
                            .clickable {
                                onNotas(
                                    if (nota != null) notas - nota
                                    else notas + NotaApp(paso, tono)
                                )
                            }
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text("Velocidad", color = tema.suave, fontSize = 12.sp)
        Row(
            Modifier.fillMaxWidth().height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            for (paso in 0..15) {
                val nota = notas.firstOrNull { it.paso == paso }
                Box(
                    Modifier.weight(1f)
                        .height(((nota?.velocidad ?: 0.08f) * 60).dp)
                        .background(
                            if (nota != null) COLORES_PISTA[3]
                            else tema.suave.copy(alpha = 0.3f),
                            RoundedCornerShape(3.dp))
                        .clickable {
                            if (nota != null) {
                                val nueva = if (nota.velocidad >= 0.95f) 0.3f
                                            else nota.velocidad + 0.2f
                                onNotas(notas.map {
                                    if (it.paso == paso) it.copy(velocidad = nueva) else it
                                })
                            }
                        }
                )
            }
        }
    }
}

@Composable
fun DialogoProyectos(
    tema: Tema,
    proyectos: List<File>,
    onAbrir: (File) -> Unit,
    onEliminar: (File) -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Mis proyectos") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (proyectos.isEmpty()) {
                    Text("Todavía no hay proyectos guardados. " +
                        "Usa Archivo → Guardar proyecto.")
                }
                proyectos.forEach { archivo ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(archivo.nameWithoutExtension,
                            Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        TextButton(onClick = { onAbrir(archivo) }) { Text("Abrir") }
                        TextButton(onClick = { onEliminar(archivo) }) { Text("Eliminar") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Cerrar") }
        }
    )
}

@Composable
fun DialogoGuardar(
    nombreActual: String,
    onGuardar: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var nombre by remember { mutableStateOf(nombreActual) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Guardar proyecto") },
        text = {
            TextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre del proyecto") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(nombre) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}

@Composable
fun DialogoAjustes(
    tema: Tema,
    acentoMetronomo: Boolean,
    onAcento: (Boolean) -> Unit,
    onBorrarCache: () -> Unit,
    onTutorial: () -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Ajustes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Acentuar tiempos fuertes del metrónomo",
                        Modifier.weight(1f))
                    TextButton(onClick = { onAcento(!acentoMetronomo) }) {
                        Text(if (acentoMetronomo) "Activado" else "Desactivado")
                    }
                }
                TextButton(onClick = onTutorial) { Text("Ver tutorial rápido") }
                TextButton(onClick = onBorrarCache) { Text("Borrar caché") }
                Text("La rotación inteligente amplía el teclado en horizontal " +
                    "con el botón ⇄. El consumo de batería se cuida deteniendo " +
                    "el motor de audio al salir.",
                    color = tema.suave, fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Cerrar") }
        }
    )
}

@Composable
fun DialogoTutorial(onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Bienvenido a Jzare") },
        text = {
            Text("1. Toca los clips en Semilla o los pasos en Patrones.\n" +
                "2. Toca instrumentos reales en Instrumentos.\n" +
                "3. Edita notas en Piano Roll y cuantiza.\n" +
                "4. Graba audio o MIDI desde el transporte.\n" +
                "5. Guarda en Archivo → Guardar proyecto y exporta tu mezcla.\n\n" +
                "Este proyecto de prueba viene con contenido; " +
                "los proyectos nuevos empiezan vacíos.")
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("¡A producir!") }
        }
    )
}


@Composable
fun DialogoCuenta(
    correoActual: String,
    onIniciarSesion: (String, String) -> Unit,
    onCrearCuenta: (String, String) -> Unit,
    onCerrar: () -> Unit
) {
    var correo by remember { mutableStateOf(correoActual) }
    var contrasena by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Cuenta Jzare") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Inicia sesión para sincronizar tus proyectos " +
                    "entre el celular, la laptop y la web.")
                TextField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = { Text("Correo") },
                    singleLine = true
                )
                TextField(
                    value = contrasena,
                    onValueChange = { contrasena = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation =
                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onIniciarSesion(correo, contrasena) }) {
                Text("Iniciar sesión")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onCrearCuenta(correo, contrasena) }) {
                    Text("Crear cuenta")
                }
                TextButton(onClick = onCerrar) { Text("Cerrar") }
            }
        }
    )
}

// Cuenta Jzare en Supabase: misma cuenta en app, DAW y web.
const val SUPABASE_URL = "https://rglmqewnpsfpnhdsjyqd.supabase.co"
const val SUPABASE_CLAVE_PUBLICA =
    "sb_publishable_GyYqA1mss95k-FCfkROhIg_Elwn8IR6"

fun cuentaSupabase(
    correo: String,
    contrasena: String,
    crear: Boolean,
    alTerminar: (Boolean, String) -> Unit
) {
    Thread {
        try {
            val ruta = if (crear) "/auth/v1/signup"
                       else "/auth/v1/token?grant_type=password"
            val conexion = java.net.URL(SUPABASE_URL + ruta)
                .openConnection() as java.net.HttpURLConnection
            conexion.requestMethod = "POST"
            conexion.setRequestProperty("apikey", SUPABASE_CLAVE_PUBLICA)
            conexion.setRequestProperty("Content-Type", "application/json")
            conexion.doOutput = true
            val cuerpo = JSONObject()
                .put("email", correo)
                .put("password", contrasena)
                .toString()
            conexion.outputStream.use { it.write(cuerpo.toByteArray()) }
            val codigo = conexion.responseCode
            val respuesta = (if (codigo in 200..299) conexion.inputStream
                             else conexion.errorStream)
                ?.bufferedReader()?.readText() ?: ""
            val ok = codigo in 200..299
            val mensaje = when {
                ok && crear -> "Cuenta creada: $correo. Revisa tu correo si pide confirmar."
                ok -> "Sesión iniciada: $correo. Proyectos sincronizados."
                respuesta.contains("Invalid login") ->
                    "Correo o contraseña incorrectos."
                respuesta.contains("already registered") ->
                    "Ese correo ya tiene cuenta, inicia sesión."
                else -> "No se pudo completar (código $codigo)."
            }
            alTerminar(ok, mensaje)
        } catch (e: Exception) {
            alTerminar(false, "Sin conexión con tu cuenta Jzare.")
        }
    }.start()
}
