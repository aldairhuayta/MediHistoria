package edu.uni.medihistoria.controlador;

import edu.uni.medihistoria.datos.PacienteDAO;
import edu.uni.medihistoria.modelo.Accion;
import edu.uni.medihistoria.modelo.Modulo;
import edu.uni.medihistoria.modelo.Paciente;
import edu.uni.medihistoria.seguridad.Auditor;
import edu.uni.medihistoria.seguridad.Sesion;
import edu.uni.medihistoria.util.Alertas;
import edu.uni.medihistoria.util.Validador;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Registro, búsqueda y actualización de pacientes.
 * Permisos: Recepcionista crea, lee y actualiza; Médico lee y actualiza; Enfermero solo lee.
 */
public class PacienteController {
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    @FXML private TextField txtBuscar;
    @FXML private Label lblResultados;
    @FXML private TableView<Paciente> tabla;
    @FXML private TableColumn<Paciente, String> colDni;
    @FXML private TableColumn<Paciente, String> colApellidos;
    @FXML private TableColumn<Paciente, String> colNombres;
    @FXML private TableColumn<Paciente, String> colEdad;
    @FXML private TableColumn<Paciente, String> colSexo;

    @FXML private TextField txtDni;
    @FXML private DatePicker dpNacimiento;
    @FXML private TextField txtApellidos;
    @FXML private TextField txtNombres;
    @FXML private ComboBox<String> cmbSexo;
    @FXML private TextField txtTelefono;
    @FXML private TextField txtDireccion;
    @FXML private TextArea txtAlergias;
    @FXML private Button btnNuevo;
    @FXML private Button btnGuardar;
    @FXML private Label lblMensaje;

    private final PacienteDAO dao = new PacienteDAO();
    private Paciente seleccionado;
    private boolean puedeCrear;
    private boolean puedeEditar;

