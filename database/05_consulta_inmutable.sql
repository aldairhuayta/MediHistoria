/* =====================================================================
   MediHistoria - Script 05 (Sprint 4): consulta SOAP inmutable y auditoria de solo-agregar
   Ejecutar DESPUES de 01, 02, 03 y 04. Es re-ejecutable.
   - Una consulta Cerrada no se puede modificar ni borrar (ni desde la aplicacion ni a mano).
   - La tabla Auditoria no permite UPDATE ni DELETE.
   ===================================================================== */
USE MediHistoria;
GO

CREATE OR ALTER TRIGGER dbo.TR_Consulta_Inmutable
ON dbo.Consulta
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM deleted WHERE estado = 'Cerrada')
    BEGIN
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        THROW 51000, 'Una consulta cerrada no se puede modificar ni eliminar.', 1;
    END
END;
GO

CREATE OR ALTER TRIGGER dbo.TR_Auditoria_SoloAgregar
ON dbo.Auditoria
AFTER UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW 51001, 'La auditoria solo permite agregar registros.', 1;
END;
GO

/* Agiliza la consulta de auditoria por fecha */
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Auditoria_Fecha' AND object_id = OBJECT_ID('dbo.Auditoria'))
    CREATE INDEX IX_Auditoria_Fecha ON dbo.Auditoria (fechaHora);
GO

SELECT name AS disparador, OBJECT_NAME(parent_id) AS tabla
FROM sys.triggers WHERE name IN ('TR_Consulta_Inmutable', 'TR_Auditoria_SoloAgregar');
GO
