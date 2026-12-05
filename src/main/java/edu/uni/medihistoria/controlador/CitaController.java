package edu.uni.medihistoria.controlador;

import edu.uni.medihistoria.datos.CitaDAO;
import edu.uni.medihistoria.datos.PacienteDAO;
import edu.uni.medihistoria.datos.TriajeDAO;
import edu.uni.medihistoria.datos.UsuarioDAO;
import edu.uni.medihistoria.modelo.Accion;
import edu.uni.medihistoria.modelo.Cita;
import edu.uni.medihistoria.modelo.Modulo;
import edu.uni.medihistoria.modelo.Paciente;
import edu.uni.medihistoria.modelo.ReglaNegocioException;
import edu.uni.medihistoria.modelo.Rol;
import edu.uni.medihistoria.modelo.Triaje;
import edu.uni.medihistoria.modelo.Usuario;
import edu.uni.medihistoria.seguridad.Auditor;
import edu.uni.medihistoria.seguridad.Sesion;
import edu.uni.medihistoria.util.Alertas;
import edu.uni.medihistoria.util.Formatos;
import edu.uni.medihistoria.util.Horario;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Citas y agenda.
 * Recepcionista: programa, reprograma y cancela. Médico: ve solo SU agenda. Enfermero: ve la agenda del día.
 * Médico, enfermero y recepcionista pueden abrir la ficha del paciente desde la cita (queda auditado).
 */
public class CitaController {
    @FXML private DatePicker dpFecha;
    @FXML private ComboBox<Usuario> cmbMedicoFiltro;
    @FXML private Label lblResumen;
    @FXML private TableView<Cita> tabla;
    @FXML private TableColumn<Cita, String> colHora;
    @FXML private TableColumn<Cita, String> colPaciente;
    @FXML private TableColumn<Cita, String> colMedico;
    @FXML private TableColumn<Cita, String> colMotivo;
    @FXML private TableColumn<Cita, String> colEstado;
    @FXML private TableColumn<Cita, String> colTriaje;

    @FXML private VBox panelGestion;
    @FXML private Label lblPacienteCita;
    @FXML private TextField txtBuscarPaciente;
    @FXML private ComboBox<Paciente> cmbPaciente;
    @FXML private ComboBox<Usuario> cmbMedico;
    @FXML private DatePicker dpFechaCita;
    @FXML private ComboBox<LocalTime> cmbHora;
    @FXML private TextField txtMotivo;
    @FXML private Button btnProgramar;
    @FXML private Button btnReprogramar;
    @FXML private Button btnCancelar;
    @FXML private Button btnFicha;
    @FXML private Label lblMensaje;

    private final CitaDAO citaDAO = new CitaDAO();
    private final PacienteDAO pacienteDAO = new PacienteDAO();
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final TriajeDAO triajeDAO = new TriajeDAO();

    private Cita seleccionada;
    private boolean esMedico;
    private boolean puedeGestionar;