    @FXML
    private void initialize() {
        Sesion.exigirAcceso(Modulo.PACIENTES);
        puedeCrear = Sesion.puede(Modulo.PACIENTES, Accion.CREAR);
        puedeEditar = Sesion.puede(Modulo.PACIENTES, Accion.ACTUALIZAR);

        colDni.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDniEnmascarado()));
        colApellidos.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getApellidos()));
        colNombres.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombres()));
        colEdad.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().getEdad())));
        colSexo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getSexoEtiqueta()));
        tabla.setPlaceholder(new Label("No se encontraron pacientes."));

        cmbSexo.getItems().setAll("Masculino", "Femenino");
        dpNacimiento.setPromptText("dd/mm/aaaa");
        dpNacimiento.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate fecha) {
                return fecha == null ? "" : FORMATO_FECHA.format(fecha);
            }

            @Override
            public LocalDate fromString(String texto) {
                try {
                    return texto == null || texto.isBlank() ? null : LocalDate.parse(texto.trim(), FORMATO_FECHA);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });

        tabla.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, nuevo) -> mostrarEnFormulario(nuevo));
        btnNuevo.setDisable(!puedeCrear);

        buscar();
        prepararNuevo();
    }

    // ---------------------------------------------------------------- búsqueda
    @FXML
    private void onBuscar() {
        buscar();
    }

    @FXML
    private void onLimpiar() {
        txtBuscar.clear();
        buscar();
    }

    private void buscar() {
        try {
            var lista = dao.buscar(txtBuscar.getText());
            tabla.setItems(FXCollections.observableArrayList(lista));
            lblResultados.setText(lista.size() + " paciente(s) encontrado(s).");
        } catch (SQLException | IllegalStateException e) {
            mostrarError(e);
        }
    }

    // ---------------------------------------------------------------- formulario
    /** Habilita o bloquea el formulario según los permisos del rol. */
    private void habilitar(boolean datos, boolean dni) {
        txtDni.setEditable(dni);
        for (TextInputControl campo : new TextInputControl[]{txtApellidos, txtNombres, txtTelefono,
                txtDireccion, txtAlergias}) {
            campo.setEditable(datos);
        }
        dpNacimiento.setDisable(!datos);
        cmbSexo.setDisable(!datos);
        btnGuardar.setDisable(!datos);
    }

    private void prepararNuevo() {
        seleccionado = null;
        tabla.getSelectionModel().clearSelection();
        txtDni.clear();
        txtApellidos.clear();
        txtNombres.clear();
        dpNacimiento.setValue(null);
        dpNacimiento.getEditor().clear();
        cmbSexo.setValue(null);
        txtTelefono.clear();
        txtDireccion.clear();
        txtAlergias.clear();
        habilitar(puedeCrear, puedeCrear);
    }

    private void mostrarEnFormulario(Paciente p) {
        if (p == null) {
            return;
        }
        seleccionado = p;
        txtDni.setText(p.getDni());
        txtApellidos.setText(p.getApellidos());
        txtNombres.setText(p.getNombres());
        dpNacimiento.setValue(p.getFechaNacimiento());
        cmbSexo.setValue(p.getSexoEtiqueta());
        txtTelefono.setText(p.getTelefono());
        txtDireccion.setText(p.getDireccion());
        txtAlergias.setText(p.getAlergias());
        habilitar(puedeEditar, false);   // el DNI nunca se modifica
        lblMensaje.setText("");
        Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "PACIENTE_CONSULTADO", "Paciente",
                p.getIdPaciente(), null);
    }

    @FXML
    private void onNuevo() {
        prepararNuevo();
        lblMensaje.setText("");
    }

    /** Lee la fecha escrita o elegida (aunque no se haya confirmado con Enter). */
    private LocalDate leerFecha() {
        String texto = dpNacimiento.getEditor().getText();
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim(), FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String textoONulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    // ---------------------------------------------------------------- guardar
    @FXML
    private void onGuardar() {
        String dni = txtDni.getText().trim();
        String nombres = txtNombres.getText().trim();
        String apellidos = txtApellidos.getText().trim();
        LocalDate nacimiento = leerFecha();
        String sexo = cmbSexo.getValue() == null ? null : ("Masculino".equals(cmbSexo.getValue()) ? "M" : "F");
        String telefono = textoONulo(txtTelefono.getText());
        String direccion = textoONulo(txtDireccion.getText());
        String alergias = textoONulo(txtAlergias.getText());

        if (seleccionado == null && !Validador.esDni(dni)) {
            lblMensaje.setText("El DNI debe tener exactamente 8 dígitos.");
            return;
        }
        if (!Validador.esTextoValido(apellidos, 60) || !Validador.esTextoValido(nombres, 60)) {
            lblMensaje.setText("Los apellidos y los nombres son obligatorios (máximo 60 caracteres).");
            return;
        }
        if (!Validador.esFechaNacimientoValida(nacimiento)) {
            lblMensaje.setText("Ingrese una fecha de nacimiento válida (dd/mm/aaaa), que no sea futura.");
            return;
        }
        if (sexo == null) {
            lblMensaje.setText("Seleccione el sexo.");
            return;
        }
        if (!Validador.esTelefonoValido(telefono)) {
            lblMensaje.setText("El teléfono debe tener de 6 a 20 caracteres: números, espacios, + ( ) o guion.");
            return;
        }
        if ((direccion != null && direccion.length() > 150) || (alergias != null && alergias.length() > 300)) {
            lblMensaje.setText("La dirección admite hasta 150 caracteres y las alergias hasta 300.");
            return;
        }

        try {
            boolean guardado;
            if (seleccionado == null) {
                Sesion.exigirAccion(Modulo.PACIENTES, Accion.CREAR);
                guardado = crear(dni, nombres, apellidos, nacimiento, sexo, telefono, direccion, alergias);
            } else {
                Sesion.exigirAccion(Modulo.PACIENTES, Accion.ACTUALIZAR);
                guardado = editar(nombres, apellidos, nacimiento, sexo, telefono, direccion, alergias);
            }
            if (!guardado) {
                return;
            }
            buscar();
            prepararNuevo();
            lblMensaje.setText("Paciente guardado correctamente.");
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (SQLException e) {
            if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {   // clave única duplicada
                lblMensaje.setText("Ya existe un paciente con ese DNI.");
            } else {
                mostrarError(e);
            }
        } catch (IllegalStateException e) {
            mostrarError(e);
        }
    }

    private boolean crear(String dni, String nombres, String apellidos, LocalDate nacimiento, String sexo,
                          String telefono, String direccion, String alergias) throws SQLException {
        if (dao.existeDni(dni)) {
            lblMensaje.setText("Ya existe un paciente con ese DNI.");
            return false;
        }
        Paciente nuevo = new Paciente(0, dni, nombres, apellidos, nacimiento, sexo, telefono, direccion,
                alergias, null);
        int id = dao.insertar(nuevo);
        // la auditoría no guarda datos personales: solo quién hizo qué sobre qué registro
        Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "PACIENTE_CREADO", "Paciente", id, null);
        return true;
    }

    private boolean editar(String nombres, String apellidos, LocalDate nacimiento, String sexo,
                           String telefono, String direccion, String alergias) throws SQLException {
        seleccionado.setNombres(nombres);
        seleccionado.setApellidos(apellidos);
        seleccionado.setFechaNacimiento(nacimiento);
        seleccionado.setSexo(sexo);
        seleccionado.setTelefono(telefono);
        seleccionado.setDireccion(direccion);
        seleccionado.setAlergias(alergias);
        dao.actualizar(seleccionado);
        Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "PACIENTE_ACTUALIZADO", "Paciente",
                seleccionado.getIdPaciente(), null);
        return true;
    }

    private void mostrarError(Exception e) {
        Alertas.error("Ocurrió un error al procesar la operación.");
        e.printStackTrace(); // el detalle va a la consola
    }
}
