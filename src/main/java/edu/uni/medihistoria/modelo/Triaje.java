package edu.uni.medihistoria.modelo;

import java.time.LocalDateTime;

/** Signos vitales tomados por enfermería antes de la consulta (uno por cita). */
public class Triaje {
    private final int idTriaje;
    private final int idCita;
    private final int idEnfermero;
    private double pesoKg;
    private int tallaCm;
    private String presionArterial;     // formato "120/80"
    private int frecuenciaCardiaca;     // latidos por minuto
    private double temperaturaC;
    private final LocalDateTime fechaRegistro;

    public Triaje(int idTriaje, int idCita, int idEnfermero, double pesoKg, int tallaCm, String presionArterial,
                  int frecuenciaCardiaca, double temperaturaC, LocalDateTime fechaRegistro) {
        this.idTriaje = idTriaje;
        this.idCita = idCita;
        this.idEnfermero = idEnfermero;
        this.pesoKg = pesoKg;
        this.tallaCm = tallaCm;
        this.presionArterial = presionArterial;
        this.frecuenciaCardiaca = frecuenciaCardiaca;
        this.temperaturaC = temperaturaC;
        this.fechaRegistro = fechaRegistro;
    }

    public int getIdTriaje() { return idTriaje; }
    public int getIdCita() { return idCita; }
    public int getIdEnfermero() { return idEnfermero; }
    public double getPesoKg() { return pesoKg; }
    public int getTallaCm() { return tallaCm; }
    public String getPresionArterial() { return presionArterial; }
    public int getFrecuenciaCardiaca() { return frecuenciaCardiaca; }
    public double getTemperaturaC() { return temperaturaC; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }

    public void setPesoKg(double pesoKg) { this.pesoKg = pesoKg; }
    public void setTallaCm(int tallaCm) { this.tallaCm = tallaCm; }
    public void setPresionArterial(String presionArterial) { this.presionArterial = presionArterial; }
    public void setFrecuenciaCardiaca(int frecuenciaCardiaca) { this.frecuenciaCardiaca = frecuenciaCardiaca; }
    public void setTemperaturaC(double temperaturaC) { this.temperaturaC = temperaturaC; }

    /** Resumen en una línea, para mostrarlo en la ficha. */
    public String getResumen() {
        return String.format("Peso %.1f kg | Talla %d cm | PA %s | FC %d lpm | Temp %.1f °C",
                pesoKg, tallaCm, presionArterial, frecuenciaCardiaca, temperaturaC);
    }
}
