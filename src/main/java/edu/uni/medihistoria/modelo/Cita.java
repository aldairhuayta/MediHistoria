package edu.uni.medihistoria.modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Cita médica. Incluye los nombres del paciente y del médico para mostrarlos en las listas. */
public class Cita {
    public static final String PROGRAMADA = "Programada";
    public static final String ATENDIDA = "Atendida";
    public static final String CANCELADA = "Cancelada";
    public static final String NO_ASISTIO = "No asistio";

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final int idCita;
    private final int idPaciente;
    private final String nombrePaciente;
    private final int idMedico;
    private final String nombreMedico;
    private final LocalDateTime fechaHora;
    private final String motivo;
    private final String estado;
    private final boolean tieneTriaje;
    private final Integer idCitaOrigen;

    public Cita(int idCita, int idPaciente, String nombrePaciente, int idMedico, String nombreMedico,
                LocalDateTime fechaHora, String motivo, String estado, boolean tieneTriaje, Integer idCitaOrigen) {
        this.idCita = idCita;
        this.idPaciente = idPaciente;
        this.nombrePaciente = nombrePaciente;
        this.idMedico = idMedico;
        this.nombreMedico = nombreMedico;
        this.fechaHora = fechaHora;
        this.motivo = motivo;
        this.estado = estado;
        this.tieneTriaje = tieneTriaje;
        this.idCitaOrigen = idCitaOrigen;
    }

    public int getIdCita() { return idCita; }
    public int getIdPaciente() { return idPaciente; }
    public String getNombrePaciente() { return nombrePaciente; }
    public int getIdMedico() { return idMedico; }
    public String getNombreMedico() { return nombreMedico; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getMotivo() { return motivo; }
    public String getEstado() { return estado; }
    public boolean isTieneTriaje() { return tieneTriaje; }
    public Integer getIdCitaOrigen() { return idCitaOrigen; }

    public boolean isProgramada() {
        return PROGRAMADA.equals(estado);
    }

    public String getHoraTexto() {
        return fechaHora.format(HORA);
    }

    public String getFechaTexto() {
        return fechaHora.format(FECHA);
    }

    public String getEstadoTexto() {
        return NO_ASISTIO.equals(estado) ? "No asistió" : estado;
    }

    public String getTriajeTexto() {
        return tieneTriaje ? "Sí" : "No";
    }
}
