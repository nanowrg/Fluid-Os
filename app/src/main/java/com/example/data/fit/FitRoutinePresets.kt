package com.example.data.fit

import java.util.Calendar

data class RoutineExercise(
    val name: String,
    val volume: String,
    val instruction: String
)

data class RoutineSession(
    val title: String,
    val subtitle: String,
    val exercises: List<RoutineExercise>,
    val closingNote: String
)

data class FixedRoutinePreset(
    val id: String,
    val shortLabel: String,
    val title: String,
    val daysLabel: String,
    val focusSummary: String,
    val morning: RoutineSession,
    val afternoon: RoutineSession
)

/**
 * The 3 fixed hybrid routines configured for the Fit mini-app.
 * Users cannot create custom routines; they check off Mañana / Tarde and open
 * full-screen reading view to follow instructions cleanly.
 */
object FitRoutinePresets {

    val ROUTINE_A = FixedRoutinePreset(
        id = "routine_a",
        shortLabel = "Rutina A",
        title = "Resistencia Metabólica + Fuerza Articular",
        daysLabel = "Lunes y Jueves",
        focusSummary = "Bajo impacto · Protección de rodillas y espalda",
        morning = RoutineSession(
            title = "Bloque de Resistencia Metabólica (Bajo Impacto)",
            subtitle = "Realizar este bloque completo un total de 4 veces sin descanso entre ejercicios.",
            exercises = listOf(
                RoutineExercise(
                    name = "Trote de Activación",
                    volume = "2 min",
                    instruction = "Realiza una marcha en el sitio subiendo las rodillas rítmicamente. Mantén siempre un pie en contacto con el suelo para evitar el impacto."
                ),
                RoutineExercise(
                    name = "Marcha de Potencia",
                    volume = "100 pasos",
                    instruction = "Sustituye los saltos por 100 pasos de marcha muy rápida y enérgica. Mueve los brazos con fuerza como si estuvieras corriendo; esto eleva las pulsaciones sin golpear tus rodillas."
                ),
                RoutineExercise(
                    name = "Trote de Transición",
                    volume = "2 min",
                    instruction = "Baja un poco la intensidad pero no te detengas, mantén el movimiento de marcha."
                ),
                RoutineExercise(
                    name = "Step Jacks",
                    volume = "30 reps",
                    instruction = "Sustituye los Jumping Jacks. Abre y cierra brazos y piernas lateralmente pero eliminando el salto. Da un paso lateral rápido a la derecha, vuelve al centro, y luego a la izquierda."
                )
            ),
            closingNote = "Esfuerzo final: Al terminar las 4 rondas, trota o marcha rápido en tu espacio de 4×3 metros hasta que sientas que te falta el aliento (umbral de fatiga)."
        ),
        afternoon = RoutineSession(
            title = "Bloque de Fuerza y Protección Articular",
            subtitle = "Realiza 3 series de cada ejercicio. Descansa 45 segundos entre series.",
            exercises = listOf(
                RoutineExercise(
                    name = "Flexiones Inclinadas",
                    volume = "10–12 reps",
                    instruction = "Apóyate en una mesa firme o el sofá. Mantén el cuerpo recto y baja el pecho de forma controlada."
                ),
                RoutineExercise(
                    name = "Sentadilla de Caja",
                    volume = "12 reps",
                    instruction = "Usa una silla. Tarda 3 segundos completos en bajar hasta apenas rozar el asiento y sube de forma explosiva en 1 segundo."
                ),
                RoutineExercise(
                    name = "Zancada Estática",
                    volume = "8 reps/pierna",
                    instruction = "No des pasos hacia adelante. Mantén una posición fija de piernas abiertas (una adelante y otra atrás) y simplemente baja la rodilla trasera hacia el suelo y sube."
                ),
                RoutineExercise(
                    name = "Plancha de Rodillas",
                    volume = "30 seg",
                    instruction = "Apoya antebrazos y rodillas. Mantén el abdomen contraído para proteger la espalda."
                ),
                RoutineExercise(
                    name = "Puente de Glúteo",
                    volume = "15 reps",
                    instruction = "Boca arriba, eleva la cadera y aprieta los glúteos 2 segundos arriba antes de bajar."
                )
            ),
            closingNote = "Cierre y recuperación: Camina suavemente en 4×3 m durante 2 min para soltar los músculos.\n\nSlow Jogging (2 min): Trote suave rítmico apoyando el metatarso con pasos cortos (180 ppm). Impacto cero."
        )
    )

