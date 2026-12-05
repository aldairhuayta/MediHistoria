package edu.uni.medihistoria.controlador;

import edu.uni.medihistoria.datos.CitaDAO;
import edu.uni.medihistoria.datos.ConsultaDAO;
import edu.uni.medihistoria.datos.TriajeDAO;
import edu.uni.medihistoria.modelo.Accion;
import edu.uni.medihistoria.modelo.Cita;
import edu.uni.medihistoria.modelo.Consulta;
import edu.uni.medihistoria.modelo.Modulo;
import edu.uni.medihistoria.modelo.ReglaNegocioException;
import edu.uni.medihistoria.modelo.Rol;
import edu.uni.medihistoria.modelo.Triaje;
import edu.uni.medihistoria.seguridad.Auditor;
import edu.uni.medihistoria.seguridad.Sesion;
import edu.uni.medihistoria.util.Alertas;
import edu.uni.medihistoria.util.Formatos;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Consulta (nota SOAP). El médico redacta la nota de SUS citas: puede guardarla como borrador y luego cerrarla.
 * Una nota cerrada ya no se puede modificar (lo garantiza también la base de datos). El enfermero solo consulta.
 */
public class ConsultaController {
    private static final int MAX_CAMPO = 2000;

    @FXML private DatePicker dpFecha;
    @FXML private Label lblResumen;
    @FXML private TableView<Cita> tabla;
    @FXML private TableColumn<Cita, String> colHora;
    @FXML private TableColumn<Cita, String> colPaciente;
    @FXML private TableColumn<Cita, String> colMotivo;
    @FXML private TableColumn<Cita, String> colEstado;
    @FXML private TableColumn<Cita, String> colTriaje;

    @FXML private Label lblCita;
    @FXML private Label lblTriaje;
    @FXML private Label lblEstadoNota;
    @FXML private TextArea txtSubjetivo;
    @FXML private TextArea txtObjetivo;
    @FXML private TextArea txtAnalisis;
    @FXML private TextArea txtPlan;
    @FXML private Button btnBorrador;
    @FXML private Button btnCerrar;
    @FXML private Label lblMensaje;

    private final CitaDAO citaDAO = new CitaDAO();
    private final ConsultaDAO consultaDAO = new ConsultaDAO();
    private final TriajeDAO triajeDAO = new TriajeDAO();

    private Cita seleccionada;
    private Consulta existente;
    private boolean esMedico;
    private boolean puedeRedactar;

