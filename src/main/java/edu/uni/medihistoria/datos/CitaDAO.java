package edu.uni.medihistoria.datos;

import edu.uni.medihistoria.modelo.Cita;
import edu.uni.medihistoria.modelo.ReglaNegocioException;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Acceso a la tabla Cita. Todas las sentencias usan PreparedStatement con parámetros. */
public class CitaDAO {

    static final String SELECT_CITA =
            "SELECT c.idCita, c.idPaciente, p.apellidos + N', ' + p.nombres AS paciente, c.idMedico, "
                    + "m.apellidos + N', ' + m.nombres AS medico, c.fechaHora, c.motivo, c.estado, c.idCitaOrigen, "
                    + "CASE WHEN t.idTriaje IS NULL THEN 0 ELSE 1 END AS tieneTriaje "
                    + "FROM Cita c "
                    + "JOIN Paciente p ON p.idPaciente = c.idPaciente "
                    + "JOIN Usuario m ON m.idUsuario = c.idMedico "
                    + "LEFT JOIN Triaje t ON t.idCita = c.idCita ";

    static final String SQL_OBTENER = SELECT_CITA + "WHERE c.idCita = ?";

    static final String SQL_MEDICO_OCUPADO =
            "SELECT 1 FROM Cita WHERE idMedico = ? AND fechaHora = ? AND estado <> 'Cancelada'";

    static final String SQL_PACIENTE_OCUPADO =
            "SELECT 1 FROM Cita WHERE idPaciente = ? AND fechaHora = ? AND estado <> 'Cancelada'";

    static final String SQL_INSERTAR =
            "INSERT INTO Cita (idPaciente, idMedico, fechaHora, motivo, idCitaOrigen, idRegistradoPor) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";

    static final String SQL_BLOQUEAR_ORIGINAL =
            "SELECT c.idPaciente, c.motivo, c.estado, "
                    + "CASE WHEN EXISTS (SELECT 1 FROM Triaje t WHERE t.idCita = c.idCita) THEN 1 ELSE 0 END AS tieneTriaje, "
                    + "CASE WHEN EXISTS (SELECT 1 FROM Consulta k WHERE k.idCita = c.idCita) THEN 1 ELSE 0 END AS tieneConsulta "
                    + "FROM Cita c WITH (UPDLOCK, ROWLOCK) WHERE c.idCita = ?";

    static final String SQL_CANCELAR =
            "UPDATE Cita SET estado = 'Cancelada', motivoCancelacion = ? WHERE idCita = ? AND estado = 'Programada' "
                    + "AND NOT EXISTS (SELECT 1 FROM Consulta k WHERE k.idCita = Cita.idCita)";

    /** Arma la consulta de la agenda de un día, con filtros opcionales. */
    static String sqlListar(boolean filtrarMedico, boolean incluirCanceladas) {
        return SELECT_CITA + "WHERE c.fechaHora >= ? AND c.fechaHora < ?"
                + (filtrarMedico ? " AND c.idMedico = ?" : "")
                + (incluirCanceladas ? "" : " AND c.estado <> 'Cancelada'")
                + " ORDER BY c.fechaHora, paciente";
    }

    private Cita mapear(ResultSet rs) throws SQLException {
        int origen = rs.getInt("idCitaOrigen");
        Integer idOrigen = rs.wasNull() ? null : origen;
        return new Cita(
                rs.getInt("idCita"),
                rs.getInt("idPaciente"),
                rs.getString("paciente"),
                rs.getInt("idMedico"),
                rs.getString("medico"),
                rs.getTimestamp("fechaHora").toLocalDateTime(),
                rs.getString("motivo"),
                rs.getString("estado"),
                rs.getInt("tieneTriaje") == 1,
                idOrigen);
    }