    val ROUTINE_B = FixedRoutinePreset(
        id = "routine_b",
        shortLabel = "Rutina B",
        title = "Resistencia Aeróbica + Cardio-Fuerza",
        daysLabel = "Martes y Viernes",
        focusSummary = "Quema de grasa (LISS) · Impacto cero",
        morning = RoutineSession(
            title = "Resistencia Aeróbica y Quema de Grasa",
            subtitle = "Enfoque: Resistencia cardiovascular pura y limpieza pulmonar (LISS).",
            exercises = listOf(
                RoutineExercise(
                    name = "Caminata de 4 km",
                    volume = "4 km",
                    instruction = "Mantén un ritmo enérgico y constante. El objetivo es sudar un poco pero ser capaz de mantener una conversación."
                ),
                RoutineExercise(
                    name = "Técnica Respiratoria",
                    volume = "Toda la caminata",
                    instruction = "Inhala profundamente por la nariz durante 4 pasos y exhala de forma controlada por la boca durante 6 pasos. Esto maximiza tu capacidad pulmonar y entrena tu diafragma."
                ),
                RoutineExercise(
                    name = "Shadow Boxing",
                    volume = "3 min al regresar",
                    instruction = "En tu espacio de 4×3 m, lanza golpes al aire (jabs, cruces, ganchos) de forma fluida. Mueve los pies y el torso. Es excelente para soltar la tensión de los hombros tras la caminata."
                )
            ),
            closingNote = "Mantén los hombros relajados y la postura erguida durante todo el recorrido."
        ),
        afternoon = RoutineSession(
            title = "Cardio-Fuerza de Impacto Cero",
            subtitle = "Realizar este bloque completo un total de 4 veces.",
            exercises = listOf(
                RoutineExercise(
                    name = "Trotar",
                    volume = "2 min",
                    instruction = "Marcha rítmica en el sitio sin saltar, moviendo los brazos."
                ),
                RoutineExercise(
                    name = "Burpees de Bajo Impacto",
                    volume = "10 reps",
                    instruction = "Sustituye el salto inicial y final: de pie, apoya las manos en el suelo, lleva un pie atrás, luego el otro (plancha), vuelve a traer un pie adelante, el otro y ponte de pie estirando los brazos al techo. Cero impacto, misma fuerza."
                ),
                RoutineExercise(
                    name = "Trotar",
                    volume = "2 min",
                    instruction = "Marcha de recuperación activa."
                ),
                RoutineExercise(
                    name = "Mountain Climbers de pie",
                    volume = "30 seg",
                    instruction = "En lugar de ir al suelo, quédate de pie y lleva las rodillas al pecho alternando lo más rápido que puedas, coordinando con los brazos como si escalaras una pared. Protege tus muñecas y rodillas."
                ),
                RoutineExercise(
                    name = "Trotar",
                    volume = "2 min",
                    instruction = "Marcha suave."
                ),
                RoutineExercise(
                    name = "Criss Cross de pie",
                    volume = "20 reps",
                    instruction = "De pie, con las manos detrás de la nuca, lleva la rodilla derecha hacia el codo izquierdo (girando el torso) y viceversa. Es el mejor ejercicio abdominal para proteger la espalda baja."
                )
            ),
            closingNote = "Estiramientos finales: Mantén 30 segundos cada estiramiento de gemelos (apoyado en la pared) y cuádriceps (sujetando el pie por detrás).\n\nSlow Jogging (2 min): Trote suave rítmico en 4×3 m apoyando el metatarso con pasos cortos (180 ppm). Impacto cero."
        )
    )

    val ROUTINE_C = FixedRoutinePreset(
        id = "routine_c",
        shortLabel = "Rutina C",
        title = "Movilidad Dinámica + Core Isométrico",
        daysLabel = "Miércoles y Sábado",
        focusSummary = "Agilidad lateral · Control postural y glúteo",
        morning = RoutineSession(
            title = "Resistencia y Movilidad Dinámica",
            subtitle = "Enfoque: Activar el metabolismo y mejorar la agilidad lateral en espacio reducido.",
            exercises = listOf(
                RoutineExercise(
                    name = "Marcha Militar",
                    volume = "5 min",
                    instruction = "Camina con energía sin despegar las puntas de los pies del suelo para evitar impacto. Balancea los brazos con fuerza."
                ),
                RoutineExercise(
                    name = "Pasos Laterales",
                    volume = "3 × 1 min",
                    instruction = "En tu espacio de 4 metros, desplázate de lado a lado manteniendo las rodillas ligeramente flexionadas. Esto fortalece los estabilizadores de la cadera."
                ),
                RoutineExercise(
                    name = "Flexiones en Pared",
                    volume = "15 reps",
                    instruction = "Mantén un ritmo fluido para trabajar la resistencia. Separa los pies de la pared para aumentar la dificultad."
                ),
                RoutineExercise(
                    name = "Escaladores de pie",
                    volume = "20 reps",
                    instruction = "Sustituye elevación de piernas. De pie, lleva la rodilla al pecho de forma rítmica. Es la versión segura para tu espalda baja."
                )
            ),
            closingNote = "Cierre: 2 min de caminata suave para soltar piernas."
        ),
        afternoon = RoutineSession(
            title = "Core, Glúteo y Control Isométrico",
            subtitle = "Realizar este bloque completo un total de 4 veces.",
            exercises = listOf(
                RoutineExercise(
                    name = "Trotar",
                    volume = "2 min",
                    instruction = "Marcha suave de calentamiento."
                ),
                RoutineExercise(
                    name = "Plancha",
                    volume = "30 seg",
                    instruction = "Puedes hacerla sobre antebrazos (en el suelo o apoyado en un sofá para que sea más leve). Mantén el cuerpo como una línea recta."
                ),
                RoutineExercise(
                    name = "Trotar",
                    volume = "2 min",
                    instruction = "Marcha rítmica."
                ),
                RoutineExercise(
                    name = "Puente de Glúteos",
                    volume = "20 reps",
                    instruction = "Boca arriba, eleva la cadera. Busca un ritmo constante sin tocar el suelo con la pelvis entre repeticiones."
                ),
                RoutineExercise(
                    name = "Trotar",
                    volume = "2 min",
                    instruction = "Marcha rítmica."
                ),
                RoutineExercise(
                    name = "Sentadillas Isométricas en Pared",
                    volume = "20–30 seg",
                    instruction = "Apoya la espalda en la pared y baja como si te sentaras en el aire. Fortalece los cuádriceps y protege los tendones de la rodilla."
                ),
                RoutineExercise(
                    name = "Sentadillas Dinámicas",
                    volume = "10 reps",
                    instruction = "Hazlas normales (sin pared) pero con rango de movimiento controlado."
                ),
                RoutineExercise(
                    name = "Superman",
                    volume = "12 reps",
                    instruction = "Tumbado boca abajo, levanta ligeramente el pecho y las manos del suelo. Vital para tu postura tras trabajar el abdomen."
                )
            ),
            closingNote = "Recuperación final (5 min): Respiración diafragmática 4-4-8 (Inhala 4 s, mantén 4 s, exhala 8 s). Calma el sistema nervioso y ayuda a la recuperación muscular.\n\nSlow Jogging (2 min): Trote suave rítmico apoyando el metatarso con pasos cortos (180 ppm). Impacto cero."
        )
    )

