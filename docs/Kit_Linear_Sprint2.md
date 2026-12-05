# Kit Linear — Sprint 2 (pacientes)

Mismo procedimiento del Sprint 1. Antes de planificar este sprint, hagan la **retrospectiva del Sprint 1**
(Pasos 17 a 19 del kit anterior) y conviertan sus acciones de mejora en tareas de este sprint.

## Paso 13 · Planificar el Sprint 2

Nombre del ciclo (pegar):
```
Sprint 2 – La recepción registra y encuentra pacientes sin duplicados, con sus datos sensibles protegidos
```
Descripción del ciclo (pegar):
```
Objetivo: Que la recepción pueda registrar pacientes y encontrarlos por DNI o por apellidos sin
crear duplicados, y que los datos sensibles queden protegidos en la base de datos.

Se verifica en la revisión del sprint si: (1) un DNI no se puede registrar dos veces, (2) la búsqueda
por DNI y por apellidos devuelve los pacientes correctos, (3) la recepción puede actualizar los datos
de contacto, (4) el médico puede editar pero no registrar y el enfermero solo puede ver, y (5) en la base
de datos el DNI, el teléfono, la dirección y las alergias se ven cifrados.
```
Comprometer **HU-03** y **HU-04** (y, si quedó pendiente algo del Sprint 1 o una acción de la retrospectiva, comprometerlo también de forma explícita).
Las estimaciones ya las tienen del planning poker; si ahora creen que cambió, discútanlo y anótenlo en un comentario.

> **Evidencia E4 (Sprint 2):** captura del Sprint 2 con el objetivo, las historias, estimaciones y responsables.

## Tareas del Sprint 2 (sub-issues, etiqueta `tarea-técnica`, sin puntos)

| # | Tarea (título) | Historia | Propuesta |
|---|---|---|---|
| S2-1 | Permisos por acción (crear, leer, actualizar), modelo de paciente y validaciones | HU-03 | Huayta |
| S2-2 | Script SQL 03: tabla Paciente con columnas cifradas y huella del DNI | HU-03 | Coro |
| S2-3 | Cifrado AES-GCM de datos sensibles y gestión de claves fuera de GitHub | HU-03 | Vega |
| S2-4 | Acceso a datos de pacientes (insertar, buscar por DNI y apellidos, actualizar) | HU-03, HU-04 | Vega |
| S2-5 | Pantalla de pacientes: búsqueda, registro y edición según el rol | HU-03, HU-04 | Ojeda |
| S2-6 | Pruebas del Sprint 2 (CP-15 a CP-30) y actualización de documentación | HU-03, HU-04 | Coro |

Orden de integración y archivos de cada tarea: ver `docs/FLUJO_DE_TRABAJO.md` ("Orden de integración del Sprint 2").

## Para la historia de 13 puntos o más
Si en el planning poker marcaron HU-08 (nota SOAP) como "≥ 13", la división en **HU-08a** (guardar borrador) y **HU-08b** (cerrar de forma inmutable) se hace antes del Sprint 4; déjenla registrada con un comentario en Linear.

## Evidencias de este sprint
Al cerrarlo: **E5** (una tarea en Done con su pull request `Fixes MHI-n`), **E6** (gráfico del ciclo y Project update) y **E7** (retrospectiva y acciones para el Sprint 3).

## Revisión del sprint (qué mostrar a Huayta y al docente)
1. Registrar un paciente y mostrar que un DNI repetido se rechaza.
2. Buscar por DNI y por apellido.
3. Entrar como médico (puede editar, no registrar) y como enfermero (solo ve).
4. En SSMS: `SELECT dniCifrado, telefonoCifrado, nombres FROM Paciente;` para mostrar que los datos sensibles están cifrados.
