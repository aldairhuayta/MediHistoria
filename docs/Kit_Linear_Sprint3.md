# Kit Linear — Sprint 3 (citas, triaje y agenda)

Antes de planificar, hagan la **retrospectiva del Sprint 2** y conviertan sus acciones de mejora en tareas de este sprint.

## Paso · Planificar el Sprint 3

Nombre del ciclo (pegar):
```
Sprint 3 – La recepción programa citas sin cruces y el enfermero registra los signos vitales antes de la consulta
```
Descripción del ciclo (pegar):
```
Objetivo: Que la recepción programe, reprograme y cancele citas sin cruces de horario, que el enfermero
registre el triaje antes de la consulta y que el médico vea su agenda y abra la ficha del paciente.

Se verifica en la revisión del sprint si: (1) no se puede crear una cita en un horario ocupado por el
médico ni por el paciente, (2) una cita se reprograma sin perderse si el nuevo horario falla,
(3) el enfermero guarda y corrige el triaje con valores validados, (4) el médico solo ve su propia agenda
y puede abrir la ficha del paciente, y (5) cada acción queda en la auditoría.
```
Comprometer **HU-05**, **HU-06** y **HU-07**, más lo pendiente del Sprint 2 y las acciones de la retrospectiva. Las estimaciones ya las tienen; si cambiaron, anótenlo en un comentario.

> **Evidencia E4 (Sprint 3):** captura del Sprint 3 con objetivo, historias, estimaciones y responsables.

## Tareas del Sprint 3 (sub-issues, etiqueta `tarea-técnica`, sin puntos)

| # | Tarea (título) | Historia | Propuesta |
|---|---|---|---|
| S3-1 | Permisos de Citas y Triaje, modelos Cita/Triaje, franjas horarias y validaciones de signos vitales | HU-05, HU-06 | Huayta |
| S3-2 | Script SQL 04: índices únicos para evitar cruces y columnas de reprogramación | HU-05 | Coro |
| S3-3 | Acceso a datos de citas (programar, reprogramar con transacción, cancelar) y de triaje | HU-05, HU-06 | Vega |
| S3-4 | Pantalla de citas y agenda con ficha del paciente | HU-05, HU-07 | Ojeda |
| S3-5 | Pantalla de triaje | HU-06 | Huayta |
| S3-6 | Pruebas del Sprint 3 (CP-31 a CP-50) y actualización de documentación | HU-05–07 | Coro |

Orden de integración y archivos: ver `docs/FLUJO_DE_TRABAJO.md` ("Orden de integración del Sprint 3").

## Evidencias de este sprint
Al cerrarlo: **E5** (una tarea en Done con su PR `Fixes MHI-n`), **E6** (gráfico del ciclo y Project update) y **E7** (retrospectiva y acciones para el Sprint 4). Recuerden que deben tener al menos 3 historias cerradas desde un PR a lo largo del proyecto.

## Revisión del sprint (qué mostrar a Huayta y al docente)
1. Programar una cita y mostrar que un horario ocupado se rechaza (médico y paciente).
2. Reprogramar una cita y cancelar otra; mostrar que el horario queda libre.
3. Como enfermero, registrar un triaje y mostrar un valor inválido rechazado.
4. Como médico, ver solo su agenda y abrir la ficha con el triaje.
5. En SSMS, mostrar las acciones nuevas en `Auditoria` y los índices `UX_Cita_*`.
