package edu.uni.medihistoria.controlador;

import edu.uni.medihistoria.datos.ConsultaDAO;
import edu.uni.medihistoria.datos.PacienteDAO;
import edu.uni.medihistoria.datos.TriajeDAO;
import edu.uni.medihistoria.modelo.Accion;
import edu.uni.medihistoria.modelo.Consulta;
import edu.uni.medihistoria.modelo.Modulo;
import edu.uni.medihistoria.modelo.Paciente;
import edu.uni.medihistoria.modelo.Triaje;
import edu.uni.medihistoria.seguridad.Auditor;
import edu.uni.medihistoria.seguridad.Sesion;
import edu.uni.medihistoria.util.Alertas;
import edu.uni.medihistoria.util.Formatos;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.util.List;

/** Historial clínico: consultas cerradas de un paciente, de la más reciente a la más antigua (solo lectura). */
public class HistorialController {
    @FXML private TextField txtBuscar;
    @FXML private ComboBox<Paciente> cmbPaciente;
    @FXML private Label lblPaciente;
    @FXML private TableView<Consulta> tabla;
    @FXML private TableColumn<Consulta, String> colFecha;
    @FXML private TableColumn<Consulta, String> colMedico;
    @FXML private TableColumn<Consulta, String> colMotivo;
    @FXML private Label lblTriaje;
    @FXML private TextArea txtSubjetivo;
    @FXML private TextArea txtObjetivo;
    @FXML private TextArea txtAnalisis;
    @FXML private TextArea txtPlan;
    @FXML private Label lblMensaje;

    private final PacienteDAO pacienteDAO = new PacienteDAO();
    private final ConsultaDAO consultaDAO = new ConsultaDAO();
    private final TriajeDAO triajeDAO = new TriajeDAO();

    @FXML
    private void initialize() {
        Sesion.exigirAcceso(Modulo.CONSULTA);
        colFecha.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getFechaTexto()));
        colMedico.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombreMedico()));
        colMotivo.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getMotivoCita() == null ? "" : c.getValue().getMotivoCita()));
        tabla.setPlaceholder(new Label("Busque un paciente para ver su historial."));
        cmbPaciente.setConverter(new StringConverter<Paciente>() {
            @Override
            public String toString(Paciente p) {
                return p == null ? "" : p.getNombreCompleto() + "  (DNI " + p.getDniEnmascarado() + ")";
            }

            @Override public Paciente fromString(String texto) { return null; }
        });
        cmbPaciente.valueProperty().addListener((obs, anterior, nuevo) -> cargarHistorial(nuevo));
        tabla.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, nuevo) -> mostrarDetalle(nuevo));
        for (TextArea area : new TextArea[]{txtSubjetivo, txtObjetivo, txtAnalisis, txtPlan}) {
            area.setEditable(false);
        }
    }

    @FXML
    private void onBuscar() {
        try {
            Sesion.exigirAccion(Modulo.PACIENTES, Accion.LEER);
            List<Paciente> encontrados = pacienteDAO.buscar(txtBuscar.getText());
            cmbPaciente.getItems().setAll(encontrados);
            limpiarDetalle();
            tabla.getItems().clear();
            if (encontrados.isEmpty()) {
                lblMensaje.setText("No se encontraron pacientes.");
                lblPaciente.setText("");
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

    private void cargarHistorial(Paciente p) {
        limpiarDetalle();
        if (p == null) {
            tabla.getItems().clear();
            return;
        }
        try {
            List<Consulta> consultas = consultaDAO.listarCerradasPorPaciente(p.getIdPaciente());
            tabla.setItems(FXCollections.observableArrayList(consultas));
            lblPaciente.setText("Historial de " + p.getNombreCompleto() + "  |  " + p.getEdad() + " años  |  Alergias: "
                    + (p.getAlergias() == null || p.getAlergias().isBlank() ? "ninguna registrada" : p.getAlergias()));
            lblMensaje.setText(consultas.isEmpty() ? "Este paciente aún no tiene consultas cerradas."
                    : consultas.size() + " consulta(s). Seleccione una para ver la nota completa.");
            Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "HISTORIAL_CONSULTADO", "Paciente",
                    p.getIdPaciente(), null);
        } catch (SQLException | IllegalStateException e) {
            mostrarError(e);
        }
    }

    private void limpiarDetalle() {
        txtSubjetivo.clear();
        txtObjetivo.clear();
        txtAnalisis.clear();
        txtPlan.clear();
        lblTriaje.setText("");
    }

    private void mostrarDetalle(Consulta c) {
        limpiarDetalle();
        if (c == null) {
            return;
        }
        txtSubjetivo.setText(c.getSubjetivo());
        txtObjetivo.setText(c.getObjetivo());
        txtAnalisis.setText(c.getAnalisis());
        txtPlan.setText(c.getPlan());
        try {
            if (Sesion.puede(Modulo.TRIAJE, Accion.LEER)) {
                Triaje t = triajeDAO.obtenerPorCita(c.getIdCita());
                lblTriaje.setText(t == null ? "Triaje: no registrado" : "Triaje: " + t.getResumen());
            }
        } catch (SQLException e) {
            mostrarError(e);
        }
        Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "CONSULTA_VISTA", "Consulta", c.getIdConsulta(), null);
    }

    private void mostrarError(Exception e) {
        Alertas.error("Ocurrió un error al procesar la operación.");
        e.printStackTrace(); // el detalle va a la consola
    }
}
