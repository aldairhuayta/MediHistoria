package edu.uni.medihistoria.modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Nota de consulta en formato SOAP (Subjetivo, Objetivo, Análisis, Plan). */
public class Consulta {
    public static final String BORRADOR = "Borrador";
    public static final String CERRADA = "Cerrada";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final int idConsulta;
    private final int idCita;
    private final LocalDateTime fechaHoraCita;
    private final String nombreMedico;
    private final String motivoCita;
    private final String subjetivo;
    private final String objetivo;
    private final String analisis;
    private final String plan;
    private final String estado;
    private final LocalDateTime fechaCierre;

    public Consulta(int idConsulta, int idCita, LocalDateTime fechaHoraCita, String nombreMedico, String motivoCita,
                    String subjetivo, String objetivo, String analisis, String plan, String estado,
                    LocalDateTime fechaCierre) {
        this.idConsulta = idConsulta;
        this.idCita = idCita;
        this.fechaHoraCita = fechaHoraCita;
        this.nombreMedico = nombreMedico;
        this.motivoCita = motivoCita;
        this.subjetivo = subjetivo;
        this.objetivo = objetivo;
        this.analisis = analisis;
        this.plan = plan;
        this.estado = estado;
        this.fechaCierre = fechaCierre;
    }

    public int getIdConsulta() { return idConsulta; }
    public int getIdCita() { return idCita; }
    public LocalDateTime getFechaHoraCita() { return fechaHoraCita; }
    public String getNombreMedico() { return nombreMedico; }
    public String getMotivoCita() { return motivoCita; }
    public String getSubjetivo() { return subjetivo; }
    public String getObjetivo() { return objetivo; }
    public String getAnalisis() { return analisis; }
    public String getPlan() { return plan; }
    public String getEstado() { return estado; }
    public LocalDateTime getFechaCierre() { return fechaCierre; }

    public boolean isCerrada() {
        return CERRADA.equals(estado);
    }

    public String getFechaTexto() {
        return fechaHoraCita == null ? "" : FECHA_HORA.format(fechaHoraCita);
    }

    public String getCierreTexto() {
        return fechaCierre == null ? "" : FECHA_HORA.format(fechaCierre);
    }
}
