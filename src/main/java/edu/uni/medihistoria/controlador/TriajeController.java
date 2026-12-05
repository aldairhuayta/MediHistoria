package edu.uni.medihistoria.controlador;

import edu.uni.medihistoria.datos.CitaDAO;
import edu.uni.medihistoria.datos.TriajeDAO;
import edu.uni.medihistoria.modelo.Accion;
import edu.uni.medihistoria.modelo.Cita;
import edu.uni.medihistoria.modelo.Modulo;
import edu.uni.medihistoria.modelo.ReglaNegocioException;
import edu.uni.medihistoria.modelo.Rol;
import edu.uni.medihistoria.modelo.Triaje;
import edu.uni.medihistoria.seguridad.Auditor;
import edu.uni.medihistoria.seguridad.Sesion;
import edu.uni.medihistoria.util.Alertas;
import edu.uni.medihistoria.util.Formatos;
import edu.uni.medihistoria.util.Validador;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Triaje (signos vitales). El Enfermero registra y corrige; el Médico solo consulta el triaje de SUS citas.
 */
public class TriajeController {
    @FXML private DatePicker dpFecha;
    @FXML private Label lblResumen;
    @FXML private TableView<Cita> tabla;
    @FXML private TableColumn<Cita, String> colHora;
    @FXML private TableColumn<Cita, String> colPaciente;
    @FXML private TableColumn<Cita, String> colMedico;
    @FXML private TableColumn<Cita, String> colEstado;
    @FXML private TableColumn<Cita, String> colTriaje;

    @FXML private Label lblCita;
    @FXML private TextField txtPeso;
    @FXML private TextField txtTalla;
    @FXML private TextField txtPresion;
    @FXML private TextField txtFrecuencia;
    @FXML private TextField txtTemperatura;
    @FXML private Button btnGuardar;
    @FXML private Label lblMensaje;

    private final CitaDAO citaDAO = new CitaDAO();
    private final TriajeDAO triajeDAO = new TriajeDAO();

    private Cita seleccionada;
    private Triaje existente;
    private boolean esMedico;
    private boolean puedeRegistrar;

