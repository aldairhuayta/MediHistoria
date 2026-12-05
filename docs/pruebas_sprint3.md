# Casos de prueba — Sprint 3 (citas, triaje y agenda)

Requisitos: scripts 01, 02, 03 y **04** ejecutados, al menos 2 pacientes registrados y los usuarios de prueba con su contraseña ya cambiada.
Usar fechas **futuras** (las citas no se pueden programar en el pasado) y franjas de 30 minutos entre 08:00 y 17:30.

| ID | Procedimiento | Resultado esperado | Resultado obtenido | ¿Pasó? |
|---|---|---|---|---|
| CP-31 | Recepcionista: Citas → buscar paciente, elegir médico, fecha futura, hora 09:00, Programar | "Cita programada correctamente." y aparece en la agenda de ese día | | |
| CP-32 | Programar otra cita con el **mismo médico** a la misma fecha y hora | "El médico ya tiene una cita activa en ese horario." y no se guarda | | |
| CP-33 | Programar otra cita al **mismo paciente** a la misma fecha y hora con otro médico | "El paciente ya tiene una cita activa en ese horario." | | |
| CP-34 | Intentar fecha pasada, hora vacía, fecha vacía o fecha inexistente (31/02/2027) | Cada caso muestra su mensaje y no guarda | | |
| CP-35 | Elegir una hora fuera de la lista (la lista solo ofrece 08:00–17:30 cada 30 min) | No es posible elegir horas fuera de la franja | | |
| CP-36 | Seleccionar una cita programada, cambiar la hora y pulsar Reprogramar → confirmar | "Cita reprogramada correctamente."; la cita anterior aparece como Cancelada y la nueva como Programada | | |
| CP-37 | Reprogramar a un horario ya ocupado por otra cita del mismo médico | Mensaje de horario ocupado; la cita original **sigue Programada** (no se pierde) | | |
| CP-38 | Seleccionar una cita programada y Cancelar con motivo | La cita queda Cancelada y el horario vuelve a quedar libre para otra cita | | |
| CP-39 | Seleccionar una cita ya Cancelada | Los botones Reprogramar y Cancelar quedan deshabilitados | | |
| CP-40 | Enfermero: Triaje → elegir una cita del día → ingresar 68.5 kg, 165 cm, 120/80, 72 lpm, 36.5 °C → Guardar | "Triaje guardado correctamente." y en la lista la columna Triaje dice "Sí" | | |
| CP-41 | Probar valores inválidos: peso 0 o 500, talla 10, presión 80/120 o "120-80", frecuencia 5, temperatura 50, campos vacíos | Cada caso muestra su mensaje indicando el formato y no guarda | | |
| CP-42 | Seleccionar una cita que ya tiene triaje, corregir el peso y Guardar | Se actualiza (no se crea un segundo triaje) | | |
| CP-43 | Recepcionista: intentar reprogramar una cita que ya tiene triaje | Mensaje indicando que no se puede reprogramar; la cita no cambia | | |
| CP-44 | Médico: entrar a Citas | Ve **solo sus citas**; el filtro de médico está bloqueado; no aparece el panel de programación | | |
| CP-45 | Médico: seleccionar una cita → "Abrir ficha del paciente" | Muestra datos del paciente, la cita y el triaje (o "aún no registrado") | | |
| CP-46 | Médico: entrar a Triaje | Ve el triaje de sus citas pero el formulario está en solo lectura y "Guardar" deshabilitado | | |
| CP-47 | Enfermero: entrar a Citas | Ve la agenda (todos los médicos o filtrada), sin panel de programación | | |
| CP-48 | Administrador y Recepcionista: revisar el menú | Admin no ve Citas ni Triaje; Recepcionista ve Citas pero **no** Triaje | | |
| CP-49 | En SSMS: `SELECT TOP 15 accion, entidad, idEntidad, detalle FROM Auditoria ORDER BY idAuditoria DESC;` | Aparecen `CITA_PROGRAMADA`, `CITA_REPROGRAMADA` (con "origen N"), `CITA_CANCELADA`, `TRIAJE_REGISTRADO`, `TRIAJE_ACTUALIZADO`, `FICHA_ABIERTA`, sin datos personales | | |
| CP-50 | En SSMS: `INSERT` de dos citas activas del mismo médico y hora (o `SELECT name FROM sys.indexes WHERE name LIKE 'UX_Cita%'`) | La base rechaza el duplicado por el índice único; existen `UX_Cita_Medico_Horario` y `UX_Cita_Paciente_Horario` | | |

Nota para la defensa: las reglas de "sin cruces" se aplican **dos veces**: la aplicación avisa con un mensaje claro y la base de datos lo garantiza con índices únicos, de modo que ni dos usuarios a la vez pueden duplicar un horario.
