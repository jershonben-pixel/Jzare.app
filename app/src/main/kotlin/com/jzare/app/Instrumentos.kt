package com.jzare.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

// Instrumentos virtuales de Jzare App, estilo BandLab: sonido sintetizado
// con cuidado para que se escuche natural y sin cortes:
// - Envolventes suaves (ataque y salida con rampas, nada de clics).
// - Cuerda pulsada realista (Karplus-Strong) para guitarra y piano.
// - Brillo segun la fuerza de la nota (velocidad).
// - Reverberacion suave de sala para que respire como audio real.
// - Limitador final para que nunca sature feo.
enum class Instrumento(val nombre: String) {
    PIANO("Piano"),
    GUITARRA("Guitarra"),
    BAJO("Bajo"),
    CUERDAS("Cuerdas"),
    SINTETIZADOR("Sintetizador"),
    BATERIA("Batería")
}

fun frecuenciaDeNota(midi: Int): Double =
    440.0 * 2.0.pow((midi - 69) / 12.0)

private class Voz(
    val instrumento: Instrumento,
    val midi: Int,
    val velocidad: Float,
    val bateria: Int = -1 // 0 bombo, 1 tarola, 2 hi-hat, 3 tom, 4 palmas
) {
    var edad: Long = 0 // muestras desde que nacio
    var soltada: Boolean = false
    var edadSuelta: Long = 0
    var fase: Double = 0.0
    var fase2: Double = 0.0
    var filtro: Double = 0.0
    // Linea de retardo para cuerda pulsada (guitarra / piano).
    var cuerda: FloatArray? = null
    var cuerdaPos: Int = 0
    var muerta: Boolean = false

    fun iniciar(muestreo: Int) {
        val f = frecuenciaDeNota(midi)
        if (instrumento == Instrumento.GUITARRA || instrumento == Instrumento.PIANO) {
            val n = (muestreo / f).toInt().coerceAtLeast(2)
            val buf = FloatArray(n)
            var anterior = 0f
            for (i in 0 until n) {
                // Excitation suave: ruido filtrado, mas brillante si se toca fuerte.
                val ruido = Random.nextFloat() * 2f - 1f
                val mezcla = if (instrumento == Instrumento.PIANO) 0.35f else 0.55f
                val v = ruido * (1f - mezcla) + anterior * mezcla
                buf[i] = v * velocidad
                anterior = v
            }
            cuerda = buf
        }
    }
}

class MotorAudio {
    private val muestreo = 44100
    private var pista: AudioTrack? = null
    @Volatile private var corriendo = false
    private var hilo: Thread? = null
    private val voces = mutableListOf<Voz>()
    private val candado = Any()

    // Reverberacion de sala (peines + pasa-todo, estilo Freeverb ligero).
    private val peines = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
    private val buferPeines = peines.map { FloatArray(it) }
    private val posPeines = IntArray(peines.size)
    private val filtroPeines = DoubleArray(peines.size)
    private val pasatodo = intArrayOf(556, 441, 341, 225)
    private val buferPasatodo = pasatodo.map { FloatArray(it) }
    private val posPasatodo = IntArray(pasatodo.size)

    fun iniciar() {
        if (corriendo) return
        val formato = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .setSampleRate(muestreo)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        val minimo = AudioTrack.getMinBufferSize(
            muestreo, AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_FLOAT)
        pista = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build())
            .setAudioFormat(formato)
            .setBufferSizeInBytes(maxOf(minimo, 8192))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        pista?.play()
        corriendo = true
        hilo = Thread { bucle() }.apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun detener() {
        corriendo = false
        hilo?.join(300)
        pista?.stop()
        pista?.release()
        pista = null
    }

    fun tocar(instrumento: Instrumento, midi: Int, velocidad: Float = 0.85f) {
        iniciar()
        val voz = Voz(instrumento, midi, velocidad.coerceIn(0.05f, 1f))
        voz.iniciar(muestreo)
        synchronized(candado) {
            if (voces.size > 48) voces.removeAt(0)
            voces.add(voz)
        }
    }

