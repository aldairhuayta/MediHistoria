package edu.uni.medihistoria.controlador;

import edu.uni.medihistoria.modelo.Modulo;
import edu.uni.medihistoria.modelo.Usuario;
import edu.uni.medihistoria.seguridad.Auditor;
import edu.uni.medihistoria.seguridad.Sesion;
import edu.uni.medihistoria.util.Alertas;
import edu.uni.medihistoria.util.Navegador;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;

public class PrincipalController {
    @FXML private StackPane contenido;
    @FXML private Label lblBienvenida;
    @FXML private Label lblRol;
    @FXML private Label lblSesion;

    @FXML private Menu menuGestion;
    @FXML private Menu menuAdmin;
    @FXML private MenuItem miPacientes;
    @FXML private MenuItem miCitas;
    @FXML private MenuItem miTriaje;
    @FXML private MenuItem miConsulta;
    @FXML private MenuItem miHistorial;
    @FXML private MenuItem miUsuarios;
    @FXML private MenuItem miAuditoria;
    @FXML private MenuItem miReportes;

    private Node inicio;

    @FXML
    private void initialize() {
        Usuario u = Sesion.getUsuario();
        lblBienvenida.setText("Bienvenido(a), " + u.getNombreCompleto());
        lblRol.setText("Rol: " + u.getRol().getEtiqueta());
        lblSesion.setText("Usuario: " + u.getUsuario() + "   |   Rol: " + u.getRol().getEtiqueta());
        inicio = contenido.getChildren().get(0);
        aplicarPermisos();
    }

    /** Muestra solo las opciones de menú que el rol puede usar. */
    private void aplicarPermisos() {
        configurar(miPacientes, Modulo.PACIENTES);
        configurar(miCitas, Modulo.CITAS);
        configurar(miTriaje, Modulo.TRIAJE);
        configurar(miConsulta, Modulo.CONSULTA);
        configurar(miHistorial, Modulo.CONSULTA);
        configurar(miUsuarios, Modulo.USUARIOS);
        configurar(miAuditoria, Modulo.AUDITORIA);
        configurar(miReportes, Modulo.REPORTES);
        menuGestion.setVisible(miPacientes.isVisible() || miCitas.isVisible()
                || miTriaje.isVisible() || miConsulta.isVisible() || miHistorial.isVisible());
        menuAdmin.setVisible(miUsuarios.isVisible() || miAuditoria.isVisible() || miReportes.isVisible());
    }

    private void configurar(MenuItem item, Modulo modulo) {
        item.setVisible(Sesion.puedeAcceder(modulo));
    }

    /** Abre un módulo, verificando de nuevo el permiso (no basta con ocultar el menú). */
    private void abrir(Modulo modulo, String fxml, String sprint) {
        try {
            Sesion.exigirAcceso(modulo);
            if (fxml == null) {
                mostrarPendiente(modulo.getEtiqueta(), sprint);
                return;
            }
            contenido.getChildren().setAll(Navegador.cargar(fxml));
        } catch (SecurityException e) {
            Alertas.advertencia(e.getMessage());
        } catch (IOException e) {
            e.printStackTrace();
            Alertas.error("No se pudo abrir el módulo.");
        }
    }

    private void mostrarPendiente(String modulo, String cuando) {
        Label titulo = new Label("Módulo de " + modulo);
        titulo.getStyleClass().add("seccion-titulo");
        Label detalle = new Label("Este módulo se desarrolla en " + cuando + ".");
        VBox caja = new VBox(8, titulo, detalle);
        caja.setAlignment(javafx.geometry.Pos.CENTER);
        contenido.getChildren().setAll(caja);
    }

    @FXML private void onPacientes() { abrir(Modulo.PACIENTES, "Pacientes.fxml", null); }
    @FXML private void onCitas() { abrir(Modulo.CITAS, "Citas.fxml", null); }
    @FXML private void onTriaje() { abrir(Modulo.TRIAJE, "Triaje.fxml", null); }
    @FXML private void onConsulta() { abrir(Modulo.CONSULTA, "Consulta.fxml", null); }
    @FXML private void onHistorial() { abrir(Modulo.CONSULTA, "Historial.fxml", null); }
    @FXML private void onUsuarios() { abrir(Modulo.USUARIOS, "Usuarios.fxml", null); }
    @FXML private void onAuditoria() { abrir(Modulo.AUDITORIA, "Auditoria.fxml", null); }
    @FXML private void onReportes() { abrir(Modulo.REPORTES, null, "una etapa opcional, si alcanza el tiempo"); }

    @FXML
    private void onInicio() {
        contenido.getChildren().setAll(inicio);
    }

    @FXML
    private void onCambiarClave() {
        Stage stage = (Stage) contenido.getScene().getWindow();
        if (CambiarClaveController.mostrar(stage, false)) {
            Alertas.info("Su contraseña se actualizó correctamente.");
        }
    }

    @FXML
    private void onCerrarSesion() {
        Usuario u = Sesion.getUsuario();
        Auditor.registrar(u.getIdUsuario(), "LOGOUT", "Usuario", u.getIdUsuario(), null);
        Sesion.cerrar();
        try {
            Stage stage = (Stage) contenido.getScene().getWindow();
            Navegador.irA(stage, "Login.fxml", "MediHistoria - Iniciar sesión", 380, 360);
            stage.setResizable(false);
        } catch (IOException e) {
            e.printStackTrace();
            Alertas.error("No se pudo volver a la pantalla de inicio de sesión.");
        }
    }

    @FXML
    private void onSalir() {
        Platform.exit();
    }
}
