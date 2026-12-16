# Jzare App

**Jzare App** es la app de celular (Android) del ecosistema Jzare: producción
musical en el teléfono, conectada con **Jzare DAW** (Windows, repositorio
`Jzare.daw`) y **Jzare Web**, como BandLab con Cakewalk.

Los proyectos y archivos de audio (WAV, MP3, FLAC) se pasan entre celular,
web y PC con la misma cuenta. Incluye las versiones para teléfono de los dos
módulos de la casa:

- **Jzare Pack** — instrumentos y efectos.
- **Jzare VST Granular** — efecto granular.

## Funciones

- Vista de clips en vivo y vista de arreglo adaptadas a pantalla chica, con
  desplazamiento.
- Modo patrones: rack de canales paso a paso y rollo de notas.
- Transporte: play, stop, grabar, loop, tempo en BPM, compás y metrónomo
  con cuenta de entrada.
- Grabación con el micrófono eligiendo entrada y canal, monitoreo y tomas.
- Mezclador con faders, paneo, mute, solo y medidores.
- Efectos nativos en todos los modos: ecualizador, compresor, limitador,
  reverb, delay, chorus, saturación y filtro.
- Automatización, edición de audio (cortar, fundidos, warp, tono).
- Importar y exportar WAV/MP3/FLAC; guardar proyectos y sincronizarlos con
  Jzare DAW y Jzare Web.
- Deshacer/rehacer y guardado automático.

## Diseño y temas

La interfaz predeterminada es **Blanco turquesa VST3**: blanca con líneas y
acentos turquesa, como Jzare Pack y Jzare VST Granular.

Temas detallados incluidos:

- Blanco turquesa VST3 (predeterminado)
- Bosque (naturaleza: troncos, hojas y luz)
- Océano (olas, burbujas y luz marina)
- Atardecer
- Neón
- Dorado
- Minimalista
- Estudio realista (cuarto de estudio de fondo, mezclador como consola con
  tornillos visibles)

La elección de tema se guarda en el dispositivo.

## Estado

Etapa 1: estructura del proyecto Android (Kotlin con Jetpack Compose) y
especificación de diseño. Las funciones se construyen por etapas.
