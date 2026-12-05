# Guía del código del Sprint 1

Para entender qué hace cada parte antes de explicarla o responder preguntas.

## Idea general
```
Pantalla (.fxml)  ->  Controlador  ->  Servicio de seguridad  ->  DAO  ->  SQL Server
   (Vista)         (recibe clics)     (reglas)                 (único con SQL)
```
El **modelo** (`Usuario`, `Rol`, `Modulo`) son los datos y reglas; no sabe nada de pantallas ni de SQL.

## Qué hace cada archivo

| Archivo | Para qué sirve |
|---|---|
| `modelo/Rol.java` | Los 4 roles y qué módulos puede abrir cada uno (matriz de permisos) |
| `modelo/Modulo.java` | Lista de módulos del sistema |
| `modelo/Usuario.java` | Datos de un usuario (nunca guarda la contraseña) |
| `datos/ConexionBD.java` | Se conecta a SQL Server leyendo `config/db.properties` |
| `datos/UsuarioDAO.java` | Todas las consultas de la tabla Usuario, con `PreparedStatement` |
| `datos/AuditoriaDAO.java` | Guarda eventos en la tabla Auditoria |
| `datos/Credencial.java` | Paquete interno: usuario + hash + sal + intentos fallidos |
| `seguridad/PasswordUtil.java` | Convierte contraseñas en hash con sal; valida la política; genera claves temporales |
| `seguridad/AutenticacionServicio.java` | Reglas del login: verifica, cuenta intentos, bloquea, cambia la contraseña |
| `seguridad/Sesion.java` | Guarda quién inició sesión y comprueba permisos |
| `seguridad/Auditor.java` | Atajo para registrar eventos de auditoría |
| `util/Validador.java` | Valida el formato del usuario y los textos |
| `util/Navegador.java` | Carga pantallas y cambia de escena en la misma ventana |
| `util/Alertas.java` | Ventanas de mensaje (info, error, confirmar, clave temporal) |
| `controlador/LoginController.java` | Lógica de la pantalla de Login |
| `controlador/PrincipalController.java` | Menú según el rol y apertura de módulos |
| `controlador/CambiarClaveController.java` | Ventana de cambio de contraseña |
| `controlador/UsuarioController.java` | Pantalla de gestión de usuarios (solo administrador) |
| `Launcher.java` / `MainApp.java` | Arranque de la aplicación JavaFX |

## Conceptos que conviene saber explicar

- **MVC:** separar lo que se ve (vista), lo que se decide (controlador) y los datos (modelo). Cambiar una pantalla no obliga a tocar el resto.
- **DAO:** una clase por tabla que concentra el SQL. Los controladores nunca escriben consultas.
- **PreparedStatement:** envía los datos separados de la instrucción SQL, para que nadie pueda inyectar órdenes maliciosas en un campo (inyección SQL).
- **Hash con sal:** la contraseña no se guarda. Se guarda el resultado de una operación de un solo sentido (PBKDF2) mezclada con un valor aleatorio propio de cada usuario (la sal). Dos usuarios con la misma contraseña tienen hashes distintos.
- **RBAC:** cada rol solo ve y usa lo que necesita. Se comprueba al mostrar el menú **y** otra vez al abrir el módulo.
- **Mensaje genérico:** el login responde igual si falla el usuario o la contraseña, para no dar pistas.
- **Bloqueo por intentos:** al 5.º intento fallido la cuenta se bloquea; el administrador la desbloquea.
- **Auditoría:** cada evento importante (ingresos, fallos, altas, cambios) queda con quién, qué y cuándo.

## Preguntas que pueden hacerles
- *¿Dónde se guardan las contraseñas?* No se guardan; solo el hash PBKDF2 y su sal en la tabla Usuario.
- *¿Qué pasa si SQL Server está apagado?* El usuario ve un mensaje genérico; el detalle va a la consola.
- *¿Cómo evitan que un recepcionista abra Usuarios?* El menú no se la muestra y, además, `Sesion.exigirAcceso` lo bloquea y lo registra en la auditoría.
- *¿Por qué no se sube `db.properties`?* Porque tiene la contraseña de la base de datos de cada integrante.

---

# Sprint 2 — Pacientes

## Archivos nuevos o modificados

