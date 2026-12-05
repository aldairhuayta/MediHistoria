package edu.uni.medihistoria.modelo;

/**
 * Roles del sistema (control de acceso por roles, RBAC).
 * Cada rol solo puede abrir los módulos que necesita (principio de mínimo privilegio).
 */
public enum Rol {
    ADMINISTRADOR("Administrador", "Administrador"),
    MEDICO("Medico", "Médico"),
    ENFERMERO("Enfermero", "Enfermero"),
    RECEPCIONISTA("Recepcionista", "Recepcionista");

    private final String codigoBd;   // valor guardado en la tabla Rol
    private final String etiqueta;   // texto que ve el usuario

    Rol(String codigoBd, String etiqueta) {
        this.codigoBd = codigoBd;
        this.etiqueta = etiqueta;
    }

    public String getCodigoBd() {
        return codigoBd;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static Rol desdeBd(String codigo) {
        for (Rol r : values()) {
            if (r.codigoBd.equalsIgnoreCase(codigo)) {
                return r;
            }
        }
        throw new IllegalArgumentException("Rol desconocido en la base de datos: " + codigo);
    }

    /** Matriz de permisos del documento de sustentación (sección 5.2). */
    public boolean puedeAcceder(Modulo m) {
        return switch (this) {
            case ADMINISTRADOR -> m == Modulo.USUARIOS || m == Modulo.AUDITORIA || m == Modulo.REPORTES;
            case MEDICO -> m == Modulo.PACIENTES || m == Modulo.CITAS || m == Modulo.TRIAJE
                    || m == Modulo.CONSULTA || m == Modulo.REPORTES;
            case ENFERMERO -> m == Modulo.PACIENTES || m == Modulo.CITAS || m == Modulo.TRIAJE
                    || m == Modulo.CONSULTA;
            case RECEPCIONISTA -> m == Modulo.PACIENTES || m == Modulo.CITAS;
        };
    }

    /**
     * Permiso por acción dentro de un módulo. En Pacientes (matriz del documento, sección 5.2):
     * Recepcionista crea, lee y actualiza; Médico lee y actualiza; Enfermero solo lee.
     * Citas: Recepcionista crea, lee y actualiza; Médico y Enfermero solo leen. Triaje: Enfermero crea, lee y
     * actualiza; Médico solo lee. Consulta: Médico todo; Enfermero solo lee. En los demás módulos, quien puede abrirlos puede usarlos (se afina después).
     */
    public boolean puede(Modulo m, Accion a) {
        if (!puedeAcceder(m)) {
            return false;
        }
        if (m == Modulo.PACIENTES) {
            return switch (this) {
                case RECEPCIONISTA -> true;
                case MEDICO -> a == Accion.LEER || a == Accion.ACTUALIZAR;
                case ENFERMERO -> a == Accion.LEER;
                case ADMINISTRADOR -> false;
            };
        }
        if (m == Modulo.CITAS) {
            // Recepcionista gestiona las citas; Médico (su agenda) y Enfermero solo las consultan
            return switch (this) {
                case RECEPCIONISTA -> true;
                case MEDICO, ENFERMERO -> a == Accion.LEER;
                default -> false;
            };
        }
        if (m == Modulo.TRIAJE) {
            // Enfermero registra y corrige el triaje; Médico solo lo consulta
            return switch (this) {
                case ENFERMERO -> true;
                case MEDICO -> a == Accion.LEER;
                default -> false;
            };
        }
        if (m == Modulo.CONSULTA) {
            // Médico redacta y cierra la nota SOAP; Enfermero solo la consulta
            return switch (this) {
                case MEDICO -> true;
                case ENFERMERO -> a == Accion.LEER;
                default -> false;
            };
        }
        return true;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