    @FXML
    private void initialize() {
        Sesion.exigirAcceso(Modulo.CONSULTA);
        esMedico = Sesion.getUsuario().getRol() == Rol.MEDICO;
        puedeRedactar = Sesion.puede(Modulo.CONSULTA, Accion.CREAR);

        colHora.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getHoraTexto()));
        colPaciente.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombrePaciente()));
        colMotivo.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getMotivo() == null ? "" : c.getValue().getMotivo()));
        colEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEstadoTexto()));
        colTriaje.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getTriajeTexto()));
        tabla.setPlaceholder(new Label("No hay citas para este día."));

        Formatos.configurar(dpFecha);
        dpFecha.setValue(LocalDate.now());
        dpFecha.valueProperty().addListener((obs, anterior, nuevo) -> cargar());
        tabla.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, nuevo) -> seleccionar(nuevo));

        habilitar(false);
        cargar();
    }

    @FXML
    private void onActualizar() {
        cargar();
    }

    private void cargar() {
        LocalDate fecha = Formatos.leerFecha(dpFecha);
        if (fecha == null) {
            lblResumen.setText("Escriba o elija una fecha válida (dd/mm/aaaa).");
            return;
        }
        // un médico solo ve las citas propias
        Integer idMedico = esMedico ? Integer.valueOf(Sesion.getUsuario().getIdUsuario()) : null;
        try {
            List<Cita> citas = citaDAO.listarPorFecha(fecha, idMedico, false);
            tabla.setItems(FXCollections.observableArrayList(citas));
            long pendientes = citas.stream().filter(Cita::isProgramada).count();
            lblResumen.setText(citas.size() + " cita(s) el " + Formatos.FECHA.format(fecha)
                    + "  |  " + pendientes + " por atender");
        } catch (SQLException e) {
            mostrarError(e);
        }
    }

    private void habilitar(boolean editable) {
        for (TextArea area : new TextArea[]{txtSubjetivo, txtObjetivo, txtAnalisis, txtPlan}) {
            area.setEditable(editable);
        }
        btnBorrador.setDisable(!editable);
        btnCerrar.setDisable(!editable);
    }

    private void limpiar() {
        txtSubjetivo.clear();
        txtObjetivo.clear();
        txtAnalisis.clear();
        txtPlan.clear();
        lblTriaje.setText("");
        lblEstadoNota.setText("");
        lblMensaje.setText("");
    }

    private void seleccionar(Cita cita) {
        seleccionada = cita;
        existente = null;
        limpiar();
        if (cita == null) {
            lblCita.setText("Seleccione una cita de la lista.");
            habilitar(false);
            return;
        }
        lblCita.setText("Paciente: " + cita.getNombrePaciente() + "  |  " + cita.getHoraTexto()
                + "  |  " + cita.getNombreMedico());
        try {
            if (Sesion.puede(Modulo.TRIAJE, Accion.LEER)) {
                Triaje t = triajeDAO.obtenerPorCita(cita.getIdCita());
                lblTriaje.setText(t == null ? "Triaje: aún no registrado" : "Triaje: " + t.getResumen());
            }
            existente = consultaDAO.obtenerPorCita(cita.getIdCita());
        } catch (SQLException | IllegalStateException e) {
            mostrarError(e);
            habilitar(false);
            return;
        }
        if (existente != null) {
            txtSubjetivo.setText(existente.getSubjetivo());
            txtObjetivo.setText(existente.getObjetivo());
            txtAnalisis.setText(existente.getAnalisis());
            txtPlan.setText(existente.getPlan());
            Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "CONSULTA_VISTA", "Consulta",
                    existente.getIdConsulta(), null);
        }
        lblEstadoNota.setText(textoEstado());
        boolean editable = puedeRedactar && cita.isProgramada() && (existente == null || !existente.isCerrada());
        habilitar(editable);
        if (puedeRedactar && !cita.isProgramada() && existente == null) {
            lblMensaje.setText("Esta cita no está programada: no admite una nota nueva.");
        }
    }

    private String textoEstado() {
        if (existente == null) {
            return "Nota: sin iniciar";
        }
        return existente.isCerrada()
                ? "Nota CERRADA el " + existente.getCierreTexto() + " (no se puede modificar)"
                : "Nota en BORRADOR (se puede seguir editando)";
    }

    /** Lee los cuatro campos; devuelve null y muestra el motivo si no cumplen las reglas. */
    private String[] leerCampos(boolean todosObligatorios) {
        String[] campos = {txtSubjetivo.getText(), txtObjetivo.getText(), txtAnalisis.getText(), txtPlan.getText()};
        String[] nombres = {"Subjetivo", "Objetivo", "Análisis", "Plan"};
        boolean alguno = false;
        for (int i = 0; i < campos.length; i++) {
            campos[i] = campos[i] == null ? "" : campos[i].trim();
            alguno |= !campos[i].isEmpty();
            if (campos[i].length() > MAX_CAMPO) {
                lblMensaje.setText(nombres[i] + ": máximo " + MAX_CAMPO + " caracteres.");
                return null;
            }
            if (todosObligatorios && campos[i].isEmpty()) {
                lblMensaje.setText("Para cerrar la consulta complete los cuatro campos (falta: " + nombres[i] + ").");
                return null;
            }
        }
        if (!alguno) {
            lblMensaje.setText("Escriba al menos un campo antes de guardar.");
            return null;
        }
        return campos;
    }

    @FXML
    private void onBorrador() {
        if (seleccionada == null) {
            return;
        }
        String[] c = leerCampos(false);
        if (c == null) {
            return;
        }
        try {
            Sesion.exigirAccion(Modulo.CONSULTA, Accion.CREAR);
            int id = consultaDAO.guardarBorrador(seleccionada.getIdCita(), Sesion.getUsuario().getIdUsuario(),
                    c[0], c[1], c[2], c[3]);
            Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "CONSULTA_BORRADOR", "Consulta", id, null);
            refrescarSeleccion("Borrador guardado correctamente.");
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (ReglaNegocioException e) {
            lblMensaje.setText(e.getMessage());
        } catch (SQLException | IllegalStateException e) {
            mostrarError(e);
        }
    }

    @FXML
    private void onCerrar() {
        if (seleccionada == null) {
            return;
        }
        String[] c = leerCampos(true);
        if (c == null) {
            return;
        }
        if (!Alertas.confirmar("Cerrar consulta", "Al cerrar la consulta de " + seleccionada.getNombrePaciente()
                + " la nota NO podrá modificarse y la cita quedará como Atendida. ¿Desea continuar?")) {
            return;
        }
        try {
            Sesion.exigirAccion(Modulo.CONSULTA, Accion.ACTUALIZAR);
            int id = consultaDAO.cerrar(seleccionada.getIdCita(), Sesion.getUsuario().getIdUsuario(),
                    c[0], c[1], c[2], c[3]);
            Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "CONSULTA_CERRADA", "Consulta", id, null);
            refrescarSeleccion("Consulta cerrada. La cita quedó como Atendida.");
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (ReglaNegocioException e) {
            lblMensaje.setText(e.getMessage());
        } catch (SQLException | IllegalStateException e) {
            mostrarError(e);
        }
    }

    private void refrescarSeleccion(String mensaje) {
        int idCita = seleccionada.getIdCita();
        cargar();
        tabla.getItems().stream().filter(c -> c.getIdCita() == idCita).findFirst()
                .ifPresent(c -> tabla.getSelectionModel().select(c));
        lblMensaje.setText(mensaje);
    }

    private void mostrarError(Exception e) {
        Alertas.error("Ocurrió un error al procesar la operación.");
        e.printStackTrace(); // el detalle va a la consola
    }
}
