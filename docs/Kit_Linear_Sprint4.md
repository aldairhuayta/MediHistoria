# Kit Linear — Sprint 4 (consulta SOAP, historial y auditoría)

Antes de planificar, hagan la **retrospectiva del Sprint 3** y conviertan sus acciones de mejora en tareas de este sprint.
Si HU-08 quedó marcada como "≥ 13", ya debe estar dividida en **HU-08a** (guardar borrador) y **HU-08b** (cerrar de forma inmutable); este sprint las cubre a ambas.

## Paso · Planificar el Sprint 4

Nombre del ciclo (pegar):
```
Sprint 4 – El médico registra y cierra la nota de consulta, consulta el historial del paciente y el administrador revisa la auditoría
```
Descripción del ciclo (pegar):
```
Objetivo: Que el médico redacte la nota SOAP de sus citas (borrador y cierre), que una nota cerrada
no pueda modificarse, que se consulte el historial clínico del paciente y que el administrador pueda
revisar la bitácora de auditoría.

Se verifica en la revisión del sprint si: (1) la nota se guarda como borrador y se recupera,
(2) al cerrarla la cita queda Atendida y la nota no se puede modificar ni desde la base de datos,
(3) el historial muestra las consultas cerradas del paciente, (4) el enfermero solo puede leer notas,
(5) los datos clínicos se ven cifrados en la base y (6) solo el administrador accede a la auditoría.
```
Comprometer **HU-08 (08a y 08b)**, **HU-09** y **HU-10**, más lo pendiente de sprints anteriores. **HU-11 (reportes)** queda opcional, solo si sobra tiempo.

> **Evidencia E4 (Sprint 4):** captura del Sprint 4 con objetivo, historias, estimaciones y responsables.

## Tareas del Sprint 4 (sub-issues, etiqueta `tarea-técnica`, sin puntos)

| # | Tarea (título) | Historia | Propuesta |
|---|---|---|---|
| S4-1 | Permisos de Consulta, modelos Consulta y RegistroAuditoria | HU-08, HU-10 | Huayta |
| S4-2 | Script SQL 05: disparadores de consulta inmutable y auditoría de solo-agregar | HU-08a/b, HU-10 | Coro |
| S4-3 | Acceso a datos de consulta cifrada (borrador y cierre en transacción) | HU-08a/b | Vega |
| S4-4 | Pantalla de consulta SOAP | HU-08a/b | Ojeda |
| S4-5 | Pantalla de historial clínico | HU-09 | Huayta |
| S4-6 | Consulta de auditoría (DAO y pantalla) y empaquetado `.jar` | HU-10 | Vega |
| S4-7 | Pruebas del Sprint 4 (CP-51 a CP-72) y documentación | HU-08–10 | Coro |

Orden de integración y archivos: ver `docs/FLUJO_DE_TRABAJO.md` ("Orden de integración del Sprint 4").

## Evidencias de este sprint
Al cerrarlo: **E5** (una tarea en Done con su PR `Fixes MHI-n`), **E6** (gráfico del ciclo y Project update) y **E7** (retrospectiva). Con el cierre de este sprint ya deben tener al menos 3 historias cerradas desde un PR y **E8** (resumen final del proyecto en Linear).

## Revisión del sprint (qué mostrar a Huayta y al docente)
1. Como médico: guardar un borrador, volver a abrirlo y cerrarlo; la cita pasa a Atendida.
2. En SSMS intentar modificar la consulta cerrada: la base lo rechaza. Mostrar los campos cifrados.
3. Historial de un paciente con su nota y triaje.
4. Como enfermero: solo lectura. Como administrador: auditoría con filtros.
5. Mostrar el `.jar` generado funcionando.
