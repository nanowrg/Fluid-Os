<div align="center">

# Fluid OS

**Ecosistema móvil de organización inteligente, hábitos, bienestar y proyectos con Gemini AI.**

Integra ideas, proyectos, recordatorios, Fit, Hábitos, DCA y un asistente bioneural en una aplicación Android nativa con Kotlin y Jetpack Compose.

[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)

[Descargar última versión](https://github.com/nanowrg/Fluid-Os/releases/latest) · [Reportar un problema](https://github.com/nanowrg/Fluid-Os/issues)

</div>

---

## Acerca del proyecto

Fluid OS es un organizador inteligente diseñado para centralizar tu día a día: ideas, proyectos, recordatorios, métricas de bienestar y seguimiento de hábitos. Combina una interfaz fluida inspirada en los tokens semánticos de Apple HIG / iOS con un ecosistema bioneural impulsado por **Gemini AI**.

## Funcionalidades principales

### Ecosistema Fluid
- **Dashboard unificado y widget** con vista rápida del estado del ecosistema.
- **Módulos integrados** para **Fit** (rutinas, registro de agua y seguimiento de hábitos), **Hábitos** y **DCA**.
- **Temporizador de ayuno** con servicio en primer plano y protección mediante **autenticación biométrica**.

### Asistente bioneural con IA
- Sugerencias y recordatorios proactivos (*nudges*) basados en tu contexto y ventanas de energía (*peak window*).
- Organización inteligente de ideas y proyectos con títulos extendidos y etiquetas.

### Interfaz y seguridad
- Tokens semánticos y tipografía inspirados en **Apple HIG / iOS**.
- Superficies animadas con gradientes espaciales y tarjetas fluidas (*FluidCard*).
- Respaldo y sincronización con Firebase y reglas de seguridad en Firestore.

## Descargar e instalar

Consulta [Releases](https://github.com/nanowrg/Fluid-Os/releases/latest) para descargar el APK compilado más reciente.

## Compilar y probar

```bash
git clone https://github.com/nanowrg/Fluid-Os.git
cd Fluid-Os
./gradlew assembleDebug
```

Para ejecutar las pruebas unitarias:

```bash
./gradlew :app:testDebugUnitTest
```

## Tecnologías

- Kotlin y Jetpack Compose / Material 3
- Firebase (Firestore & Auth) y Gemini AI
- Gradle Kotlin DSL y GitHub Actions

---

<!-- AUTO-UPDATE:START -->
## Novedades y última compilación

| Campo | Detalle |
| --- | --- |
| **Última versión** | `v15.0.0` |
| **Última actualización** | 2026-12-31 17:00 UTC |
| **Origen de compilación** | Automática (`push` a `main`) |
| **Descargas** | [Releases de nanowrg/Fluid-Os](https://github.com/nanowrg/Fluid-Os/releases/latest) |

### Cambios recientes

- `2026-12-31` · @@ -1p feat(build): enable release code shrinking and update ProGuard rules (`bbab973`)
- `2026-12-30` · feat(crypto): add secure SimpleFX API integration and UI enhancements (`4b79cd5`)
- `2026-12-29` · feat(ecosystem): add cross-device settings sync support (`8c4a056`)
- `2026-12-28` · fix(update): update default GitHub repository name (`d1949be`)
- `2026-12-28` · feat(update): implement in-app application update feature (`ddc010c`)
- `2026-12-27` · feat(ecosystem): add Fluid Ecosystem widget and dashboard overview (`eacda9d`)
- `2026-12-27` · feat(security): add biometric auth and foreground service for fasting timer (`8a9617b`)
- `2026-12-27` · feat(fit): expand fitness module with routines, water entries, and smoking trackers (`b22471a`)

<!-- AUTO-UPDATE:END -->