    /** Citas de un día; si idMedico no es null, solo las de ese médico. */
    public List<Cita> listarPorFecha(LocalDate fecha, Integer idMedico, boolean incluirCanceladas) throws SQLException {
        List<Cita> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(sqlListar(idMedico != null, incluirCanceladas))) {
            ps.setTimestamp(1, Timestamp.valueOf(fecha.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(fecha.plusDays(1).atStartOfDay()));
            if (idMedico != null) {
                ps.setInt(3, idMedico);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public Cita obtener(int idCita) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_OBTENER)) {
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    public boolean medicoOcupado(int idMedico, LocalDateTime fechaHora) throws SQLException {
        try (Connection con = ConexionBD.obtener()) {
            return ocupado(con, SQL_MEDICO_OCUPADO, idMedico, fechaHora);
        }
    }

    public boolean pacienteOcupado(int idPaciente, LocalDateTime fechaHora) throws SQLException {
        try (Connection con = ConexionBD.obtener()) {
            return ocupado(con, SQL_PACIENTE_OCUPADO, idPaciente, fechaHora);
        }
    }

    private static boolean ocupado(Connection con, String sql, int id, LocalDateTime fechaHora) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setTimestamp(2, Timestamp.valueOf(fechaHora));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Programa una cita nueva y devuelve su id. */
    public int programar(int idPaciente, int idMedico, LocalDateTime fechaHora, String motivo, int idRegistrador)
            throws SQLException {
        try (Connection con = ConexionBD.obtener()) {
            return insertar(con, idPaciente, idMedico, fechaHora, motivo, null, idRegistrador);
        }
    }

    private static int insertar(Connection con, int idPaciente, int idMedico, LocalDateTime fechaHora, String motivo,
                                Integer idCitaOrigen, int idRegistrador) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idPaciente);
            ps.setInt(2, idMedico);
            ps.setTimestamp(3, Timestamp.valueOf(fechaHora));
            if (motivo == null || motivo.isBlank()) {
                ps.setNull(4, Types.NVARCHAR);
            } else {
                ps.setString(4, motivo.trim());
            }
            if (idCitaOrigen == null) {
                ps.setNull(5, Types.INTEGER);
            } else {
                ps.setInt(5, idCitaOrigen);
            }
            ps.setInt(6, idRegistrador);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                return claves.next() ? claves.getInt(1) : 0;
            }
        }
    }

    /**
     * Reprograma una cita: la original queda cancelada (con motivo "Reprogramada") y se crea una nueva
     * apuntando a ella. Todo ocurre en UNA transacción: si falla un paso, no queda nada a medias.
     *
     * @return el id de la cita nueva
     */
    public int reprogramar(int idCitaOriginal, int idMedicoNuevo, LocalDateTime nuevaFechaHora, String motivo,
                           int idRegistrador) throws SQLException, ReglaNegocioException {
        try (Connection con = ConexionBD.obtener()) {
            con.setAutoCommit(false);
            try {
                int idPaciente;
                try (PreparedStatement ps = con.prepareStatement(SQL_BLOQUEAR_ORIGINAL)) {
                    ps.setInt(1, idCitaOriginal);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || !Cita.PROGRAMADA.equals(rs.getString("estado"))) {
                            throw new ReglaNegocioException("Solo se puede reprogramar una cita en estado Programada.");
                        }
                        if (rs.getInt("tieneTriaje") == 1) {
                            throw new ReglaNegocioException("La cita ya tiene triaje registrado. "
                                    + "Cancélela y programe una cita nueva.");
                        }
                        if (rs.getInt("tieneConsulta") == 1) {
                            throw new ReglaNegocioException("La cita ya tiene una consulta iniciada y no se puede reprogramar.");
                        }
                        idPaciente = rs.getInt("idPaciente");
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(SQL_CANCELAR)) {
                    ps.setString(1, "Reprogramada");
                    ps.setInt(2, idCitaOriginal);
                    ps.executeUpdate();
                }

                if (ocupado(con, SQL_MEDICO_OCUPADO, idMedicoNuevo, nuevaFechaHora)) {
                    throw new ReglaNegocioException("El médico ya tiene una cita activa en ese horario.");
                }
                if (ocupado(con, SQL_PACIENTE_OCUPADO, idPaciente, nuevaFechaHora)) {
                    throw new ReglaNegocioException("El paciente ya tiene una cita activa en ese horario.");
                }

                int nuevoId = insertar(con, idPaciente, idMedicoNuevo, nuevaFechaHora, motivo, idCitaOriginal,
                        idRegistrador);
                con.commit();
                return nuevoId;
            } catch (SQLException | ReglaNegocioException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Cancela una cita programada, registrando el motivo (opcional). */
    public void cancelar(int idCita, String motivo) throws SQLException, ReglaNegocioException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_CANCELAR)) {
            if (motivo == null || motivo.isBlank()) {
                ps.setNull(1, Types.NVARCHAR);
            } else {
                ps.setString(1, motivo.trim().length() > 100 ? motivo.trim().substring(0, 100) : motivo.trim());
            }
            ps.setInt(2, idCita);
            if (ps.executeUpdate() == 0) {
                throw new ReglaNegocioException("La cita ya no está programada o ya tiene una consulta iniciada.");
            }
        }
    }
}
