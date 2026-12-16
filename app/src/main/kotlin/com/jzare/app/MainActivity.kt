package com.jzare.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Esqueleto inicial de Jzare App (etapa 1).
// Interfaz predeterminada Blanco turquesa VST3, como Jzare Pack y
// Jzare VST Granular. Los temas detallados (Bosque, Oceano, Atardecer,
// Neon, Dorado, Minimalista, Estudio realista) se construyen por etapas.
object JzareTema {
    val Fondo = Color(0xFFF2F7F7)
    val Panel = Color(0xFFFFFFFF)
    val Acento = Color(0xFF12B5A5)
    val AcentoSecundario = Color(0xFF0E7C86)
    val Texto = Color(0xFF173A3A)
    val TextoSuave = Color(0xFF5D7A7A)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JzareAppInicio()
        }
    }
}

@Composable
fun JzareAppInicio() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JzareTema.Fondo)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .background(JzareTema.Panel, RoundedCornerShape(16.dp))
                .border(2.dp, JzareTema.Acento, RoundedCornerShape(16.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Jzare App",
                color = JzareTema.Texto,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Donde la improvisación y la estructura conviven",
                color = JzareTema.AcentoSecundario,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Etapa 1: estructura del proyecto. Las funciones de " +
                    "producción se construyen por etapas, conectadas con " +
                    "Jzare DAW y Jzare Web.",
                color = JzareTema.TextoSuave,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
