# Casos de prueba — Sprint 4 (consulta SOAP, historial y auditoría)

Requisitos: scripts 01 a **05** ejecutados; pacientes, citas futuras o del día con médico y, si se desea, triaje (Sprint 3).
Para atender una cita hoy, programarla en una franja posterior a la hora actual.

| ID | Procedimiento | Resultado esperado | Resultado obtenido | ¿Pasó? |
|---|---|---|---|---|
| CP-51 | Médico: Consulta → elegir una cita programada propia → escribir solo Subjetivo → Guardar borrador | "Borrador guardado correctamente."; estado "Nota en BORRADOR" | | |
| CP-52 | Cerrar la sesión, volver a entrar como el mismo médico, abrir la misma cita | Los campos guardados reaparecen | | |
| CP-53 | Intentar "Cerrar consulta" con algún campo vacío | Mensaje indicando qué campo falta; no se cierra | | |
| CP-54 | Completar los 4 campos → Cerrar consulta → confirmar | "Consulta cerrada…"; la cita pasa a **Atendida**; campos de solo lectura y botones deshabilitados | | |
| CP-55 | Reabrir la cita cerrada | Muestra la nota completa en solo lectura; "Nota CERRADA el …" | | |
| CP-56 | En SSMS: `UPDATE Consulta SET subjetivo='x' WHERE estado='Cerrada';` | Error "Una consulta cerrada no se puede modificar ni eliminar." y no cambia nada | | |
| CP-57 | En SSMS: `DELETE FROM Consulta WHERE estado='Cerrada';` | Mismo error; la fila sigue existiendo | | |
| CP-58 | En SSMS: `SELECT subjetivo, objetivo, analisis, plan FROM Consulta;` | Los cuatro campos son texto ilegible (Base64) | | |
| CP-59 | Escribir más de 2000 caracteres en un campo | Mensaje de máximo 2000 caracteres; no guarda | | |
| CP-60 | Recepcionista: intentar cancelar o reprogramar una cita que ya tiene borrador o consulta | Mensaje de que ya tiene una consulta iniciada; la cita no cambia | | |
| CP-61 | Médico: ver la lista de citas de un día | Solo aparecen **sus** citas | | |
| CP-62 | Enfermero: Consulta → abrir una cita con nota | Ve la nota pero sin poder editar (botones deshabilitados) | | |
| CP-63 | Historial: buscar un paciente con consultas cerradas | Lista sus consultas, la más reciente primero, con alergias en el encabezado | | |
| CP-64 | Historial: seleccionar una consulta | Muestra S, O, A, P y el triaje de esa cita | | |
| CP-65 | Historial: paciente sin consultas cerradas | "Este paciente aún no tiene consultas cerradas." | | |
| CP-66 | Administrador: menú | Ve Usuarios y Auditoría; **no** ve Gestión clínica (Consulta ni Historial) | | |
| CP-67 | Administrador: Auditoría → filtrar por fechas y por una acción (ej. `CONSULTA_CERRADA`) | Solo aparecen esos eventos, del más reciente al más antiguo | | |
| CP-68 | Auditoría: poner fecha inicial posterior a la final | Mensaje de rango inválido | | |
| CP-69 | Médico o Enfermero o Recepcionista: revisar el menú | No existe la opción Auditoría | | |
| CP-70 | En SSMS: `UPDATE Auditoria SET detalle='x' WHERE idAuditoria=1;` y también un `DELETE` | Error "La auditoria solo permite agregar registros." | | |
| CP-71 | Revisar `Auditoria` tras las pruebas | Aparecen `CONSULTA_BORRADOR`, `CONSULTA_CERRADA`, `CONSULTA_VISTA`, `HISTORIAL_CONSULTADO`, `AUDITORIA_CONSULTADA`, sin texto clínico en `detalle` | | |
| CP-72 | Generar el ejecutable: `mvn clean package` y luego `java -jar target/medihistoria.jar` (con `config/db.properties` junto al .jar o en la carpeta de ejecución) | La aplicación abre y permite iniciar sesión | | |

Nota para la defensa: "cerrada = inmutable" se garantiza en **dos niveles**: la aplicación no ofrece editar y el SQL solo actualiza notas en borrador; además un disparador (trigger) de la base de datos rechaza cualquier cambio a una consulta cerrada, incluso hecho a mano en SSMS. Lo mismo con la auditoría: solo se agregan filas.
