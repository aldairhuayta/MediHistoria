package edu.uni.medihistoria.datos;

import edu.uni.medihistoria.modelo.Cita;
import edu.uni.medihistoria.modelo.ReglaNegocioException;
import edu.uni.medihistoria.modelo.Triaje;

import java.math.BigDecimal;
import java.sql.*;

/** Acceso a la tabla Triaje (signos vitales). Un triaje por cita. */
public class TriajeDAO {

    static final String SQL_POR_CITA =
            "SELECT idTriaje, idCita, idEnfermero, pesoKg, tallaCm, presionArterial, frecuenciaCardiaca, "
                    + "temperaturaC, fechaRegistro FROM Triaje WHERE idCita = ?";

    static final String SQL_ESTADO_CITA = "SELECT estado FROM Cita WHERE idCita = ?";

    static final String SQL_INSERTAR =
            "INSERT INTO Triaje (idCita, idEnfermero, pesoKg, tallaCm, presionArterial, frecuenciaCardiaca, temperaturaC) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    static final String SQL_ACTUALIZAR =
            "UPDATE Triaje SET pesoKg = ?, tallaCm = ?, presionArterial = ?, frecuenciaCardiaca = ?, temperaturaC = ? "
                    + "WHERE idTriaje = ?";

    private Triaje mapear(ResultSet rs) throws SQLException {
        Timestamp registro = rs.getTimestamp("fechaRegistro");
        return new Triaje(
                rs.getInt("idTriaje"),
                rs.getInt("idCita"),
                rs.getInt("idEnfermero"),
                rs.getBigDecimal("pesoKg").doubleValue(),
                rs.getInt("tallaCm"),
                rs.getString("presionArterial"),
                rs.getInt("frecuenciaCardiaca"),
                rs.getBigDecimal("temperaturaC").doubleValue(),
                registro == null ? null : registro.toLocalDateTime());
    }

    /** Triaje de una cita; null si todavía no se registró. */
    public Triaje obtenerPorCita(int idCita) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_POR_CITA)) {
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    /** Registra el triaje. Solo es posible sobre una cita que sigue Programada y que aún no tiene triaje. */
    public int insertar(Triaje t) throws SQLException, ReglaNegocioException {
        try (Connection con = ConexionBD.obtener()) {
            try (PreparedStatement ps = con.prepareStatement(SQL_ESTADO_CITA)) {
                ps.setInt(1, t.getIdCita());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !Cita.PROGRAMADA.equals(rs.getString("estado"))) {
                        throw new ReglaNegocioException("El triaje solo se puede registrar en una cita Programada.");
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, t.getIdCita());
                ps.setInt(2, t.getIdEnfermero());
                ps.setBigDecimal(3, BigDecimal.valueOf(t.getPesoKg()));
                ps.setInt(4, t.getTallaCm());
                ps.setString(5, t.getPresionArterial());
                ps.setInt(6, t.getFrecuenciaCardiaca());
                ps.setBigDecimal(7, BigDecimal.valueOf(t.getTemperaturaC()));
                ps.executeUpdate();
                try (ResultSet claves = ps.getGeneratedKeys()) {
                    return claves.next() ? claves.getInt(1) : 0;
                }
            } catch (SQLException e) {
                if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {   // clave única duplicada
                    throw new ReglaNegocioException("Esta cita ya tiene un triaje registrado.");
                }
                throw e;
            }
        }
    }

    /** Corrige los signos vitales de un triaje existente (el enfermero que lo registró se conserva). */
    public void actualizar(Triaje t) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            ps.setBigDecimal(1, BigDecimal.valueOf(t.getPesoKg()));
            ps.setInt(2, t.getTallaCm());
            ps.setString(3, t.getPresionArterial());
            ps.setInt(4, t.getFrecuenciaCardiaca());
            ps.setBigDecimal(5, BigDecimal.valueOf(t.getTemperaturaC()));
            ps.setInt(6, t.getIdTriaje());
            ps.executeUpdate();
        }
    }
}