    @FXML
    private void initialize() {
        Sesion.exigirAcceso(Modulo.CITAS);
        Usuario yo = Sesion.getUsuario();
        esMedico = yo.getRol() == Rol.MEDICO;
        puedeGestionar = Sesion.puede(Modulo.CITAS, Accion.CREAR);

        colHora.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getHoraTexto()));
        colPaciente.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombrePaciente()));
        colMedico.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombreMedico()));
        colMotivo.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getMotivo() == null ? "" : c.getValue().getMotivo()));
        colEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEstadoTexto()));
        colTriaje.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getTriajeTexto()));
        tabla.setPlaceholder(new Label("No hay citas para este día."));

        Formatos.configurar(dpFecha);
        Formatos.configurar(dpFechaCita);
        cmbHora.getItems().setAll(Horario.franjas());
        configurarConvertidores();

        // médicos disponibles
        try {
            List<Usuario> medicos = usuarioDAO.listarActivosPorRol(Rol.MEDICO);
            cmbMedico.getItems().setAll(medicos);
            cmbMedicoFiltro.getItems().setAll(medicos);
            if (esMedico) {
                cmbMedicoFiltro.setValue(buscarMedico(medicos, yo.getIdUsuario()));
                cmbMedicoFiltro.setDisable(true);   // el médico solo ve su propia agenda
            }
        } catch (SQLException e) {
            mostrarError(e);
        }

        panelGestion.setVisible(puedeGestionar);
        panelGestion.setManaged(puedeGestionar);

        dpFecha.setValue(LocalDate.now());
        dpFecha.valueProperty().addListener((obs, anterior, nuevo) -> cargar());
        cmbMedicoFiltro.valueProperty().addListener((obs, anterior, nuevo) -> cargar());
        tabla.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, nuevo) -> seleccionar(nuevo));

        prepararNueva();
        cargar();
    }

    private void configurarConvertidores() {
        StringConverter<Usuario> usuarios = new StringConverter<Usuario>() {
            @Override public String toString(Usuario u) { return u == null ? "" : u.getNombreCompleto(); }
            @Override public Usuario fromString(String texto) { return null; }
        };
        cmbMedico.setConverter(usuarios);
        cmbMedicoFiltro.setConverter(usuarios);
        cmbPaciente.setConverter(new StringConverter<Paciente>() {
            @Override
            public String toString(Paciente p) {
                return p == null ? "" : p.getNombreCompleto() + "  (DNI " + p.getDniEnmascarado() + ")";
            }

            @Override public Paciente fromString(String texto) { return null; }
        });
    }

    private static Usuario buscarMedico(List<Usuario> medicos, int idUsuario) {
        for (Usuario m : medicos) {
            if (m.getIdUsuario() == idUsuario) {
                return m;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- agenda
    @FXML
    private void onActualizar() {
        cargar();
    }

    @FXML
    private void onTodos() {
        if (!esMedico) {
            cmbMedicoFiltro.setValue(null);
        }
    }

    private void cargar() {
        LocalDate fecha = Formatos.leerFecha(dpFecha);
        if (fecha == null) {
            lblResumen.setText("Escriba o elija una fecha válida (dd/mm/aaaa).");
            return;
        }
        // un médico NUNCA ve las citas de otro: el filtro por su id se aplica siempre
        Integer idMedico = esMedico
                ? Integer.valueOf(Sesion.getUsuario().getIdUsuario())
                : (cmbMedicoFiltro.getValue() == null ? null : cmbMedicoFiltro.getValue().getIdUsuario());
        try {
            List<Cita> citas = citaDAO.listarPorFecha(fecha, idMedico, true);
            tabla.setItems(FXCollections.observableArrayList(citas));
            long activas = citas.stream().filter(Cita::isProgramada).count();
            lblResumen.setText(citas.size() + " cita(s) el " + Formatos.FECHA.format(fecha)
                    + "  |  " + activas + " programada(s)");
        } catch (SQLException e) {
            mostrarError(e);
        }
    }

    // ---------------------------------------------------------------- selección y formulario
    private void seleccionar(Cita cita) {
        seleccionada = cita;
        btnFicha.setDisable(cita == null);
        if (!puedeGestionar) {
            return;
        }
        if (cita == null) {
            return;
        }
        lblPacienteCita.setText("Cita seleccionada de: " + cita.getNombrePaciente()
                + "  (puede reprogramarla cambiando médico, fecha u hora)");
        cmbPaciente.setValue(null);
        cmbPaciente.setDisable(true);
        txtBuscarPaciente.setDisable(true);
        cmbMedico.setValue(buscarMedico(cmbMedico.getItems(), cita.getIdMedico()));
        dpFechaCita.setValue(cita.getFechaHora().toLocalDate());
        cmbHora.setValue(cita.getFechaHora().toLocalTime());
        txtMotivo.setText(cita.getMotivo());
        btnProgramar.setDisable(true);
        btnReprogramar.setDisable(!cita.isProgramada());
        btnCancelar.setDisable(!cita.isProgramada());
        lblMensaje.setText(cita.isProgramada() ? "" : "Solo las citas programadas se pueden reprogramar o cancelar.");
    }

    private void prepararNueva() {
        seleccionada = null;
        tabla.getSelectionModel().clearSelection();
        btnFicha.setDisable(true);
        if (!puedeGestionar) {
            return;
        }
        lblPacienteCita.setText("Nueva cita: busque al paciente por DNI o apellidos.");
        txtBuscarPaciente.clear();
        txtBuscarPaciente.setDisable(false);
        cmbPaciente.getItems().clear();
        cmbPaciente.setValue(null);
        cmbPaciente.setDisable(false);
        cmbMedico.setValue(null);
        dpFechaCita.setValue(null);
        dpFechaCita.getEditor().clear();
        cmbHora.setValue(null);
        txtMotivo.clear();
        btnProgramar.setDisable(false);
        btnReprogramar.setDisable(true);
        btnCancelar.setDisable(true);
    }

    @FXML
    private void onNueva() {
        prepararNueva();
        lblMensaje.setText("");
    }

    @FXML
    private void onBuscarPaciente() {
        try {
            Sesion.exigirAccion(Modulo.PACIENTES, Accion.LEER);
            List<Paciente> encontrados = pacienteDAO.buscar(txtBuscarPaciente.getText());
            cmbPaciente.getItems().setAll(encontrados);
            if (encontrados.isEmpty()) {
                lblMensaje.setText("No se encontraron pacientes. Regístrelo primero en el módulo Pacientes.");
            } else {
                lblMensaje.setText(encontrados.size() + " paciente(s) encontrado(s): elija uno de la lista.");
                cmbPaciente.setValue(encontrados.get(0));
            }
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (SQLException | IllegalStateException e) {
            mostrarError(e);
        }
    }

    /** Lee y valida fecha y hora del formulario; devuelve null si hay un error (ya mostrado). */
    private LocalDateTime leerFechaHoraFormulario() {
        LocalDate fecha = Formatos.leerFecha(dpFechaCita);
        LocalTime hora = cmbHora.getValue();
        String error = Horario.validarProgramacion(fecha, hora, LocalDateTime.now());
        if (error != null) {
            lblMensaje.setText(error);
            return null;
        }
        return LocalDateTime.of(fecha, hora);
    }

    private String leerMotivo() {
        String motivo = txtMotivo.getText() == null ? "" : txtMotivo.getText().trim();
        return motivo.isEmpty() ? null : motivo;
    }

    // ---------------------------------------------------------------- programar
    @FXML
    private void onProgramar() {
        Paciente paciente = cmbPaciente.getValue();
        Usuario medico = cmbMedico.getValue();
        String motivo = leerMotivo();

        if (paciente == null) {
            lblMensaje.setText("Busque y elija un paciente.");
            return;
        }
        if (medico == null) {
            lblMensaje.setText("Seleccione el médico.");
            return;
        }
        LocalDateTime fechaHora = leerFechaHoraFormulario();
        if (fechaHora == null) {
            return;
        }
        if (motivo != null && motivo.length() > 200) {
            lblMensaje.setText("El motivo admite hasta 200 caracteres.");
            return;
        }

        try {
            Sesion.exigirAccion(Modulo.CITAS, Accion.CREAR);
            if (citaDAO.medicoOcupado(medico.getIdUsuario(), fechaHora)) {
                lblMensaje.setText("El médico ya tiene una cita activa en ese horario.");
                return;
            }
            if (citaDAO.pacienteOcupado(paciente.getIdPaciente(), fechaHora)) {
                lblMensaje.setText("El paciente ya tiene una cita activa en ese horario.");
                return;
            }
            int id = citaDAO.programar(paciente.getIdPaciente(), medico.getIdUsuario(), fechaHora, motivo,
                    Sesion.getUsuario().getIdUsuario());
            Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "CITA_PROGRAMADA", "Cita", id, null);
            terminar(fechaHora.toLocalDate(), "Cita programada correctamente.");
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (SQLException e) {
            if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {   // otro usuario tomó el horario justo antes
                lblMensaje.setText("Ese horario acaba de ser ocupado. Elija otro.");
            } else {
                mostrarError(e);
            }
        }
    }

    // ---------------------------------------------------------------- reprogramar
    @FXML
    private void onReprogramar() {
        if (seleccionada == null) {
            return;
        }
        Usuario medico = cmbMedico.getValue();
        if (medico == null) {
            lblMensaje.setText("Seleccione el médico.");
            return;
        }
        LocalDateTime fechaHora = leerFechaHoraFormulario();
        if (fechaHora == null) {
            return;
        }
        if (medico.getIdUsuario() == seleccionada.getIdMedico() && fechaHora.equals(seleccionada.getFechaHora())) {
            lblMensaje.setText("Elija un médico u horario distinto al de la cita actual.");
            return;
        }
        String motivo = leerMotivo();
        if (motivo != null && motivo.length() > 200) {
            lblMensaje.setText("El motivo admite hasta 200 caracteres.");
            return;
        }
        if (!Alertas.confirmar("Reprogramar cita", "La cita actual de " + seleccionada.getNombrePaciente()
                + " quedará cancelada (como reprogramada) y se creará una nueva. ¿Continuar?")) {
            return;
        }

        try {
            Sesion.exigirAccion(Modulo.CITAS, Accion.ACTUALIZAR);
            int nuevoId = citaDAO.reprogramar(seleccionada.getIdCita(), medico.getIdUsuario(), fechaHora, motivo,
                    Sesion.getUsuario().getIdUsuario());
            Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "CITA_REPROGRAMADA", "Cita", nuevoId,
                    "origen " + seleccionada.getIdCita());
            terminar(fechaHora.toLocalDate(), "Cita reprogramada correctamente.");
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (ReglaNegocioException e) {
            lblMensaje.setText(e.getMessage());
        } catch (SQLException e) {
            if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {
                lblMensaje.setText("Ese horario acaba de ser ocupado. Elija otro.");
            } else {
                mostrarError(e);
            }
        }
    }

    // ---------------------------------------------------------------- cancelar
    @FXML
    private void onCancelar() {
        if (seleccionada == null) {
            return;
        }
        Optional<String> motivo = Alertas.pedirTexto("Cancelar cita",
                "Motivo de la cancelación de la cita de " + seleccionada.getNombrePaciente() + " (opcional):");
        if (motivo.isEmpty()) {
            return;   // el usuario cerró la ventana: no se cancela
        }
        try {
            Sesion.exigirAccion(Modulo.CITAS, Accion.ACTUALIZAR);
            citaDAO.cancelar(seleccionada.getIdCita(), motivo.get());
            Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "CITA_CANCELADA", "Cita",
                    seleccionada.getIdCita(), null);
            terminar(seleccionada.getFechaHora().toLocalDate(), "Cita cancelada. El horario quedó libre.");
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (ReglaNegocioException e) {
            lblMensaje.setText(e.getMessage());
        } catch (SQLException e) {
            mostrarError(e);
        }
    }

    // ---------------------------------------------------------------- ficha del paciente
    @FXML
    private void onFicha() {
        if (seleccionada == null) {
            return;
        }
        try {
            Sesion.exigirAccion(Modulo.PACIENTES, Accion.LEER);
            Paciente p = pacienteDAO.obtener(seleccionada.getIdPaciente());
            if (p == null) {
                Alertas.advertencia("No se encontró al paciente de esta cita.");
                return;
            }
            Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "FICHA_ABIERTA", "Paciente",
                    p.getIdPaciente(), "desde la cita " + seleccionada.getIdCita());
            Alertas.info(armarFicha(p, seleccionada));
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (SQLException | IllegalStateException e) {
            mostrarError(e);
        }
    }

    private String armarFicha(Paciente p, Cita cita) throws SQLException {
        StringBuilder sb = new StringBuilder();
        sb.append("Paciente: ").append(p.getNombreCompleto()).append('\n');
        sb.append("DNI: ").append(p.getDni()).append('\n');
        sb.append("Edad: ").append(p.getEdad()).append(" años   |   Sexo: ").append(p.getSexoEtiqueta()).append('\n');
        sb.append("Fecha de nacimiento: ").append(Formatos.FECHA.format(p.getFechaNacimiento())).append('\n');
        sb.append("Teléfono: ").append(valor(p.getTelefono(), "—")).append('\n');
        sb.append("Dirección: ").append(valor(p.getDireccion(), "—")).append('\n');
        sb.append("Alergias: ").append(valor(p.getAlergias(), "Ninguna registrada")).append('\n');
        sb.append('\n').append("Cita: ").append(cita.getFechaTexto()).append(' ').append(cita.getHoraTexto())
                .append(" con ").append(cita.getNombreMedico()).append('\n');
        if (cita.getMotivo() != null) {
            sb.append("Motivo: ").append(cita.getMotivo()).append('\n');
        }
        if (Sesion.puede(Modulo.TRIAJE, Accion.LEER)) {
            Triaje t = triajeDAO.obtenerPorCita(cita.getIdCita());
            sb.append("Triaje: ").append(t == null ? "aún no registrado" : t.getResumen());
        }
        return sb.toString();
    }

    private static String valor(String texto, String porDefecto) {
        return texto == null || texto.isBlank() ? porDefecto : texto;
    }

    // ---------------------------------------------------------------- utilidades
    /** Tras una operación exitosa: muestra el día afectado, limpia el formulario y deja el mensaje. */
    private void terminar(LocalDate dia, String mensaje) {
        dpFecha.setValue(dia);
        prepararNueva();
        cargar();
        lblMensaje.setText(mensaje);
    }

    private void mostrarError(Exception e) {
        Alertas.error("Ocurrió un error al procesar la operación.");
        e.printStackTrace(); // el detalle va a la consola
    }
}
