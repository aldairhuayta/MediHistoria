package edu.uni.medihistoria.datos;

import edu.uni.medihistoria.modelo.Cita;
import edu.uni.medihistoria.modelo.Consulta;
import edu.uni.medihistoria.modelo.ReglaNegocioException;
import edu.uni.medihistoria.seguridad.CifradoUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla Consulta (nota SOAP). Los cuatro campos clínicos se guardan cifrados (AES-256-GCM).
 * Guardar y cerrar son transacciones: o se hace todo o no se hace nada.
 */
public class ConsultaDAO {

    static final String SELECT_CONSULTA =
            "SELECT k.idConsulta, k.idCita, c.fechaHora, m.apellidos + N', ' + m.nombres AS medico, c.motivo, "
                    + "k.subjetivo, k.objetivo, k.analisis, k.[plan], k.estado, k.fechaCierre "
                    + "FROM Consulta k "
                    + "JOIN Cita c ON c.idCita = k.idCita "
                    + "JOIN Usuario m ON m.idUsuario = c.idMedico ";

    static final String SQL_POR_CITA = SELECT_CONSULTA + "WHERE k.idCita = ?";

    static final String SQL_CERRADAS_PACIENTE =
            SELECT_CONSULTA + "WHERE c.idPaciente = ? AND k.estado = 'Cerrada' ORDER BY c.fechaHora DESC";

    static final String SQL_BLOQUEAR_CITA =
            "SELECT idMedico, estado FROM Cita WITH (UPDLOCK, ROWLOCK) WHERE idCita = ?";

    static final String SQL_EXISTE =
            "SELECT idConsulta, estado FROM Consulta WITH (UPDLOCK, ROWLOCK) WHERE idCita = ?";

    static final String SQL_INSERTAR =
            "INSERT INTO Consulta (idCita, subjetivo, objetivo, analisis, [plan], estado) "
                    + "OUTPUT INSERTED.idConsulta VALUES (?, ?, ?, ?, ?, 'Borrador')";

    static final String SQL_ACTUALIZAR_BORRADOR =
            "UPDATE Consulta SET subjetivo = ?, objetivo = ?, analisis = ?, [plan] = ? "
                    + "WHERE idConsulta = ? AND estado = 'Borrador'";

    static final String SQL_CERRAR =
            "UPDATE Consulta SET estado = 'Cerrada', fechaCierre = GETDATE() "
                    + "WHERE idConsulta = ? AND estado = 'Borrador'";

    static final String SQL_MARCAR_ATENDIDA =
            "UPDATE Cita SET estado = 'Atendida' WHERE idCita = ? AND estado = 'Programada'";

    private static String cifrar(String texto) {
        return texto == null || texto.isBlank() ? null : CifradoUtil.cifrar(texto.trim());
    }

    private static String descifrar(String texto) {
        return texto == null ? "" : CifradoUtil.descifrar(texto);
    }

    private Consulta mapear(ResultSet rs) throws SQLException {
        Timestamp cierre = rs.getTimestamp("fechaCierre");
        return new Consulta(
                rs.getInt("idConsulta"),
                rs.getInt("idCita"),
                rs.getTimestamp("fechaHora").toLocalDateTime(),
                rs.getString("medico"),
                rs.getString("motivo"),
                descifrar(rs.getString("subjetivo")),
                descifrar(rs.getString("objetivo")),
                descifrar(rs.getString("analisis")),
                descifrar(rs.getString("plan")),
                rs.getString("estado"),
                cierre == null ? null : cierre.toLocalDateTime());
    }

    /** Devuelve la consulta de una cita, o null si todavía no se inició. */
    public Consulta obtenerPorCita(int idCita) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_POR_CITA)) {
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    /** Historial: consultas cerradas del paciente, de la más reciente a la más antigua. */
    public List<Consulta> listarCerradasPorPaciente(int idPaciente) throws SQLException {
        List<Consulta> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_CERRADAS_PACIENTE)) {
            ps.setInt(1, idPaciente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    /** Guarda (o crea) el borrador de la nota. Devuelve el id de la consulta. */
    public int guardarBorrador(int idCita, int idMedico, String s, String o, String a, String p)
            throws SQLException, ReglaNegocioException {
        try (Connection con = ConexionBD.obtener()) {
            con.setAutoCommit(false);
            try {
                int id = guardar(con, idCita, idMedico, s, o, a, p);
                con.commit();
                return id;
            } catch (SQLException | ReglaNegocioException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Cierra la consulta: guarda el contenido final, pasa la nota a Cerrada (ya no se puede modificar)
     * y marca la cita como Atendida, todo en una sola transacción.
     */
    public int cerrar(int idCita, int idMedico, String s, String o, String a, String p)
            throws SQLException, ReglaNegocioException {
        try (Connection con = ConexionBD.obtener()) {
            con.setAutoCommit(false);
            try {
                int id = guardar(con, idCita, idMedico, s, o, a, p);
                try (PreparedStatement ps = con.prepareStatement(SQL_CERRAR)) {
                    ps.setInt(1, id);
                    if (ps.executeUpdate() == 0) {
                        throw new ReglaNegocioException("La consulta ya está cerrada.");
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(SQL_MARCAR_ATENDIDA)) {
                    ps.setInt(1, idCita);
                    if (ps.executeUpdate() == 0) {
                        throw new ReglaNegocioException("La cita ya no está en estado Programada.");
                    }
                }
                con.commit();
                return id;
            } catch (SQLException | ReglaNegocioException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Verifica que la cita sea del médico y esté programada, y inserta o actualiza el borrador. */
    private int guardar(Connection con, int idCita, int idMedico, String s, String o, String a, String p)
            throws SQLException, ReglaNegocioException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BLOQUEAR_CITA)) {
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ReglaNegocioException("La cita no existe.");
                }
                if (rs.getInt("idMedico") != idMedico) {
                    throw new ReglaNegocioException("Solo el médico de la cita puede registrar su consulta.");
                }
                if (!Cita.PROGRAMADA.equals(rs.getString("estado"))) {
                    throw new ReglaNegocioException("Solo se puede registrar la consulta de una cita programada.");
                }
            }
        }
        Integer idConsulta = null;
        String estado = null;
        try (PreparedStatement ps = con.prepareStatement(SQL_EXISTE)) {
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    idConsulta = rs.getInt("idConsulta");
                    estado = rs.getString("estado");
                }
            }
        }
        if (idConsulta == null) {
            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
                ps.setInt(1, idCita);
                poner(ps, 2, s);
                poner(ps, 3, o);
                poner(ps, 4, a);
                poner(ps, 5, p);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
                }
            }
        }
        if (!Consulta.BORRADOR.equals(estado)) {
            throw new ReglaNegocioException("La consulta ya está cerrada y no se puede modificar.");
        }
        try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_BORRADOR)) {
            poner(ps, 1, s);
            poner(ps, 2, o);
            poner(ps, 3, a);
            poner(ps, 4, p);
            ps.setInt(5, idConsulta);
            ps.executeUpdate();
        }
        return idConsulta;
    }

    private static void poner(PreparedStatement ps, int indice, String texto) throws SQLException {
        String cifrado = cifrar(texto);
        if (cifrado == null) {
            ps.setNull(indice, Types.VARCHAR);
        } else {
            ps.setString(indice, cifrado);
        }
    }
}