    fun soltar(instrumento: Instrumento, midi: Int) {
        synchronized(candado) {
            voces.filter { it.instrumento == instrumento && it.midi == midi && !it.soltada }
                .forEach { it.soltada = true; it.edadSuelta = it.edad }
        }
    }

    fun bateria(golpe: Int, velocidad: Float = 0.95f) {
        iniciar()
        val voz = Voz(Instrumento.BATERIA, 36, velocidad, golpe)
        synchronized(candado) { voces.add(voz) }
    }

    private fun bucle() {
        val bloque = 512
        val salida = FloatArray(bloque * 2)
        while (corriendo) {
            for (i in 0 until bloque) {
                var mezcla = 0.0
                synchronized(candado) {
                    val it = voces.iterator()
                    while (it.hasNext()) {
                        val v = it.next()
                        mezcla += muestraDe(v)
                        v.edad++
                        if (v.muerta) it.remove()
                    }
                }
                val conSala = reverberar(mezcla)
                val final = tanh(conSala * 0.9).toFloat() * 0.92f
                salida[i * 2] = final
                salida[i * 2 + 1] = final
            }
            pista?.write(salida, 0, salida.size, AudioTrack.WRITE_BLOCKING)
        }
    }

    private fun reverberar(entrada: Double): Double {
        var suma = 0.0
        for (c in peines.indices) {
            val buf = buferPeines[c]
            val pos = posPeines[c]
            val leido = buf[pos].toDouble()
            filtroPeines[c] = leido * 0.78 + filtroPeines[c] * 0.22
            buf[pos] = (entrada * 0.35 + filtroPeines[c] * 0.84).toFloat()
            posPeines[c] = (pos + 1) % buf.size
            suma += leido
        }
        var senal = suma / peines.size
        for (c in pasatodo.indices) {
            val buf = buferPasatodo[c]
            val pos = posPasatodo[c]
            val leido = buf[pos].toDouble()
            val salida = -senal + leido
            buf[pos] = (senal + leido * 0.5).toFloat()
            posPasatodo[c] = (pos + 1) % buf.size
            senal = salida
        }
        return entrada + senal * 0.33
    }

    // Envolvente general: ataque suave de 6 ms y salida segun instrumento.
    private fun envolvente(v: Voz, sostenido: Boolean): Double {
        val ataque = (v.edad / (muestreo * 0.006)).coerceAtMost(1.0)
        val t = v.edad.toDouble() / muestreo
        var nivel = when (v.instrumento) {
            Instrumento.PIANO -> exp(-t * 1.15)
            Instrumento.GUITARRA -> exp(-t * 1.7)
            Instrumento.BAJO -> if (sostenido) 0.9 else exp(-t * 2.2)
            Instrumento.CUERDAS ->
                (t / 0.45).coerceAtMost(1.0) * 0.85 // ataque lento de cuerdas
            Instrumento.SINTETIZADOR -> if (sostenido) 0.85 else exp(-t * 3.0)
            Instrumento.BATERIA -> 1.0
        }
        if (v.soltada) {
            val ts = (v.edad - v.edadSuelta).toDouble() / muestreo
            val salida = when (v.instrumento) {
                Instrumento.CUERDAS -> exp(-ts * 3.5)
                Instrumento.PIANO, Instrumento.GUITARRA -> exp(-ts * 9.0)
                else -> exp(-ts * 14.0)
            }
            nivel *= salida
            if (salida < 0.0008) v.muerta = true
        }
        if (!sostenido && nivel < 0.0008 && v.edad > muestreo / 10) v.muerta = true
        if (v.edad > muestreo * 8) v.muerta = true
        return ataque * nivel
    }

