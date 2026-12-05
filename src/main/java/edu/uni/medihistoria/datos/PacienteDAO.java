package edu.uni.medihistoria.datos;

import edu.uni.medihistoria.modelo.Paciente;
import edu.uni.medihistoria.seguridad.CifradoUtil;
import edu.uni.medihistoria.util.Validador;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla Paciente. Todas las sentencias usan PreparedStatement.
 * El DNI, el teléfono, la dirección y las alergias se guardan cifrados; el DNI además tiene una huella
 * (HMAC) para poder buscarlo y evitar duplicados. Nombres y apellidos quedan en claro para poder buscar por apellido.
 */
public class PacienteDAO {

    private static final String COLUMNAS = "idPaciente, dniCifrado, nombres, apellidos, fechaNacimiento, sexo, "
            + "telefonoCifrado, direccionCifrada, alergiasCifradas, fechaRegistro";
    private static final int LIMITE = 200;

    private Paciente mapear(ResultSet rs) throws SQLException {
        Timestamp registro = rs.getTimestamp("fechaRegistro");
        return new Paciente(
                rs.getInt("idPaciente"),
                CifradoUtil.descifrar(rs.getString("dniCifrado")),
                rs.getString("nombres"),
                rs.getString("apellidos"),
                rs.getDate("fechaNacimiento").toLocalDate(),
                rs.getString("sexo"),
                CifradoUtil.descifrar(rs.getString("telefonoCifrado")),
                CifradoUtil.descifrar(rs.getString("direccionCifrada")),
                CifradoUtil.descifrar(rs.getString("alergiasCifradas")),
                registro == null ? null : registro.toLocalDateTime());
    }

    private static void ponerCifrado(PreparedStatement ps, int indice, String valor) throws SQLException {
        if (valor == null || valor.isBlank()) {
            ps.setNull(indice, Types.VARCHAR);
        } else {
            ps.setString(indice, CifradoUtil.cifrar(valor.trim()));
        }
    }

    /** Busca un paciente por su id; null si no existe. */
    public Paciente obtener(int idPaciente) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM Paciente WHERE idPaciente = ?";
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPaciente);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    public boolean existeDni(String dni) throws SQLException {
        String sql = "SELECT 1 FROM Paciente WHERE dniHash = ?";
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, CifradoUtil.huellaBusqueda(dni));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Inserta el paciente y devuelve su id. */
    public int insertar(Paciente p) throws SQLException {
        String sql = "INSERT INTO Paciente (dniHash, dniCifrado, nombres, apellidos, fechaNacimiento, sexo, "
                + "telefonoCifrado, direccionCifrada, alergiasCifradas) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, CifradoUtil.huellaBusqueda(p.getDni()));
            ps.setString(2, CifradoUtil.cifrar(p.getDni()));
            ps.setString(3, p.getNombres());
            ps.setString(4, p.getApellidos());
            ps.setDate(5, Date.valueOf(p.getFechaNacimiento()));
            ps.setString(6, p.getSexo());
            ponerCifrado(ps, 7, p.getTelefono());
            ponerCifrado(ps, 8, p.getDireccion());
            ponerCifrado(ps, 9, p.getAlergias());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                return claves.next() ? claves.getInt(1) : 0;
            }
        }
    }

    /** Actualiza todos los datos menos el DNI, que no se modifica. */
    public void actualizar(Paciente p) throws SQLException {
        String sql = "UPDATE Paciente SET nombres = ?, apellidos = ?, fechaNacimiento = ?, sexo = ?, "
                + "telefonoCifrado = ?, direccionCifrada = ?, alergiasCifradas = ?, fechaActualizacion = GETDATE() "
                + "WHERE idPaciente = ?";
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.getNombres());
            ps.setString(2, p.getApellidos());
            ps.setDate(3, Date.valueOf(p.getFechaNacimiento()));
            ps.setString(4, p.getSexo());
            ponerCifrado(ps, 5, p.getTelefono());
            ponerCifrado(ps, 6, p.getDireccion());
            ponerCifrado(ps, 7, p.getAlergias());
            ps.setInt(8, p.getIdPaciente());
            ps.executeUpdate();
        }
    }

    /**
     * Busca por DNI (8 dígitos: coincidencia exacta), por apellidos o nombres (coincidencia parcial).
     * Con texto vacío devuelve los primeros 200 pacientes ordenados por apellido.
     */
    public List<Paciente> buscar(String texto) throws SQLException {
        String t = texto == null ? "" : texto.trim();
        String sql;
        if (t.isEmpty()) {
            sql = "SELECT TOP " + LIMITE + " " + COLUMNAS + " FROM Paciente ORDER BY apellidos, nombres";
        } else if (Validador.esDni(t)) {
            sql = "SELECT " + COLUMNAS + " FROM Paciente WHERE dniHash = ?";
        } else {
            sql = "SELECT TOP " + LIMITE + " " + COLUMNAS + " FROM Paciente "
                    + "WHERE apellidos LIKE ? OR nombres LIKE ? ORDER BY apellidos, nombres";
        }

        List<Paciente> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (!t.isEmpty() && Validador.esDni(t)) {
                ps.setString(1, CifradoUtil.huellaBusqueda(t));
            } else if (!t.isEmpty()) {
                String patron = "%" + escaparLike(t) + "%";
                ps.setString(1, patron);
                ps.setString(2, patron);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    /** Evita que %, _ o [ escritos por el usuario actúen como comodines de LIKE en SQL Server. */
    static String escaparLike(String texto) {
        return texto.replace("[", "[[]").replace("%", "[%]").replace("_", "[_]");
    }
}