    @FXML
    private void initialize() {
        Sesion.exigirAcceso(Modulo.TRIAJE);
        esMedico = Sesion.getUsuario().getRol() == Rol.MEDICO;
        puedeRegistrar = Sesion.puede(Modulo.TRIAJE, Accion.CREAR);

        colHora.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getHoraTexto()));
        colPaciente.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombrePaciente()));
        colMedico.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombreMedico()));
        colEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEstadoTexto()));
        colTriaje.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getTriajeTexto()));
        tabla.setPlaceholder(new Label("No hay citas para este día."));

        Formatos.configurar(dpFecha);
        dpFecha.setValue(LocalDate.now());
        dpFecha.valueProperty().addListener((obs, anterior, nuevo) -> cargar());
        tabla.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, nuevo) -> seleccionar(nuevo));

        habilitarFormulario(false);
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
        // el médico solo ve el triaje de sus propias citas
        Integer idMedico = esMedico ? Integer.valueOf(Sesion.getUsuario().getIdUsuario()) : null;
        try {
            List<Cita> citas = citaDAO.listarPorFecha(fecha, idMedico, false);
            tabla.setItems(FXCollections.observableArrayList(citas));
            long pendientes = citas.stream().filter(c -> c.isProgramada() && !c.isTieneTriaje()).count();
            lblResumen.setText(citas.size() + " cita(s) el " + Formatos.FECHA.format(fecha)
                    + "  |  " + pendientes + " sin triaje");
        } catch (SQLException e) {
            mostrarError(e);
        }
    }

    private void habilitarFormulario(boolean activo) {
        for (TextField campo : new TextField[]{txtPeso, txtTalla, txtPresion, txtFrecuencia, txtTemperatura}) {
            campo.setEditable(activo);
        }
        btnGuardar.setDisable(!activo);
    }

    private void limpiar() {
        txtPeso.clear();
        txtTalla.clear();
        txtPresion.clear();
        txtFrecuencia.clear();
        txtTemperatura.clear();
    }

    private void seleccionar(Cita cita) {
        seleccionada = cita;
        existente = null;
        lblMensaje.setText("");
        limpiar();
        if (cita == null) {
            lblCita.setText("Seleccione una cita de la lista.");
            habilitarFormulario(false);
            return;
        }
        lblCita.setText("Triaje de: " + cita.getNombrePaciente() + "  |  " + cita.getHoraTexto()
                + "  |  " + cita.getNombreMedico());
        try {
            existente = triajeDAO.obtenerPorCita(cita.getIdCita());
        } catch (SQLException e) {
            mostrarError(e);
            habilitarFormulario(false);
            return;
        }
        if (existente != null) {
            txtPeso.setText(String.valueOf(existente.getPesoKg()));
            txtTalla.setText(String.valueOf(existente.getTallaCm()));
            txtPresion.setText(existente.getPresionArterial());
            txtFrecuencia.setText(String.valueOf(existente.getFrecuenciaCardiaca()));
            txtTemperatura.setText(String.valueOf(existente.getTemperaturaC()));
        }
        // solo el enfermero edita, y solo mientras la cita sigue programada
        habilitarFormulario(puedeRegistrar && cita.isProgramada());
        if (puedeRegistrar && !cita.isProgramada()) {
            lblMensaje.setText("Solo se puede registrar o corregir el triaje de una cita programada.");
        } else if (!puedeRegistrar && existente == null) {
            lblMensaje.setText("El triaje de esta cita todavía no fue registrado por enfermería.");
        }
    }

    @FXML
    private void onGuardar() {
        if (seleccionada == null) {
            return;
        }
        Double peso = Validador.parseDecimal(txtPeso.getText());
        Integer talla = Validador.parseEntero(txtTalla.getText());
        String presion = txtPresion.getText() == null ? "" : txtPresion.getText().trim();
        Integer frecuencia = Validador.parseEntero(txtFrecuencia.getText());
        Double temperatura = Validador.parseDecimal(txtTemperatura.getText());

        if (peso == null || !Validador.esPesoValido(peso)) {
            lblMensaje.setText("Peso inválido: ingrese los kilogramos (entre 1 y 400). Ej. 68.5");
            return;
        }
        if (talla == null || !Validador.esTallaValida(talla)) {
            lblMensaje.setText("Talla inválida: ingrese los centímetros (entre 30 y 260). Ej. 165");
            return;
        }
        if (!Validador.esPresionArterial(presion)) {
            lblMensaje.setText("Presión arterial inválida: use el formato sistólica/diastólica. Ej. 120/80");
            return;
        }
        if (frecuencia == null || !Validador.esFrecuenciaCardiacaValida(frecuencia)) {
            lblMensaje.setText("Frecuencia cardíaca inválida: latidos por minuto (entre 20 y 250). Ej. 72");
            return;
        }
        if (temperatura == null || !Validador.esTemperaturaValida(temperatura)) {
            lblMensaje.setText("Temperatura inválida: grados Celsius entre 30 y 45. Ej. 36.5");
            return;
        }
        double temperaturaRedondeada = Math.round(temperatura * 10) / 10.0;   // la base guarda un decimal

        try {
            if (existente == null) {
                Sesion.exigirAccion(Modulo.TRIAJE, Accion.CREAR);
                Triaje nuevo = new Triaje(0, seleccionada.getIdCita(), Sesion.getUsuario().getIdUsuario(), peso, talla,
                        presion, frecuencia, temperaturaRedondeada, null);
                int id = triajeDAO.insertar(nuevo);
                Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "TRIAJE_REGISTRADO", "Triaje", id, null);
            } else {
                Sesion.exigirAccion(Modulo.TRIAJE, Accion.ACTUALIZAR);
                existente.setPesoKg(peso);
                existente.setTallaCm(talla);
                existente.setPresionArterial(presion);
                existente.setFrecuenciaCardiaca(frecuencia);
                existente.setTemperaturaC(temperaturaRedondeada);
                triajeDAO.actualizar(existente);
                Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "TRIAJE_ACTUALIZADO", "Triaje",
                        existente.getIdTriaje(), null);
            }
            int idCita = seleccionada.getIdCita();
            cargar();
            tabla.getItems().stream().filter(c -> c.getIdCita() == idCita).findFirst()
                    .ifPresent(c -> tabla.getSelectionModel().select(c));
            lblMensaje.setText("Triaje guardado correctamente.");
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (ReglaNegocioException e) {
            lblMensaje.setText(e.getMessage());
        } catch (SQLException e) {
            mostrarError(e);
        }
    }

    private void mostrarError(Exception e) {
        Alertas.error("Ocurrió un error al procesar la operación.");
        e.printStackTrace(); // el detalle va a la consola
    }
}