    private fun muestraDe(v: Voz): Double {
        val f = frecuenciaDeNota(v.midi)
        val sostenido = v.instrumento == Instrumento.CUERDAS ||
            v.instrumento == Instrumento.SINTETIZADOR ||
            v.instrumento == Instrumento.BAJO
        val env = envolvente(v, sostenido)
        val vel = v.velocidad.toDouble()
        val t = v.edad.toDouble() / muestreo
        return when (v.instrumento) {
            Instrumento.PIANO, Instrumento.GUITARRA -> {
                val buf = v.cuerda ?: return 0.0
                val pos = v.cuerdaPos
                val actual = buf[pos].toDouble()
                val siguiente = buf[(pos + 1) % buf.size].toDouble()
                // Amortiguacion de cuerda: promedio con el siguiente punto,
                // un poco mas de brillo en piano que en guitarra.
                val factor = if (v.instrumento == Instrumento.PIANO) 0.498 else 0.494
                buf[pos] = ((actual + siguiente) * factor * 2.0 * 0.5 +
                    (actual - siguiente) * 0.02).toFloat()
                v.cuerdaPos = (pos + 1) % buf.size
                // Cuerpo: un toque de fundamental para que suene natural.
                val cuerpo = sin(2 * PI * f * t) * exp(-t * 2.4) * 0.22
                (actual * 0.85 + cuerpo) * env * vel
            }
            Instrumento.BAJO -> {
                v.fase += f / muestreo
                val onda = sin(2 * PI * v.fase) +
                    0.35 * sin(4 * PI * v.fase) * exp(-t * 3.0)
                onda * 0.75 * env * vel
            }
            Instrumento.CUERDAS -> {
                v.fase += f / muestreo
                v.fase2 += f * 1.003 / muestreo
                val sierra1 = 2 * (v.fase - kotlin.math.floor(v.fase + 0.5))
                val sierra2 = 2 * (v.fase2 - kotlin.math.floor(v.fase2 + 0.5))
                val crudo = (sierra1 + sierra2) * 0.5
                // Paso bajo suave: cuerdas calidas, sin aspereza.
                v.filtro += 0.08 * (crudo - v.filtro)
                v.filtro * 0.6 * env * vel
            }
            Instrumento.SINTETIZADOR -> {
                val vibrato = 1.0 + 0.004 * sin(2 * PI * 5.2 * t) *
                    (t / 0.6).coerceAtMost(1.0)
                v.fase += f * vibrato / muestreo
                val sierra = 2 * (v.fase - kotlin.math.floor(v.fase + 0.5))
                v.filtro += 0.22 * (sierra - v.filtro)
                v.filtro * 0.55 * env * vel
            }
            Instrumento.BATERIA -> golpeBateria(v, t) * vel
        }
    }

    private fun golpeBateria(v: Voz, t: Double): Double {
        val ruido = Random.nextDouble() * 2 - 1
        return when (v.bateria) {
            0 -> { // Bombo: seno que baja de tono, golpe redondo.
                val f = 120.0 * exp(-t * 22.0) + 42.0
                v.fase += f / muestreo
                val s = sin(2 * PI * v.fase) * exp(-t * 9.0)
                if (t > 0.55) v.muerta = true
                s * 1.05
            }
            1 -> { // Tarola: ruido con cuerpo.
                v.filtro += 0.35 * (ruido - v.filtro)
                val cuerpo = sin(2 * PI * 190 * t) * exp(-t * 28.0) * 0.6
                val s = (ruido - v.filtro) * exp(-t * 16.0) * 0.75 + cuerpo
                if (t > 0.4) v.muerta = true
                s
            }
            2 -> { // Hi-hat: ruido agudo y corto, con salida suave.
                v.filtro += 0.12 * (ruido - v.filtro)
                val s = (ruido - v.filtro) * exp(-t * 55.0) * 0.5
                if (t > 0.18) v.muerta = true
                s
            }
            3 -> { // Tom.
                val f = 165.0 * exp(-t * 7.0) + 88.0
                v.fase += f / muestreo
                val s = sin(2 * PI * v.fase) * exp(-t * 7.5) * 0.9
                if (t > 0.7) v.muerta = true
                s
            }
            else -> { // Palmas: rafagas de ruido.
                val rafaga = if ((t * 90).toInt() % 2 == 0 || t > 0.09) 1.0 else 0.25
                v.filtro += 0.3 * (ruido - v.filtro)
                val s = (ruido - v.filtro) * exp(-t * 13.0) * rafaga * 0.8
                if (t > 0.45) v.muerta = true
                s
            }
        }
    }
}
