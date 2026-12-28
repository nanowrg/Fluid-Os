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
| **Última versión** | `v13.0.0` |
| **Última actualización** | 2026-12-28 19:36 UTC |
| **Origen de compilación** | Automática (`manual`) |
| **Descargas** | [Releases de nanowrg/Fluid-Os](https://github.com/nanowrg/Fluid-Os/releases/latest) |

### Cambios recientes

- `2026-12-27` · feat(ecosystem): add Fluid Ecosystem widget and dashboard overview (`eacda9d`)
- `2026-12-27` · feat(security): add biometric auth and foreground service for fasting timer (`8a9617b`)
- `2026-12-27` · feat(fit): expand fitness module with routines, water entries, and smoking trackers (`b22471a`)
- `2026-12-27` · feat: add ecosystem support for Fit, Habits, and DCA (`e840e3b`)
- `2026-12-24` · feat(theme): adopt official Apple HIG iOS semantic tokens and typography (`ef391c0`)
- `2026-12-23` · feat: increase max idea title length to 1200 and limit tags to 5 (`0dd5e08`)
- `2026-12-23` · test(CI): cache Robolectric runtime and pre-fetch SDK 36 (`37c659a`)
- `2026-12-23` · feat(ai): enhance bioneural ecosystem with proactive nudges and peak window context (`0b6e7b0`)

<!-- AUTO-UPDATE:END -->
