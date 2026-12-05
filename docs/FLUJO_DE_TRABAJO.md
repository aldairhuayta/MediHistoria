# Flujo de trabajo del equipo (Linear + Git)

Cada tarea técnica es una *issue* de Linear con identificador `MHI-n`. El código de esa tarea
viaja en **una rama propia**, se sube con **un pull request (PR)** y lo **revisa otro integrante**.
Al fusionar el PR, Linear pasa la tarea a *Done* automáticamente.

## Paso a paso (ejemplo con la tarea MHI-5)

```bash
git checkout main
git pull
git checkout -b ojeda/mhi-5-login          # Linear sugiere este nombre (copiar desde la issue)

# ... trabajar, probar ...

git add <archivos de SU tarea>             # evitar "git add ." si hay archivos de otros
git commit -m "MHI-5 Agrega pantalla y controlador de Login"
git push -u origin ojeda/mhi-5-login
```

1. En GitHub: **New pull request** hacia `main`. En la descripción escribir `Fixes MHI-5`.
2. Otro integrante revisa (pestaña *Files changed*), comenta si hay algo por corregir y **fusiona** (*Merge*).
3. Volver a Linear: la issue debe estar en **Done** con el enlace al PR.

## Reglas del equipo (coinciden con la definición de terminado)

- Nadie sube directo a `main`: todo entra por pull request.
- Quien abre el PR **no** lo fusiona; lo hace otro integrante.
- Commits chicos, con el identificador al inicio: `MHI-5 Descripción en presente`.
- Antes de empezar a trabajar: `git pull`. Al terminar la sesión: `git push`.
- Nunca subir `config/db.properties` ni contraseñas (está en `.gitignore`).
- Palabras del PR: `Fixes MHI-n` (cierra la tarea), `Part of MHI-n` (la enlaza sin cerrarla).

## Orden de integración del Sprint 1

Algunas clases dependen de otras, por eso los PR se fusionan en este orden para que `main` siempre compile:

| Orden | Tarea | Contenido |
|---|---|---|
| 1 | Base del repositorio y modelo | `pom.xml`, `.gitignore`, `README.md`, `config/`, `db-backup/`, `docs/`, `modelo/*` |
| 2 | Scripts SQL | `database/*.sql` |
| 3 | Capa de datos | `datos/*` |
| 4 | Seguridad | `seguridad/*`, `util/Validador.java` |
| 5 | Arranque y navegación | `Launcher`, `MainApp`, `util/Navegador`, `util/Alertas`, `estilos.css` |
| 6 | Cambio de contraseña | `CambiarClave.fxml`, `CambiarClaveController` |
| 7 | Login | `Login.fxml`, `LoginController` |
| 8 | Pantalla principal con menú por rol | `Principal.fxml`, `PrincipalController` |
| 9 | Gestión de usuarios | `Usuarios.fxml`, `UsuarioController` |
| 10 | Pruebas del Sprint 1 | resultados en `docs/pruebas_sprint1.md` |

## Orden de integración del Sprint 2

| Orden | Tarea | Archivos |
|---|---|---|
| 1 | Permisos por acción y modelo de paciente | `modelo/Accion.java`, `modelo/Rol.java`, `modelo/Paciente.java`, `seguridad/Sesion.java`, `util/Validador.java` |
| 2 | Script SQL de pacientes cifrados | `database/03_pacientes_cifrados.sql` |
| 3 | Cifrado de datos sensibles | `seguridad/ConfiguracionSeguridad.java`, `seguridad/CifradoUtil.java`, `config/seguridad.properties.example`, `.gitignore` |
| 4 | Acceso a datos de pacientes | `datos/PacienteDAO.java` |
| 5 | Pantalla de pacientes | `Pacientes.fxml`, `controlador/PacienteController.java`, `controlador/PrincipalController.java` |
| 6 | Pruebas y documentación | `docs/pruebas_sprint2.md`, `README.md`, `docs/GUIA_DEL_CODIGO_SPRINT1.md` |

## Orden de integración del Sprint 3

| Orden | Tarea | Archivos |
|---|---|---|
| 1 | Permisos, modelos, franjas y validaciones | `modelo/Rol.java`, `modelo/Cita.java`, `modelo/Triaje.java`, `modelo/ReglaNegocioException.java`, `util/Horario.java`, `util/Validador.java` |
| 2 | Script SQL de citas y triaje | `database/04_citas_triaje.sql` |
| 3 | Acceso a datos | `datos/CitaDAO.java`, `datos/TriajeDAO.java`, `datos/UsuarioDAO.java`, `datos/PacienteDAO.java` |
| 4 | Utilidades de pantalla | `util/Formatos.java`, `util/Alertas.java` |
| 5 | Pantalla de citas y agenda | `Citas.fxml`, `controlador/CitaController.java` |
| 6 | Pantalla de triaje | `Triaje.fxml`, `controlador/TriajeController.java`, `controlador/PrincipalController.java` |
| 7 | Pruebas y documentación | `docs/pruebas_sprint3.md`, `README.md`, `docs/GUIA_DEL_CODIGO_SPRINT1.md` |

## Orden de integración del Sprint 4

| Orden | Tarea | Archivos |
|---|---|---|
| 1 | Permisos y modelos | `modelo/Rol.java`, `modelo/Consulta.java`, `modelo/RegistroAuditoria.java` |
| 2 | Script SQL de inmutabilidad | `database/05_consulta_inmutable.sql` |
| 3 | Acceso a datos | `datos/ConsultaDAO.java`, `datos/AuditoriaDAO.java`, `datos/CitaDAO.java` |
| 4 | Pantalla de consulta SOAP | `Consulta.fxml`, `controlador/ConsultaController.java` |
| 5 | Pantalla de historial | `Historial.fxml`, `controlador/HistorialController.java` |
| 6 | Pantalla de auditoría y menú | `Auditoria.fxml`, `controlador/AuditoriaController.java`, `Principal.fxml`, `controlador/PrincipalController.java` |
| 7 | Ejecutable y documentación | `pom.xml`, `docs/pruebas_sprint4.md`, `README.md`, `docs/GUIA_DEL_CODIGO_SPRINT1.md` |
