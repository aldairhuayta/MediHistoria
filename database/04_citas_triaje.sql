/* =====================================================================
   MediHistoria - Script 04 (Sprint 3): citas y triaje
   Ejecutar DESPUES de los scripts 01, 02 y 03. Es re-ejecutable.

   Cambios sobre la tabla Cita:
     - idCitaOrigen     : si la cita nacio de una reprogramacion, apunta a la cita original
                          (la original queda 'Cancelada' con motivo 'Reprogramada': se conserva el registro)
     - motivoCancelacion: por que se cancelo
     - fechaRegistro / idRegistradoPor : cuando y quien programo la cita
     - Un paciente no puede tener dos citas activas a la misma hora
       (el medico ya estaba cubierto por UX_Cita_Medico_Horario, del script 01)
   ===================================================================== */

USE MediHistoria;
GO

IF COL_LENGTH('dbo.Cita', 'idCitaOrigen') IS NULL
    ALTER TABLE dbo.Cita ADD idCitaOrigen INT NULL;
GO
IF COL_LENGTH('dbo.Cita', 'motivoCancelacion') IS NULL
    ALTER TABLE dbo.Cita ADD motivoCancelacion NVARCHAR(100) NULL;
GO
IF COL_LENGTH('dbo.Cita', 'fechaRegistro') IS NULL
    ALTER TABLE dbo.Cita ADD fechaRegistro DATETIME NOT NULL CONSTRAINT DF_Cita_FechaRegistro DEFAULT GETDATE();
GO
IF COL_LENGTH('dbo.Cita', 'idRegistradoPor') IS NULL
    ALTER TABLE dbo.Cita ADD idRegistradoPor INT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_Cita_Origen')
    ALTER TABLE dbo.Cita ADD CONSTRAINT FK_Cita_Origen
        FOREIGN KEY (idCitaOrigen) REFERENCES dbo.Cita(idCita);
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_Cita_RegistradoPor')
    ALTER TABLE dbo.Cita ADD CONSTRAINT FK_Cita_RegistradoPor
        FOREIGN KEY (idRegistradoPor) REFERENCES dbo.Usuario(idUsuario);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE name = 'UX_Cita_Paciente_Horario' AND object_id = OBJECT_ID('dbo.Cita'))
    CREATE UNIQUE INDEX UX_Cita_Paciente_Horario
        ON dbo.Cita (idPaciente, fechaHora) WHERE estado <> 'Cancelada';
GO

/* Verificacion */
SELECT c.name AS columna, t.name AS tipo, c.is_nullable
FROM sys.columns c JOIN sys.types t ON t.user_type_id = c.user_type_id
WHERE c.object_id = OBJECT_ID('dbo.Cita')
ORDER BY c.column_id;
GO