| Archivo | Para qué sirve |
|---|---|
| `modelo/Accion.java` | CREAR, LEER, ACTUALIZAR: permisos más finos que "puede abrir el módulo" |
| `modelo/Rol.java` (modificado) | Nuevo método `puede(módulo, acción)`: Recepcionista crea/lee/actualiza pacientes, Médico lee y actualiza, Enfermero solo lee |
| `modelo/Paciente.java` | Datos del paciente; calcula la edad y oculta parte del DNI en listados |
| `seguridad/Sesion.java` (modificado) | `exigirAccion`: bloquea y audita las acciones no permitidas |
| `seguridad/ConfiguracionSeguridad.java` | Lee (o genera la primera vez) las claves de `config/seguridad.properties` |
| `seguridad/CifradoUtil.java` | Cifra y descifra con AES-256-GCM y calcula la huella HMAC del DNI |
| `datos/PacienteDAO.java` | Todo el SQL de Paciente; cifra al guardar y descifra al leer |
| `util/Validador.java` (modificado) | Valida DNI (8 dígitos), teléfono y fecha de nacimiento |
| `controlador/PacienteController.java` | Pantalla de pacientes: buscar, registrar, editar, según el rol |
| `Pacientes.fxml` | La pantalla de pacientes |
| `database/03_pacientes_cifrados.sql` | Recrea la tabla Paciente con columnas cifradas |

## Conceptos nuevos que conviene saber explicar

- **Cifrado AES-GCM:** convierte un texto en otro ilegible usando una clave. Si alguien copia la base de datos, ve texto sin sentido. GCM además detecta si el dato fue alterado.
- **Por qué no se cifra todo:** nombres y apellidos quedan en claro para poder buscar por apellido. El DNI, teléfono, dirección y alergias van cifrados.
- **El problema del DNI cifrado:** un dato cifrado cambia cada vez (por el valor aleatorio IV), así que no sirve para buscar ni para evitar duplicados. Solución: se guarda también una **huella** (HMAC) del DNI, que siempre es igual para el mismo DNI y de la que no se puede recuperar el número. La búsqueda y el `UNIQUE` usan esa huella.
- **Clave de cifrado fuera de GitHub:** va en `config/seguridad.properties`, como la contraseña de la base de datos.
- **La auditoría no guarda datos personales:** registra quién consultó o modificó qué registro (por su número), no el nombre ni el DNI.
- **Búsqueda segura:** los caracteres `%`, `_` y `[` que escriba el usuario se neutralizan para que no actúen como comodines.

## Preguntas que pueden hacerles
- *¿Qué pasa si se pierde el archivo de claves?* Los datos cifrados ya no se pueden leer; por eso se guarda una copia y se entrega junto al backup.
- *¿Por qué el médico no puede registrar pacientes?* Porque la matriz de permisos del documento asigna esa función a la recepción; el médico solo lee y actualiza.
- *¿Se puede buscar por teléfono?* No: está cifrado. Se busca por DNI exacto o por apellidos y nombres.

---

# Sprint 3 — Citas, triaje y agenda

## Archivos nuevos o modificados

| Archivo | Para qué sirve |
|---|---|
| `modelo/Cita.java`, `modelo/Triaje.java` | Datos de una cita y de un triaje (con textos listos para mostrar). |
| `modelo/ReglaNegocioException.java` | Error "esperado" (ej. horario ocupado) con un mensaje que se muestra tal cual al usuario. |
| `util/Horario.java` | Define las franjas de 30 min (08:00–17:30) y valida que la cita sea en el futuro. |
| `util/Validador.java` | Ahora también valida peso, talla, presión (120/80), frecuencia y temperatura. |
| `util/Formatos.java` | Fechas en formato dd/mm/aaaa en los selectores. |
| `modelo/Rol.java` | Permisos nuevos: Recepcionista gestiona citas; Médico y Enfermero las ven; Enfermero registra triaje; Médico lo ve. |
| `database/04_citas_triaje.sql` | Agrega columnas y los índices únicos que impiden dos citas activas en el mismo horario (médico y paciente). |
| `datos/CitaDAO.java` | Programar, reprogramar (en una transacción), cancelar y listar la agenda. |
| `datos/TriajeDAO.java` | Registrar y corregir el triaje de una cita. |
| `controlador/CitaController.java` + `Citas.fxml` | Pantalla de citas y agenda; el médico solo ve la suya; abrir ficha del paciente. |
| `controlador/TriajeController.java` + `Triaje.fxml` | Pantalla de signos vitales; solo lectura para el médico. |

