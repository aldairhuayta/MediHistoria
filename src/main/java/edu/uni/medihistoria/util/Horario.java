package edu.uni.medihistoria.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Reglas de horario de las citas: franjas de 30 minutos entre las 08:00 y las 17:30. */
public final class Horario {
    public static final LocalTime PRIMERA_FRANJA = LocalTime.of(8, 0);
    public static final LocalTime ULTIMA_FRANJA = LocalTime.of(17, 30);
    public static final int PASO_MINUTOS = 30;

    private Horario() { }

    public static List<LocalTime> franjas() {
        List<LocalTime> lista = new ArrayList<>();
        for (LocalTime h = PRIMERA_FRANJA; !h.isAfter(ULTIMA_FRANJA); h = h.plusMinutes(PASO_MINUTOS)) {
            lista.add(h);
        }
        return lista;
    }

    public static boolean esFranjaValida(LocalTime hora) {
        return hora != null && franjas().contains(hora);
    }

    /**
     * Valida la fecha y hora elegidas para una cita.
     * @return null si es válida; si no, el motivo para mostrar al usuario.
     */
    public static String validarProgramacion(LocalDate fecha, LocalTime hora, LocalDateTime ahora) {
        if (fecha == null) {
            return "Seleccione la fecha de la cita.";
        }
        if (hora == null) {
            return "Seleccione la hora de la cita.";
        }
        if (!esFranjaValida(hora)) {
            return "La hora debe ser una franja de 30 minutos entre las 08:00 y las 17:30.";
        }
        if (!LocalDateTime.of(fecha, hora).isAfter(ahora)) {
            return "La fecha y la hora de la cita deben ser posteriores al momento actual.";
        }
        return null;
    }
}
