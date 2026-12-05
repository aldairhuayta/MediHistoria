package edu.uni.medihistoria.controlador;

import edu.uni.medihistoria.modelo.Usuario;
import edu.uni.medihistoria.seguridad.AutenticacionServicio;
import edu.uni.medihistoria.seguridad.Sesion;
import edu.uni.medihistoria.util.Navegador;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

public class LoginController {
    /** Mismo mensaje para usuario inexistente, clave incorrecta, cuenta bloqueada o inactiva. */
    private static final String MENSAJE_GENERICO =
            "Usuario o contraseña incorrectos. Si el problema continúa, contacte al administrador.";

    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtClave;
    @FXML private Label lblMensaje;
    @FXML private Button btnIngresar;

    private final AutenticacionServicio autenticacion = new AutenticacionServicio();

    @FXML
    private void onIngresar() {
        String usuario = txtUsuario.getText().trim();
        String clave = txtClave.getText();

        if (usuario.isEmpty() || clave.isEmpty()) {
            lblMensaje.setText("Ingrese usuario y contraseña.");
            return;
        }

        btnIngresar.setDisable(true);
        try {
            Optional<Usuario> resultado = autenticacion.autenticar(usuario, clave);
            if (resultado.isEmpty()) {
                lblMensaje.setText(MENSAJE_GENERICO);
                txtClave.clear();
                return;
            }

            Sesion.iniciar(resultado.get());
            Stage stage = (Stage) txtUsuario.getScene().getWindow();

            if (resultado.get().isDebeCambiarClave()) {
                boolean cambiada = CambiarClaveController.mostrar(stage, true);
                if (!cambiada) {
                    Sesion.cerrar();
                    lblMensaje.setText("Debe cambiar su contraseña inicial para continuar.");
                    txtClave.clear();
                    return;
                }
            }

            Navegador.irA(stage, "Principal.fxml", "MediHistoria", 960, 620);
            stage.setResizable(true);
        } catch (SQLException ex) {
            lblMensaje.setText("No se pudo conectar a la base de datos.");
            ex.printStackTrace(); // el detalle va a la consola, no a la pantalla
        } catch (IOException ex) {
            lblMensaje.setText("No se pudo abrir la pantalla principal.");
            ex.printStackTrace();
        } finally {
            btnIngresar.setDisable(false);
        }
    }
}
