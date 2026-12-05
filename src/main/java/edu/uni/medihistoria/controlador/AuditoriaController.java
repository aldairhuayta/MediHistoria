package edu.uni.medihistoria.controlador;

import edu.uni.medihistoria.datos.AuditoriaDAO;
import edu.uni.medihistoria.modelo.Modulo;
import edu.uni.medihistoria.modelo.RegistroAuditoria;
import edu.uni.medihistoria.seguridad.Auditor;
import edu.uni.medihistoria.seguridad.Sesion;
import edu.uni.medihistoria.util.Alertas;
import edu.uni.medihistoria.util.Formatos;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Consulta de la bitácora de auditoría (solo el Administrador, solo lectura). */
public class AuditoriaController {
    private static final int LIMITE = 500;
    private static final String TODAS = "(Todas las acciones)";

    @FXML private DatePicker dpDesde;
    @FXML private DatePicker dpHasta;
    @FXML private ComboBox<String> cmbAccion;
    @FXML private Label lblResumen;
    @FXML private TableView<RegistroAuditoria> tabla;
    @FXML private TableColumn<RegistroAuditoria, String> colFecha;
    @FXML private TableColumn<RegistroAuditoria, String> colUsuario;
    @FXML private TableColumn<RegistroAuditoria, String> colAccion;
    @FXML private TableColumn<RegistroAuditoria, String> colEntidad;
    @FXML private TableColumn<RegistroAuditoria, String> colId;
    @FXML private TableColumn<RegistroAuditoria, String> colDetalle;

    private final AuditoriaDAO dao = new AuditoriaDAO();

    @FXML
    private void initialize() {
        Sesion.exigirAcceso(Modulo.AUDITORIA);
        colFecha.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getFechaTexto()));
        colUsuario.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getUsuario()));
        colAccion.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getAccion()));
        colEntidad.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEntidad()));
        colId.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getIdEntidadTexto()));
        colDetalle.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDetalle()));
        tabla.setPlaceholder(new Label("No hay eventos en el rango elegido."));

        Formatos.configurar(dpDesde);
        Formatos.configurar(dpHasta);
        dpHasta.setValue(LocalDate.now());
        dpDesde.setValue(LocalDate.now().minusDays(7));

        try {
            cmbAccion.getItems().add(TODAS);
            cmbAccion.getItems().addAll(dao.listarAcciones());
            cmbAccion.setValue(TODAS);
        } catch (SQLException e) {
            mostrarError(e);
        }
        Auditor.registrar(Sesion.getUsuario().getIdUsuario(), "AUDITORIA_CONSULTADA", "Auditoria", null, null);
        onBuscar();
    }

    @FXML
    private void onBuscar() {
        LocalDate desde = Formatos.leerFecha(dpDesde);
        LocalDate hasta = Formatos.leerFecha(dpHasta);
        if (desde == null || hasta == null) {
            lblResumen.setText("Escriba o elija fechas válidas (dd/mm/aaaa).");
            return;
        }
        if (desde.isAfter(hasta)) {
            lblResumen.setText("La fecha inicial no puede ser posterior a la final.");
            return;
        }
        String accion = TODAS.equals(cmbAccion.getValue()) ? null : cmbAccion.getValue();
        try {
            Sesion.exigirAcceso(Modulo.AUDITORIA);
            List<RegistroAuditoria> eventos = dao.listar(desde, hasta, accion, LIMITE);
            tabla.setItems(FXCollections.observableArrayList(eventos));
            lblResumen.setText(eventos.size() + " evento(s)"
                    + (eventos.size() == LIMITE ? " (se muestran los " + LIMITE + " más recientes; acote el rango)" : "")
                    + ". La auditoría es de solo lectura: no se puede editar ni borrar.");
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (SQLException e) {
            mostrarError(e);
        }
    }

    private void mostrarError(Exception e) {
        Alertas.error("Ocurrió un error al procesar la operación.");
        e.printStackTrace(); // el detalle va a la consola
    }
}