## Conceptos nuevos que conviene saber explicar

- **Sin cruces, doble defensa:** la aplicación consulta antes y avisa con un mensaje claro; además la base de datos tiene un índice único que lo impide aunque dos personas guarden al mismo tiempo.
- **Reprogramar sin perder la cita:** cancelar la antigua y crear la nueva ocurre en una sola transacción. Si la nueva falla (horario ocupado), se deshace todo y la cita original sigue como estaba.
- **Historial de reprogramación:** la cita nueva guarda de cuál viene (`idCitaOrigen`) y la antigua queda "Cancelada" con motivo "Reprogramada".
- **El médico solo ve su agenda:** el filtro por médico lo fija el sistema según quién inició sesión; no depende de lo que el usuario escoja en pantalla.
- **Auditoría de la ficha:** cada vez que alguien abre la ficha de un paciente queda registrado quién, cuándo y desde qué cita.

## Preguntas que pueden hacerles

- ¿Cómo evitan que dos citas se programen a la misma hora? ¿Qué pasa si dos recepcionistas lo intentan a la vez?
- ¿Qué ocurre con una cita cuando se reprograma? ¿Se pierde su historia?
- ¿Por qué el médico no puede ver las citas de otro médico?
- ¿Por qué no se puede reprogramar una cita que ya tiene triaje?

---

# Sprint 4 — Consulta SOAP, historial y auditoría

## Archivos nuevos o modificados

| Archivo | Para qué sirve |
|---|---|
| `modelo/Consulta.java` | Nota de consulta: Subjetivo, Objetivo, Análisis y Plan, con su estado (Borrador o Cerrada). |
| `modelo/RegistroAuditoria.java` | Una fila de la bitácora, lista para mostrar en tabla. |
| `modelo/Rol.java` | Permisos de Consulta: el Médico redacta y cierra; el Enfermero solo lee. |
| `database/05_consulta_inmutable.sql` | Disparadores: una consulta cerrada no se puede cambiar ni borrar; la auditoría solo admite agregar filas. |
| `datos/ConsultaDAO.java` | Guarda el borrador, cierra la consulta y lista el historial. Cifra los cuatro campos. |
| `datos/AuditoriaDAO.java` | Ahora también lista los eventos con filtros (solo lectura). |
| `datos/CitaDAO.java` | Una cita con consulta iniciada ya no se puede cancelar ni reprogramar. |
| `controlador/ConsultaController.java` + `Consulta.fxml` | Pantalla de la nota SOAP del médico. |
| `controlador/HistorialController.java` + `Historial.fxml` | Consultas cerradas de un paciente, con triaje. |
| `controlador/AuditoriaController.java` + `Auditoria.fxml` | Revisión de la bitácora por fechas y acción (solo el Administrador). |
| `pom.xml` | Genera el ejecutable único `target/medihistoria.jar`. |

## Conceptos nuevos que conviene saber explicar

- **Nota SOAP:** forma estándar de redactar una consulta: lo que cuenta el paciente (S), lo que se observa (O), la evaluación del médico (A) y lo que se indica (P).
- **Borrador y cierre:** el médico puede guardar y seguir editando; al cerrar, la nota queda fija y la cita pasa a Atendida. Es una transacción: si algo falla, no queda a medias.
- **Inmutable en dos niveles:** la aplicación no permite editar y, además, la base de datos rechaza cualquier cambio a una nota cerrada (incluso hecho a mano).
- **Datos clínicos cifrados:** los cuatro campos se guardan ilegibles en la base y solo la aplicación, con su clave, los puede leer.
- **Auditoría de solo-agregar:** nadie puede editar ni borrar la bitácora, ni siquiera por error.
- **Principio de mínimo privilegio:** el enfermero lee pero no escribe notas; el administrador revisa la auditoría pero no ve datos clínicos.

## Preguntas que pueden hacerles

- ¿Cómo garantizan que una nota cerrada no se modifique?
- ¿Qué pasa si falla algo justo al cerrar la consulta?
- ¿Por qué un médico no puede escribir la nota de la cita de otro?
- ¿Quién puede ver la auditoría y por qué no se puede borrar?