    val allRoutines: List<FixedRoutinePreset> = listOf(ROUTINE_A, ROUTINE_B, ROUTINE_C)

    fun byId(id: String): FixedRoutinePreset =
        allRoutines.firstOrNull { it.id == id } ?: ROUTINE_A

    /**
     * Maps a dateKey ("yyyy-MM-dd") to the scheduled routine preset, or null on Sunday (Descanso).
     */
    fun scheduledForDateKey(dateKey: String): FixedRoutinePreset? {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance()
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                cal.set(y, m - 1, d, 12, 0, 0)
            }
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY, Calendar.THURSDAY -> ROUTINE_A
            Calendar.TUESDAY, Calendar.FRIDAY -> ROUTINE_B
            Calendar.WEDNESDAY, Calendar.SATURDAY -> ROUTINE_C
            else -> null // Domingo: descanso activo
        }
    }

    fun dayNameSpanish(dateKey: String): String {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance()
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                cal.set(y, m - 1, d, 12, 0, 0)
            }
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Lunes"
            Calendar.TUESDAY -> "Martes"
            Calendar.WEDNESDAY -> "Miércoles"
            Calendar.THURSDAY -> "Jueves"
            Calendar.FRIDAY -> "Viernes"
            Calendar.SATURDAY -> "Sábado"
            else -> "Domingo"
        }
    }
}

/**
 * Hour-by-hour metabolic phase metadata for intermittent fasting.
 */
data class FastingMetabolicPhase(
    val startHour: Int,
    val endHour: Int,
    val title: String,
    val shortTag: String,
    val description: String,
    val colorHex: Long
)

object FastingMetabolicPhases {
    val phases: List<FastingMetabolicPhase> = listOf(
        FastingMetabolicPhase(0, 4, "Digestión y absorción", "DIGESTIÓN", "El cuerpo procesa glucosa y eleva insulina para almacenar energía.", 0xFF60A5FA),
        FastingMetabolicPhase(4, 8, "Descenso glucémico", "GLUCOSA ↓", "La glucosa en sangre e insulina empiezan a bajar de forma gradual.", 0xFF38BDF8),
        FastingMetabolicPhase(8, 12, "Agotamiento de glucógeno", "GLUCÓGENO", "El hígado libera sus reservas para mantener la energía estable.", 0xFF2DD4BF),
        FastingMetabolicPhase(12, 16, "Quema de grasa activa", "LIPÓLISIS", "Cambio metabólico: el cuerpo recurre a los ácidos grasos.", 0xFF34D399),
        FastingMetabolicPhase(16, 18, "Cetosis leve + renovación", "CETOSIS LEVE", "Suben los cuerpos cetónicos y comienza la limpieza celular.", 0xFFA78BFA),
        FastingMetabolicPhase(18, 24, "Autofagia activa", "AUTOFAGIA", "Reparación celular profunda y reciclaje de proteínas dañadas.", 0xFFC084FC),
        FastingMetabolicPhase(24, 72, "Cetosis profunda", "CETOSIS PROFUNDA", "Máxima oxidación lipídica, claridad mental y regeneración.", 0xFFF59E0B)
    )

    fun phaseAtHours(hoursElapsed: Double): FastingMetabolicPhase {
        val h = hoursElapsed.coerceAtLeast(0.0)
        return phases.firstOrNull { h >= it.startHour && h < it.endHour } ?: phases.last()
    }
}
