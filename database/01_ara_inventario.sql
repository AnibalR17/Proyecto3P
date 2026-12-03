/*
 ARA - Inventario y reservas. SQL Server 2016 SP1 o posterior / SSMS.
 Fuente: "ARA · Base de datos del sistema de inventario y reservas", 29/11/2026.
 Abrir este archivo en SSMS, conectar a la instancia y ejecutar completo (F5).
 No requiere activar el modo SQLCMD. Se puede repetir sin borrar datos.
 La base de datos se crea en la instancia a la que esté conectada esta ventana.

 Adaptaciones: IDENTITY, CHECK en vez de ENUM, NVARCHAR, DATETIME2,
 JSON en NVARCHAR(MAX), SESSION_CONTEXT, triggers por conjuntos y BACKUP DATABASE.
 Las fechas se guardan en hora local del servidor, igual que en el documento.
 Los intervalos son [inicio, fin): dos reservas contiguas no se traslapan.
 Los permisos LECTOR / EDITOR / ADMIN los controla la aplicación.
 PDF, QR, correo y reasignación por avería corresponden a la aplicación.

 Al tomar CADA conexión del pool (también al reutilizarla):
 EXEC sys.sp_set_session_context @key=N'usuario_id', @value=1;
 EXEC sys.sp_set_session_context @key=N'ip', @value=N'127.0.0.1';
 Al devolverla al pool, limpiar ambas claves con @value=NULL.

 Los triggers de auditoría excluyen password_hash y cubren todas las tablas
 de negocio, incluidos consecutivos, alertas, detalles y asignaciones.
 No se audita la propia bitácora. SELECT y LOGIN los registra la aplicación.
*/
USE [master];
GO
IF DB_ID(N'ara_inventario') IS NULL
    EXEC(N'CREATE DATABASE [ara_inventario] COLLATE Latin1_General_100_CI_AI;');
GO
USE [ara_inventario];
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET NOCOUNT ON;
SET XACT_ABORT ON;
GO
IF (SELECT CONVERT(int, value_in_use) FROM sys.configurations WHERE name = N'nested triggers') <> 1
    THROW 51000, N'ARA necesita nested triggers habilitado para las cascadas. Consulte al administrador de SQL Server.', 1;
GO

-- 1. Tablas, integridad referencial e índices.
IF OBJECT_ID(N'dbo.usuario', N'U') IS NULL
CREATE TABLE dbo.usuario (
    id int IDENTITY(1,1) CONSTRAINT PK_usuario PRIMARY KEY,
    nombre nvarchar(100) NOT NULL,
    email nvarchar(150) NOT NULL CONSTRAINT UQ_usuario_email UNIQUE,
    password_hash nvarchar(255) NOT NULL,
    rol varchar(10) NOT NULL CONSTRAINT DF_usuario_rol DEFAULT 'LECTOR',
    activo bit NOT NULL CONSTRAINT DF_usuario_activo DEFAULT 1,
    creado_en datetime2(3) NOT NULL CONSTRAINT DF_usuario_creado DEFAULT SYSDATETIME(),
    CONSTRAINT CK_usuario_rol CHECK (rol IN ('LECTOR','EDITOR','ADMIN'))
);

IF OBJECT_ID(N'dbo.ubicacion', N'U') IS NULL
CREATE TABLE dbo.ubicacion (
    id int IDENTITY(1,1) CONSTRAINT PK_ubicacion PRIMARY KEY,
    nombre nvarchar(100) NOT NULL CONSTRAINT UQ_ubicacion_nombre UNIQUE,
    activo bit NOT NULL CONSTRAINT DF_ubicacion_activo DEFAULT 1
);

IF OBJECT_ID(N'dbo.categoria_equipo', N'U') IS NULL
CREATE TABLE dbo.categoria_equipo (
    id int IDENTITY(1,1) CONSTRAINT PK_categoria_equipo PRIMARY KEY,
    nombre nvarchar(100) NOT NULL CONSTRAINT UQ_categoria_nombre UNIQUE,
    prefijo varchar(10) NOT NULL CONSTRAINT UQ_categoria_prefijo UNIQUE,
    tipo varchar(25) NOT NULL CONSTRAINT DF_categoria_tipo DEFAULT 'EQUIPO',
    ultimo_numero int NOT NULL CONSTRAINT DF_categoria_numero DEFAULT 0,
    activo bit NOT NULL CONSTRAINT DF_categoria_activo DEFAULT 1,
    CONSTRAINT CK_categoria_tipo CHECK (tipo IN ('EQUIPO','MATERIAL_PUBLICITARIO')),
    CONSTRAINT CK_categoria_numero CHECK (ultimo_numero >= 0),
    CONSTRAINT CK_categoria_prefijo CHECK (LEN(LTRIM(RTRIM(prefijo))) > 0)
);

IF OBJECT_ID(N'dbo.equipo_unidad', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.equipo_unidad (
        id int IDENTITY(1,1) CONSTRAINT PK_equipo_unidad PRIMARY KEY,
        categoria_id int NOT NULL,
        codigo varchar(30) NULL, -- El trigger lo completa dentro de la misma transacción.
        marca nvarchar(80) NULL,
        modelo nvarchar(80) NULL,
        estado varchar(15) NOT NULL CONSTRAINT DF_unidad_estado DEFAULT 'DISPONIBLE',
        ubicacion_id int NULL,
        detalles nvarchar(max) NULL,
        creado_en datetime2(3) NOT NULL CONSTRAINT DF_unidad_creado DEFAULT SYSDATETIME(),
        creado_por int NULL,
        modificado_en datetime2(3) NULL,
        modificado_por int NULL,
        CONSTRAINT CK_unidad_estado CHECK (estado IN ('DISPONIBLE','NO_DISPONIBLE')),
        CONSTRAINT FK_unidad_categoria FOREIGN KEY (categoria_id) REFERENCES dbo.categoria_equipo(id),
        CONSTRAINT FK_unidad_ubicacion FOREIGN KEY (ubicacion_id) REFERENCES dbo.ubicacion(id),
        CONSTRAINT FK_unidad_creador FOREIGN KEY (creado_por) REFERENCES dbo.usuario(id),
        CONSTRAINT FK_unidad_editor FOREIGN KEY (modificado_por) REFERENCES dbo.usuario(id)
    );
    -- SQL Server permite solo un NULL en un UNIQUE ordinario; el filtro permite altas múltiples.
    CREATE UNIQUE INDEX UQ_unidad_codigo ON dbo.equipo_unidad(codigo) WHERE codigo IS NOT NULL;
    CREATE INDEX IX_unidad_categoria_estado ON dbo.equipo_unidad(categoria_id, estado, id);
END;

IF OBJECT_ID(N'dbo.tecnico', N'U') IS NULL
CREATE TABLE dbo.tecnico (
    id int IDENTITY(1,1) CONSTRAINT PK_tecnico PRIMARY KEY,
    nombre nvarchar(100) NOT NULL,
    telefono nvarchar(30) NULL,
    email nvarchar(150) NULL,
    activo bit NOT NULL CONSTRAINT DF_tecnico_activo DEFAULT 1
);

IF OBJECT_ID(N'dbo.evento', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.evento (
        id int IDENTITY(1,1) CONSTRAINT PK_evento PRIMARY KEY,
        nombre nvarchar(150) NOT NULL,
        descripcion nvarchar(max) NULL,
        responsable nvarchar(100) NOT NULL,
        area_solicitante nvarchar(100) NOT NULL,
        solicitante nvarchar(100) NOT NULL,
        lugar nvarchar(150) NOT NULL,
        fecha_inicio datetime2(3) NOT NULL,
        fecha_fin datetime2(3) NOT NULL,
        margen_antes_min int NOT NULL CONSTRAINT DF_evento_antes DEFAULT 0,
        margen_despues_min int NOT NULL CONSTRAINT DF_evento_despues DEFAULT 0,
        estado varchar(12) NOT NULL CONSTRAINT DF_evento_estado DEFAULT 'PENDIENTE',
        creado_en datetime2(3) NOT NULL CONSTRAINT DF_evento_creado DEFAULT SYSDATETIME(),
        creado_por int NULL,
        modificado_en datetime2(3) NULL,
        modificado_por int NULL,
        CONSTRAINT CK_evento_fechas CHECK (fecha_fin > fecha_inicio),
        CONSTRAINT CK_evento_margenes CHECK (margen_antes_min >= 0 AND margen_despues_min >= 0),
        CONSTRAINT CK_evento_estado CHECK (estado IN ('PENDIENTE','CONFIRMADO','FINALIZADO','CANCELADO')),
        CONSTRAINT FK_evento_creador FOREIGN KEY (creado_por) REFERENCES dbo.usuario(id),
        CONSTRAINT FK_evento_editor FOREIGN KEY (modificado_por) REFERENCES dbo.usuario(id)
    );
    CREATE INDEX IX_evento_fechas ON dbo.evento(fecha_inicio, fecha_fin, estado);
END;

IF OBJECT_ID(N'dbo.evento_tecnico', N'U') IS NULL
CREATE TABLE dbo.evento_tecnico (
    evento_id int NOT NULL,
    tecnico_id int NOT NULL,
    CONSTRAINT PK_evento_tecnico PRIMARY KEY (evento_id, tecnico_id),
    CONSTRAINT FK_evento_tecnico_evento FOREIGN KEY (evento_id) REFERENCES dbo.evento(id),
    CONSTRAINT FK_evento_tecnico_tecnico FOREIGN KEY (tecnico_id) REFERENCES dbo.tecnico(id)
);

IF OBJECT_ID(N'dbo.reserva', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.reserva (
        id int IDENTITY(1,1) CONSTRAINT PK_reserva PRIMARY KEY,
        numero_solicitud varchar(30) NULL,
        evento_id int NOT NULL,
        estado varchar(12) NOT NULL CONSTRAINT DF_reserva_estado DEFAULT 'PENDIENTE',
        fecha_creacion datetime2(3) NOT NULL CONSTRAINT DF_reserva_creacion DEFAULT SYSDATETIME(),
        fecha_aprobacion datetime2(3) NULL,
        creado_por int NOT NULL,
        aprobado_por int NULL,
        observaciones nvarchar(max) NULL,
        modificado_en datetime2(3) NULL,
        CONSTRAINT CK_reserva_estado CHECK (estado IN ('PENDIENTE','APROBADA','CANCELADA','FINALIZADA')),
        CONSTRAINT FK_reserva_evento FOREIGN KEY (evento_id) REFERENCES dbo.evento(id),
        CONSTRAINT FK_reserva_creador FOREIGN KEY (creado_por) REFERENCES dbo.usuario(id),
        CONSTRAINT FK_reserva_aprobador FOREIGN KEY (aprobado_por) REFERENCES dbo.usuario(id)
    );
    CREATE UNIQUE INDEX UQ_reserva_numero ON dbo.reserva(numero_solicitud) WHERE numero_solicitud IS NOT NULL;
    CREATE INDEX IX_reserva_evento ON dbo.reserva(evento_id, estado);
END;

IF OBJECT_ID(N'dbo.reserva_detalle', N'U') IS NULL
CREATE TABLE dbo.reserva_detalle (
    id int IDENTITY(1,1) CONSTRAINT PK_reserva_detalle PRIMARY KEY,
    reserva_id int NOT NULL,
    categoria_id int NOT NULL,
    cantidad int NOT NULL,
    CONSTRAINT CK_detalle_cantidad CHECK (cantidad > 0),
    CONSTRAINT UQ_detalle_categoria UNIQUE (reserva_id, categoria_id),
    CONSTRAINT FK_detalle_reserva FOREIGN KEY (reserva_id) REFERENCES dbo.reserva(id),
    CONSTRAINT FK_detalle_categoria FOREIGN KEY (categoria_id) REFERENCES dbo.categoria_equipo(id)
);

IF OBJECT_ID(N'dbo.reserva_unidad', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.reserva_unidad (
        reserva_id int NOT NULL,
        unidad_id int NOT NULL,
        bloqueo_inicio datetime2(3) NOT NULL,
        bloqueo_fin datetime2(3) NOT NULL,
        activa bit NOT NULL CONSTRAINT DF_asignacion_activa DEFAULT 1,
        CONSTRAINT PK_reserva_unidad PRIMARY KEY (reserva_id, unidad_id),
        CONSTRAINT CK_asignacion_fechas CHECK (bloqueo_fin > bloqueo_inicio),
        CONSTRAINT FK_asignacion_reserva FOREIGN KEY (reserva_id) REFERENCES dbo.reserva(id),
        CONSTRAINT FK_asignacion_unidad FOREIGN KEY (unidad_id) REFERENCES dbo.equipo_unidad(id)
    );
    CREATE INDEX IX_asignacion_solape ON dbo.reserva_unidad(unidad_id, activa, bloqueo_inicio, bloqueo_fin);
END;

IF OBJECT_ID(N'dbo.movimiento', N'U') IS NULL
CREATE TABLE dbo.movimiento (
    id int IDENTITY(1,1) CONSTRAINT PK_movimiento PRIMARY KEY,
    reserva_id int NOT NULL,
    tipo varchar(10) NOT NULL,
    tecnico_id int NOT NULL,
    fecha_hora datetime2(3) NOT NULL CONSTRAINT DF_movimiento_fecha DEFAULT SYSDATETIME(),
    notas nvarchar(max) NULL,
    registrado_por int NOT NULL,
    CONSTRAINT CK_movimiento_tipo CHECK (tipo IN ('SALIDA','DEVOLUCION')),
    CONSTRAINT UQ_movimiento_tipo UNIQUE (reserva_id, tipo),
    CONSTRAINT FK_movimiento_reserva FOREIGN KEY (reserva_id) REFERENCES dbo.reserva(id),
    CONSTRAINT FK_movimiento_tecnico FOREIGN KEY (tecnico_id) REFERENCES dbo.tecnico(id),
    CONSTRAINT FK_movimiento_usuario FOREIGN KEY (registrado_por) REFERENCES dbo.usuario(id)
);

IF OBJECT_ID(N'dbo.informe', N'U') IS NULL
CREATE TABLE dbo.informe (
    id int IDENTITY(1,1) CONSTRAINT PK_informe PRIMARY KEY,
    reserva_id int NOT NULL,
    token_qr uniqueidentifier NOT NULL CONSTRAINT DF_informe_token DEFAULT NEWID(),
    ruta_pdf nvarchar(255) NOT NULL,
    estado varchar(7) NOT NULL CONSTRAINT DF_informe_estado DEFAULT 'ACTIVO',
    generado_en datetime2(3) NOT NULL CONSTRAINT DF_informe_fecha DEFAULT SYSDATETIME(),
    generado_por int NULL,
    CONSTRAINT UQ_informe_token UNIQUE (token_qr),
    CONSTRAINT CK_informe_estado CHECK (estado IN ('ACTIVO','ANULADO')),
    CONSTRAINT FK_informe_reserva FOREIGN KEY (reserva_id) REFERENCES dbo.reserva(id),
    CONSTRAINT FK_informe_usuario FOREIGN KEY (generado_por) REFERENCES dbo.usuario(id)
);

IF OBJECT_ID(N'dbo.alerta', N'U') IS NULL
CREATE TABLE dbo.alerta (
    id int IDENTITY(1,1) CONSTRAINT PK_alerta PRIMARY KEY,
    tipo nvarchar(30) NOT NULL,
    mensaje nvarchar(255) NOT NULL,
    reserva_id int NULL,
    unidad_id int NULL,
    creada_en datetime2(3) NOT NULL CONSTRAINT DF_alerta_fecha DEFAULT SYSDATETIME(),
    atendida bit NOT NULL CONSTRAINT DF_alerta_atendida DEFAULT 0,
    CONSTRAINT FK_alerta_reserva FOREIGN KEY (reserva_id) REFERENCES dbo.reserva(id),
    CONSTRAINT FK_alerta_unidad FOREIGN KEY (unidad_id) REFERENCES dbo.equipo_unidad(id)
);

IF OBJECT_ID(N'dbo.consecutivo', N'U') IS NULL
CREATE TABLE dbo.consecutivo (
    nombre varchar(30) CONSTRAINT PK_consecutivo PRIMARY KEY,
    ultimo int NOT NULL CONSTRAINT DF_consecutivo_ultimo DEFAULT 0,
    CONSTRAINT CK_consecutivo_ultimo CHECK (ultimo >= 0)
);

IF OBJECT_ID(N'dbo.configuracion', N'U') IS NULL
CREATE TABLE dbo.configuracion (
    clave nvarchar(60) CONSTRAINT PK_configuracion PRIMARY KEY,
    valor nvarchar(max) NULL
);

IF OBJECT_ID(N'dbo.respaldo', N'U') IS NULL
CREATE TABLE dbo.respaldo (
    id int IDENTITY(1,1) CONSTRAINT PK_respaldo PRIMARY KEY,
    fecha datetime2(3) NOT NULL CONSTRAINT DF_respaldo_fecha DEFAULT SYSDATETIME(),
    usuario_id int NOT NULL,
    archivo nvarchar(255) NULL,
    resultado varchar(5) NOT NULL,
    detalle nvarchar(max) NULL,
    CONSTRAINT CK_respaldo_resultado CHECK (resultado IN ('OK','ERROR')),
    CONSTRAINT FK_respaldo_usuario FOREIGN KEY (usuario_id) REFERENCES dbo.usuario(id)
);

IF OBJECT_ID(N'dbo.bitacora', N'U') IS NULL
BEGIN
    -- Sin FK a usuario: el historial debe conservarse aunque el usuario desaparezca.
    CREATE TABLE dbo.bitacora (
        id bigint IDENTITY(1,1) CONSTRAINT PK_bitacora PRIMARY KEY,
        fecha_hora datetime2(3) NOT NULL CONSTRAINT DF_bitacora_fecha DEFAULT SYSDATETIME(),
        usuario_id int NULL,
        accion varchar(10) NOT NULL,
        entidad nvarchar(50) NOT NULL,
        entidad_id nvarchar(150) NULL, -- Admite también claves compuestas y configuracion.clave.
        datos_antes nvarchar(max) NULL,
        datos_despues nvarchar(max) NULL,
        origen varchar(7) NOT NULL CONSTRAINT DF_bitacora_origen DEFAULT 'TRIGGER',
        ip varchar(45) NULL,
        CONSTRAINT CK_bitacora_accion CHECK (accion IN ('INSERT','UPDATE','DELETE','CONSULTA','LOGIN','RESPALDO')),
        CONSTRAINT CK_bitacora_origen CHECK (origen IN ('TRIGGER','APP')),
        CONSTRAINT CK_bitacora_antes CHECK (datos_antes IS NULL OR ISJSON(datos_antes) = 1),
        CONSTRAINT CK_bitacora_despues CHECK (datos_despues IS NULL OR ISJSON(datos_despues) = 1)
    );
    CREATE INDEX IX_bitacora_entidad ON dbo.bitacora(entidad, entidad_id);
    CREATE INDEX IX_bitacora_usuario ON dbo.bitacora(usuario_id, fecha_hora);
END;
GO

-- 2. Auxiliar de auditoría y bitácora inmutable.
CREATE OR ALTER PROCEDURE dbo.sp_bitacora
    @p_accion varchar(10), @p_entidad nvarchar(50), @p_id nvarchar(150) = NULL,
    @p_antes nvarchar(max) = NULL, @p_despues nvarchar(max) = NULL,
    @p_origen varchar(7) = 'TRIGGER'
AS
BEGIN
    SET NOCOUNT ON;
    INSERT dbo.bitacora(usuario_id, accion, entidad, entidad_id, datos_antes, datos_despues, origen, ip)
    VALUES (TRY_CONVERT(int, SESSION_CONTEXT(N'usuario_id')), @p_accion, @p_entidad, @p_id,
            @p_antes, @p_despues, @p_origen, TRY_CONVERT(varchar(45), SESSION_CONTEXT(N'ip')));
END;
GO
CREATE OR ALTER TRIGGER dbo.trg_bitacora_inmutable ON dbo.bitacora
INSTEAD OF UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    THROW 51001, N'La bitácora no se puede modificar ni borrar.', 1;
END;
GO

-- 3. Códigos automáticos, seguros para INSERT de varias filas.
CREATE OR ALTER TRIGGER dbo.trg_unidad_codigo ON dbo.equipo_unidad
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted WHERE codigo IS NULL) RETURN;
    DECLARE @rangos TABLE (categoria_id int PRIMARY KEY, prefijo varchar(10), ultimo int);
    ;WITH cantidades AS (
        SELECT categoria_id, COUNT(*) AS cantidad FROM inserted WHERE codigo IS NULL GROUP BY categoria_id
    )
    UPDATE c WITH (UPDLOCK, HOLDLOCK)
    SET ultimo_numero = ultimo_numero + x.cantidad
    OUTPUT inserted.id, inserted.prefijo, inserted.ultimo_numero INTO @rangos
    FROM dbo.categoria_equipo c JOIN cantidades x ON x.categoria_id = c.id;

    ;WITH numeros AS (
        SELECT id, categoria_id, ROW_NUMBER() OVER (PARTITION BY categoria_id ORDER BY id) AS posicion,
               COUNT(*) OVER (PARTITION BY categoria_id) AS cantidad
        FROM inserted WHERE codigo IS NULL
    )
    UPDATE u SET codigo = CONCAT(r.prefijo, '-',
        CASE WHEN r.ultimo - n.cantidad + n.posicion < 10000
             THEN RIGHT('0000' + CONVERT(varchar(10), r.ultimo - n.cantidad + n.posicion), 4)
             ELSE CONVERT(varchar(10), r.ultimo - n.cantidad + n.posicion) END)
    FROM dbo.equipo_unidad u JOIN numeros n ON n.id = u.id JOIN @rangos r ON r.categoria_id = n.categoria_id;
END;
GO
EXEC sys.sp_settriggerorder @triggername=N'dbo.trg_unidad_codigo', @order='First', @stmttype='INSERT';
GO
CREATE OR ALTER TRIGGER dbo.trg_reserva_numero ON dbo.reserva
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) RETURN;
    DECLARE @cantidad int = (SELECT COUNT(*) FROM inserted), @ultimo int;
    DECLARE @contador TABLE (ultimo int);
    UPDATE dbo.consecutivo WITH (UPDLOCK, HOLDLOCK)
       SET ultimo = ultimo + @cantidad OUTPUT inserted.ultimo INTO @contador
     WHERE nombre = 'SOLICITUD';
    SELECT @ultimo = ultimo FROM @contador;
    IF @ultimo IS NULL THROW 51002, N'Falta el consecutivo SOLICITUD.', 1;
    ;WITH numeros AS (SELECT id, ROW_NUMBER() OVER (ORDER BY id) AS posicion FROM inserted)
    UPDATE r SET numero_solicitud = CONCAT('SOL-', YEAR(SYSDATETIME()), '-',
        CASE WHEN @ultimo - @cantidad + n.posicion < 100000
             THEN RIGHT('00000' + CONVERT(varchar(10), @ultimo - @cantidad + n.posicion), 5)
             ELSE CONVERT(varchar(10), @ultimo - @cantidad + n.posicion) END)
    FROM dbo.reserva r JOIN numeros n ON n.id = r.id;
END;
GO
EXEC sys.sp_settriggerorder @triggername=N'dbo.trg_reserva_numero', @order='First', @stmttype='INSERT';
GO

-- 4. Reglas de eventos, reservas, asignaciones y movimientos.
CREATE OR ALTER TRIGGER dbo.trg_evento_reglas ON dbo.evento
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) RETURN;
    IF EXISTS (SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
               WHERE d.estado IN ('FINALIZADO','CANCELADO') AND i.estado<>d.estado)
        THROW 51003, N'Un evento finalizado o cancelado no cambia de estado.', 1;
    IF EXISTS (
        SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
        WHERE (i.fecha_inicio<>d.fecha_inicio OR i.fecha_fin<>d.fecha_fin
            OR i.margen_antes_min<>d.margen_antes_min OR i.margen_despues_min<>d.margen_despues_min)
          AND EXISTS (SELECT 1 FROM dbo.reserva r WITH (UPDLOCK, HOLDLOCK)
                      WHERE r.evento_id=i.id AND r.estado='APROBADA')
    ) THROW 51004, N'Cancele la reserva aprobada antes de cambiar fechas o márgenes.', 1;
    IF EXISTS (SELECT 1 FROM inserted i WHERE i.estado='FINALIZADO'
               AND EXISTS (SELECT 1 FROM dbo.reserva r WHERE r.evento_id=i.id AND r.estado='APROBADA'))
        THROW 51005, N'No se puede finalizar un evento con reservas aprobadas pendientes de devolución.', 1;

    UPDATE r SET estado='CANCELADA'
    FROM dbo.reserva r JOIN inserted i ON i.id=r.evento_id JOIN deleted d ON d.id=i.id
    WHERE i.estado='CANCELADO' AND d.estado<>i.estado AND r.estado IN ('PENDIENTE','APROBADA');
END;
GO
CREATE OR ALTER TRIGGER dbo.trg_reserva_reglas ON dbo.reserva
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) RETURN;
    IF EXISTS (SELECT 1 FROM inserted i LEFT JOIN deleted d ON d.id=i.id
               WHERE d.id IS NULL AND i.estado<>'PENDIENTE')
        THROW 51006, N'Las reservas se crean en estado PENDIENTE.', 1;
    IF EXISTS (
        SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
        WHERE i.estado<>d.estado AND NOT (
            (d.estado='PENDIENTE' AND i.estado IN ('APROBADA','CANCELADA')) OR
            (d.estado='APROBADA' AND i.estado IN ('CANCELADA','FINALIZADA')))
    ) THROW 51007, N'Transición de estado de reserva no permitida.', 1;
    IF EXISTS (SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
               WHERE i.evento_id<>d.evento_id AND
                 (d.estado<>'PENDIENTE' OR EXISTS (SELECT 1 FROM dbo.reserva_unidad ru WHERE ru.reserva_id=i.id)))
        THROW 51008, N'Una reserva con asignaciones o ya tramitada no cambia de evento.', 1;
    IF EXISTS (SELECT 1 FROM inserted i JOIN dbo.evento e WITH (UPDLOCK,HOLDLOCK) ON e.id=i.evento_id
               WHERE i.estado IN ('PENDIENTE','APROBADA') AND e.estado IN ('CANCELADO','FINALIZADO'))
        THROW 51009, N'No se puede reservar para un evento cancelado o finalizado.', 1;
    IF EXISTS (SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
               WHERE i.numero_solicitud IS NULL OR i.numero_solicitud<>d.numero_solicitud)
    BEGIN
        -- El generador puede completar NULL, pero el número asignado es permanente.
        IF EXISTS (SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
                   WHERE d.numero_solicitud IS NOT NULL AND
                         (i.numero_solicitud IS NULL OR i.numero_solicitud<>d.numero_solicitud))
            THROW 51010, N'No se puede cambiar el número de solicitud.', 1;
    END;

    -- Impide aprobar con un UPDATE directo que omita la asignación completa.
    IF EXISTS (
        SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
        WHERE i.estado='APROBADA' AND d.estado<>'APROBADA' AND (
          i.aprobado_por IS NULL OR i.fecha_aprobacion IS NULL OR
          NOT EXISTS (SELECT 1 FROM dbo.reserva_detalle rd WHERE rd.reserva_id=i.id) OR
          EXISTS (
            SELECT 1 FROM dbo.reserva_detalle rd WHERE rd.reserva_id=i.id AND rd.cantidad<>(
              SELECT COUNT(*) FROM dbo.reserva_unidad ru JOIN dbo.equipo_unidad u ON u.id=ru.unidad_id
              WHERE ru.reserva_id=i.id AND ru.activa=1 AND u.categoria_id=rd.categoria_id)) OR
          EXISTS (
            SELECT 1 FROM dbo.reserva_unidad ru JOIN dbo.equipo_unidad u ON u.id=ru.unidad_id
            JOIN dbo.evento e ON e.id=i.evento_id
            WHERE ru.reserva_id=i.id AND ru.activa=1 AND (
              u.estado<>'DISPONIBLE' OR
              ru.bloqueo_inicio<>DATEADD(MINUTE,-e.margen_antes_min,e.fecha_inicio) OR
              ru.bloqueo_fin<>DATEADD(MINUTE,e.margen_despues_min,e.fecha_fin) OR
              NOT EXISTS (SELECT 1 FROM dbo.reserva_detalle rd
                          WHERE rd.reserva_id=i.id AND rd.categoria_id=u.categoria_id))))
    ) THROW 51011, N'La aprobación requiere todas las unidades solicitadas, disponibles y con su rango correcto.', 1;

    UPDATE e SET estado='CONFIRMADO'
    FROM dbo.evento e JOIN inserted i ON i.evento_id=e.id JOIN deleted d ON d.id=i.id
    WHERE i.estado='APROBADA' AND d.estado<>i.estado AND e.estado='PENDIENTE';

    UPDATE ru SET activa=0
    FROM dbo.reserva_unidad ru JOIN inserted i ON i.id=ru.reserva_id JOIN deleted d ON d.id=i.id
    WHERE i.estado IN ('CANCELADA','FINALIZADA') AND d.estado<>i.estado AND ru.activa=1;

    UPDATE e SET estado='FINALIZADO'
    FROM dbo.evento e
    WHERE e.estado='CONFIRMADO'
      AND EXISTS (SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
                  WHERE i.evento_id=e.id AND i.estado='FINALIZADA' AND d.estado<>i.estado)
      AND NOT EXISTS (SELECT 1 FROM dbo.reserva r WITH (UPDLOCK,HOLDLOCK)
                      WHERE r.evento_id=e.id AND r.estado='APROBADA');
END;
GO
CREATE OR ALTER TRIGGER dbo.trg_detalle_reglas ON dbo.reserva_detalle
AFTER INSERT, UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (
        SELECT 1 FROM dbo.reserva r WITH (UPDLOCK,HOLDLOCK)
        JOIN (SELECT reserva_id FROM inserted UNION SELECT reserva_id FROM deleted) x ON x.reserva_id=r.id
        WHERE r.estado<>'PENDIENTE'
    ) THROW 51012, N'Solo se modifica el detalle de una reserva pendiente.', 1;
END;
GO

-- INSTEAD OF permite bloquear antes de insertar/modificar. Se valida también UPDATE,
-- incluyendo reactivar una asignación y conflictos entre filas del mismo lote.
CREATE OR ALTER TRIGGER dbo.trg_asignacion_validar ON dbo.reserva_unidad
INSTEAD OF INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) RETURN;
    DECLARE @bloqueo int;
    -- Mismo orden de bloqueo que el procedimiento: categorías, después unidades.
    SELECT @bloqueo=c.id FROM dbo.categoria_equipo c WITH (UPDLOCK,HOLDLOCK)
    WHERE EXISTS (SELECT 1 FROM inserted i JOIN dbo.equipo_unidad u ON u.id=i.unidad_id WHERE u.categoria_id=c.id)
    ORDER BY c.id;
    SELECT @bloqueo=u.id FROM dbo.equipo_unidad u WITH (UPDLOCK,HOLDLOCK)
    JOIN inserted i ON i.unidad_id=u.id ORDER BY u.id;

    IF EXISTS (SELECT 1 FROM deleted) AND (
       EXISTS (SELECT reserva_id,unidad_id FROM deleted EXCEPT SELECT reserva_id,unidad_id FROM inserted) OR
       EXISTS (SELECT reserva_id,unidad_id FROM inserted EXCEPT SELECT reserva_id,unidad_id FROM deleted))
        THROW 51013, N'Para reasignar, desactive la unidad anterior e inserte la nueva dentro de una transacción.', 1;
    IF EXISTS (
        SELECT 1 FROM inserted i JOIN dbo.equipo_unidad u ON u.id=i.unidad_id
        JOIN dbo.reserva r WITH (UPDLOCK,HOLDLOCK) ON r.id=i.reserva_id JOIN dbo.evento e ON e.id=r.evento_id
        WHERE i.activa=1 AND (
            u.estado<>'DISPONIBLE' OR r.estado NOT IN ('PENDIENTE','APROBADA') OR
            e.estado IN ('CANCELADO','FINALIZADO') OR
            i.bloqueo_inicio<>DATEADD(MINUTE,-e.margen_antes_min,e.fecha_inicio) OR
            i.bloqueo_fin<>DATEADD(MINUTE,e.margen_despues_min,e.fecha_fin) OR
            NOT EXISTS (SELECT 1 FROM dbo.reserva_detalle rd WHERE rd.reserva_id=r.id AND rd.categoria_id=u.categoria_id))
    ) THROW 51014, N'Unidad no disponible, categoría no solicitada, reserva cerrada o rango de bloqueo incorrecto.', 1;
    IF EXISTS (
        SELECT 1 FROM inserted i JOIN dbo.reserva_unidad ru WITH (UPDLOCK,HOLDLOCK)
          ON ru.unidad_id=i.unidad_id AND ru.activa=1 AND i.activa=1
         AND ru.bloqueo_inicio<i.bloqueo_fin AND ru.bloqueo_fin>i.bloqueo_inicio
        WHERE NOT EXISTS (SELECT 1 FROM deleted d WHERE d.reserva_id=ru.reserva_id AND d.unidad_id=ru.unidad_id)
    ) OR EXISTS (
        SELECT 1 FROM inserted a JOIN inserted b ON b.unidad_id=a.unidad_id AND b.reserva_id>a.reserva_id
        WHERE a.activa=1 AND b.activa=1 AND a.bloqueo_inicio<b.bloqueo_fin AND a.bloqueo_fin>b.bloqueo_inicio
    ) THROW 51015, N'La unidad ya está reservada en ese horario.', 1;

    IF EXISTS (SELECT 1 FROM deleted)
        UPDATE ru SET bloqueo_inicio=i.bloqueo_inicio, bloqueo_fin=i.bloqueo_fin, activa=i.activa
        FROM dbo.reserva_unidad ru JOIN inserted i ON i.reserva_id=ru.reserva_id AND i.unidad_id=ru.unidad_id;
    ELSE
        INSERT dbo.reserva_unidad(reserva_id,unidad_id,bloqueo_inicio,bloqueo_fin,activa)
        SELECT reserva_id,unidad_id,bloqueo_inicio,bloqueo_fin,activa FROM inserted;
END;
GO
CREATE OR ALTER TRIGGER dbo.trg_unidad_reglas ON dbo.equipo_unidad
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM inserted WHERE codigo IS NULL OR LEN(LTRIM(RTRIM(codigo)))=0)
        THROW 51016, N'La unidad debe tener un código.', 1;
    IF EXISTS (SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
               WHERE i.categoria_id<>d.categoria_id AND
                     EXISTS (SELECT 1 FROM dbo.reserva_unidad ru WHERE ru.unidad_id=i.id))
        THROW 51017, N'No cambie la categoría de una unidad con historial de reservas.', 1;
    INSERT dbo.alerta(tipo,mensaje,reserva_id,unidad_id)
    SELECT N'REASIGNAR_UNIDAD', CONCAT(N'La unidad ',i.codigo,N' quedó No Disponible y tiene una reserva pendiente de evento'),
           ru.reserva_id,i.id
    FROM inserted i JOIN deleted d ON d.id=i.id JOIN dbo.reserva_unidad ru ON ru.unidad_id=i.id
    WHERE d.estado='DISPONIBLE' AND i.estado='NO_DISPONIBLE' AND ru.activa=1 AND ru.bloqueo_fin>SYSDATETIME();
END;
GO
CREATE OR ALTER TRIGGER dbo.trg_movimiento_reglas ON dbo.movimiento
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) RETURN;
    IF EXISTS (SELECT 1 FROM inserted i JOIN deleted d ON d.id=i.id
               WHERE i.reserva_id<>d.reserva_id OR i.tipo<>d.tipo)
        THROW 51018, N'No se puede cambiar la reserva ni el tipo de un movimiento registrado.', 1;
    IF EXISTS (SELECT 1 FROM inserted i LEFT JOIN deleted d ON d.id=i.id
               JOIN dbo.reserva r WITH (UPDLOCK,HOLDLOCK) ON r.id=i.reserva_id
               WHERE d.id IS NULL AND r.estado<>'APROBADA')
        THROW 51019, N'Solo se registran salidas y devoluciones de reservas aprobadas.', 1;
    IF EXISTS (SELECT 1 FROM inserted i WHERE i.tipo='DEVOLUCION' AND NOT EXISTS (
               SELECT 1 FROM dbo.movimiento m WHERE m.reserva_id=i.reserva_id AND m.tipo='SALIDA' AND m.fecha_hora<=i.fecha_hora))
        THROW 51020, N'No hay una salida registrada anterior a la devolución.', 1;
    UPDATE r SET estado='FINALIZADA'
    FROM dbo.reserva r JOIN inserted i ON i.reserva_id=r.id LEFT JOIN deleted d ON d.id=i.id
    WHERE d.id IS NULL AND i.tipo='DEVOLUCION';
END;
GO

-- 5. Auditoría completa. Generación del mismo patrón para cada tabla de negocio.
-- Se usan inserted/deleted como conjuntos; NO hay cursores por fila.
-- El cursor siguiente solo instala un trigger por tabla, no interviene en el uso diario.
DECLARE @tabla sysname, @obj int, @columnas_i nvarchar(max), @columnas_d nvarchar(max),
        @columnas_t nvarchar(max), @join_id nvarchar(max), @join_actual nvarchar(max),
        @clave nvarchar(max), @pk_primera sysname, @sql nvarchar(max), @marca_fecha nvarchar(max);
DECLARE tablas_auditoria CURSOR LOCAL FAST_FORWARD FOR
    SELECT t.name,t.object_id FROM sys.tables t JOIN sys.schemas s ON s.schema_id=t.schema_id
    WHERE s.name=N'dbo' AND t.name IN (
        N'usuario',N'ubicacion',N'categoria_equipo',N'equipo_unidad',N'tecnico',N'evento',N'evento_tecnico',
        N'reserva',N'reserva_detalle',N'reserva_unidad',N'movimiento',N'informe',N'alerta',
        N'consecutivo',N'configuracion',N'respaldo') ORDER BY t.name;
OPEN tablas_auditoria;
FETCH NEXT FROM tablas_auditoria INTO @tabla,@obj;
WHILE @@FETCH_STATUS=0
BEGIN
    SELECT @columnas_i=STUFF((SELECT N',i.'+QUOTENAME(c.name) FROM sys.columns c
        WHERE c.object_id=@obj AND c.name<>N'password_hash' ORDER BY c.column_id FOR XML PATH(''),TYPE).value('.','nvarchar(max)'),1,1,N''),
           @columnas_d=STUFF((SELECT N',d.'+QUOTENAME(c.name) FROM sys.columns c
        WHERE c.object_id=@obj AND c.name<>N'password_hash' ORDER BY c.column_id FOR XML PATH(''),TYPE).value('.','nvarchar(max)'),1,1,N'');
    SET @columnas_t=REPLACE(@columnas_i,N'i.',N't.');
    SELECT @join_id=STUFF((SELECT N' AND i.'+QUOTENAME(c.name)+N'=d.'+QUOTENAME(c.name)
        FROM sys.indexes ix JOIN sys.index_columns ic ON ic.object_id=ix.object_id AND ic.index_id=ix.index_id
        JOIN sys.columns c ON c.object_id=ic.object_id AND c.column_id=ic.column_id
        WHERE ix.object_id=@obj AND ix.is_primary_key=1 ORDER BY ic.key_ordinal
        FOR XML PATH(''),TYPE).value('.','nvarchar(max)'),1,5,N''),
           @join_actual=STUFF((SELECT N' AND t.'+QUOTENAME(c.name)+N'=i.'+QUOTENAME(c.name)
        FROM sys.indexes ix JOIN sys.index_columns ic ON ic.object_id=ix.object_id AND ic.index_id=ix.index_id
        JOIN sys.columns c ON c.object_id=ic.object_id AND c.column_id=ic.column_id
        WHERE ix.object_id=@obj AND ix.is_primary_key=1 ORDER BY ic.key_ordinal
        FOR XML PATH(''),TYPE).value('.','nvarchar(max)'),1,5,N''),
           @clave=STUFF((SELECT N'+N'':''+CONVERT(nvarchar(150),COALESCE(i.'+QUOTENAME(c.name)+N',d.'+QUOTENAME(c.name)+N'))'
        FROM sys.indexes ix JOIN sys.index_columns ic ON ic.object_id=ix.object_id AND ic.index_id=ix.index_id
        JOIN sys.columns c ON c.object_id=ic.object_id AND c.column_id=ic.column_id
        WHERE ix.object_id=@obj AND ix.is_primary_key=1 ORDER BY ic.key_ordinal
        FOR XML PATH(''),TYPE).value('.','nvarchar(max)'),1,6,N'');
    SELECT TOP (1) @pk_primera=c.name FROM sys.indexes ix
        JOIN sys.index_columns ic ON ic.object_id=ix.object_id AND ic.index_id=ix.index_id
        JOIN sys.columns c ON c.object_id=ic.object_id AND c.column_id=ic.column_id
        WHERE ix.object_id=@obj AND ix.is_primary_key=1 ORDER BY ic.key_ordinal;

    SET @marca_fecha=N'';
    IF COL_LENGTH(N'dbo.'+@tabla,N'modificado_en') IS NOT NULL
        SET @marca_fecha=N'
    IF EXISTS (SELECT 1 FROM inserted) AND EXISTS (SELECT 1 FROM deleted)
        UPDATE t SET modificado_en=SYSDATETIME()'+
        CASE WHEN COL_LENGTH(N'dbo.'+@tabla,N'modificado_por') IS NOT NULL
             THEN N',modificado_por=COALESCE(@actor,t.modificado_por)' ELSE N'' END+N'
        FROM dbo.'+QUOTENAME(@tabla)+N' t JOIN inserted i ON '+@join_actual+N';';

    SET @sql=N'CREATE OR ALTER TRIGGER dbo.'+QUOTENAME(N'trg_aud_'+@tabla)+N' ON dbo.'+QUOTENAME(@tabla)+N'
AFTER INSERT,UPDATE,DELETE AS
BEGIN
    SET NOCOUNT ON;
    IF TRIGGER_NESTLEVEL(OBJECT_ID(N''dbo.trg_aud_'+@tabla+N'''),''AFTER'',''DML'')>1 RETURN;
    DECLARE @actor int=TRY_CONVERT(int,SESSION_CONTEXT(N''usuario_id''));'+@marca_fecha+N'
    INSERT dbo.bitacora(usuario_id,accion,entidad,entidad_id,datos_antes,datos_despues,origen,ip)
    SELECT @actor,
           CASE WHEN d.'+QUOTENAME(@pk_primera)+N' IS NULL THEN ''INSERT''
                WHEN i.'+QUOTENAME(@pk_primera)+N' IS NULL THEN ''DELETE'' ELSE ''UPDATE'' END,
           N'''+@tabla+N''','+@clave+N',
           CASE WHEN d.'+QUOTENAME(@pk_primera)+N' IS NOT NULL
                THEN (SELECT '+@columnas_d+N' FOR JSON PATH,INCLUDE_NULL_VALUES,WITHOUT_ARRAY_WRAPPER) END,
           CASE WHEN i.'+QUOTENAME(@pk_primera)+N' IS NOT NULL
                THEN (SELECT '+@columnas_t+N' FROM dbo.'+QUOTENAME(@tabla)+N' t WHERE '+@join_actual+N'
                      FOR JSON PATH,INCLUDE_NULL_VALUES,WITHOUT_ARRAY_WRAPPER) END,
           ''TRIGGER'',TRY_CONVERT(varchar(45),SESSION_CONTEXT(N''ip''))
    FROM inserted i FULL OUTER JOIN deleted d ON '+@join_id+N';
END;';
    EXEC sys.sp_executesql @sql;
    DECLARE @trigger_nombre sysname=N'dbo.trg_aud_'+@tabla;
    EXEC sys.sp_settriggerorder @triggername=@trigger_nombre,@order='Last',@stmttype='INSERT';
    EXEC sys.sp_settriggerorder @triggername=@trigger_nombre,@order='Last',@stmttype='UPDATE';
    EXEC sys.sp_settriggerorder @triggername=@trigger_nombre,@order='Last',@stmttype='DELETE';
    FETCH NEXT FROM tablas_auditoria INTO @tabla,@obj;
END;
CLOSE tablas_auditoria;
DEALLOCATE tablas_auditoria;
GO

-- 6. Aprobación atómica. La aplicación no debe aprobar modificando el estado a mano.
CREATE OR ALTER PROCEDURE dbo.sp_aprobar_reserva
    @p_reserva_id int, @p_usuario_id int
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    DECLARE @transaccion_propia bit=CASE WHEN @@TRANCOUNT=0 THEN 1 ELSE 0 END,
            @actor_anterior sql_variant=SESSION_CONTEXT(N'usuario_id'),
            @evento int,@estado varchar(12),@inicio datetime2(3),@fin datetime2(3),
            @categoria int,@cantidad int,@asignadas int,@bloqueo int,@mensaje nvarchar(2048);
    DECLARE categorias CURSOR LOCAL FAST_FORWARD FOR
        SELECT categoria_id,cantidad FROM dbo.reserva_detalle WHERE reserva_id=@p_reserva_id ORDER BY categoria_id;
    BEGIN TRY
        IF @transaccion_propia=1 BEGIN TRANSACTION;
        ELSE SAVE TRANSACTION aprobar_reserva;
        EXEC sys.sp_set_session_context @key=N'usuario_id',@value=@p_usuario_id;
        IF NOT EXISTS (SELECT 1 FROM dbo.usuario WHERE id=@p_usuario_id AND activo=1)
            THROW 51021,N'El usuario no existe o está inactivo.',1;

        -- Se bloquea primero el evento, igual que en la cancelación en cascada.
        SELECT @evento=evento_id FROM dbo.reserva WHERE id=@p_reserva_id;
        SELECT @inicio=DATEADD(MINUTE,-margen_antes_min,fecha_inicio),
               @fin=DATEADD(MINUTE,margen_despues_min,fecha_fin)
        FROM dbo.evento WITH (UPDLOCK,HOLDLOCK)
        WHERE id=@evento AND estado IN ('PENDIENTE','CONFIRMADO');
        SELECT @estado=estado FROM dbo.reserva WITH (UPDLOCK,HOLDLOCK)
        WHERE id=@p_reserva_id AND evento_id=@evento;
        IF @estado IS NULL OR @estado<>'PENDIENTE'
            THROW 51022,N'La reserva no existe o no está pendiente.',1;
        IF @inicio IS NULL THROW 51023,N'El evento está cancelado o finalizado.',1;
        IF NOT EXISTS (SELECT 1 FROM dbo.reserva_detalle WITH (UPDLOCK,HOLDLOCK) WHERE reserva_id=@p_reserva_id)
            THROW 51024,N'La reserva no tiene equipos solicitados.',1;
        IF EXISTS (SELECT 1 FROM dbo.reserva_unidad WHERE reserva_id=@p_reserva_id)
            THROW 51025,N'La reserva pendiente ya tiene asignaciones; revíselas antes de aprobar.',1;

        OPEN categorias;
        FETCH NEXT FROM categorias INTO @categoria,@cantidad;
        WHILE @@FETCH_STATUS=0
        BEGIN
            -- Bloqueo por categoría: dos aprobaciones compiten antes de elegir unidades.
            SELECT @bloqueo=id FROM dbo.categoria_equipo WITH (UPDLOCK,HOLDLOCK) WHERE id=@categoria AND activo=1;
            IF @@ROWCOUNT=0 THROW 51026,N'Una categoría solicitada está inactiva.',1;
            SELECT @bloqueo=id FROM dbo.equipo_unidad WITH (UPDLOCK,HOLDLOCK)
            WHERE categoria_id=@categoria ORDER BY id;

            INSERT dbo.reserva_unidad(reserva_id,unidad_id,bloqueo_inicio,bloqueo_fin)
            SELECT TOP (@cantidad) @p_reserva_id,u.id,@inicio,@fin
            FROM dbo.equipo_unidad u WITH (UPDLOCK,HOLDLOCK)
            WHERE u.categoria_id=@categoria AND u.estado='DISPONIBLE'
              AND NOT EXISTS (SELECT 1 FROM dbo.reserva_unidad ru WITH (UPDLOCK,HOLDLOCK)
                  WHERE ru.unidad_id=u.id AND ru.activa=1 AND ru.bloqueo_inicio<@fin AND ru.bloqueo_fin>@inicio)
            ORDER BY u.id;
            -- Se cuenta lo realmente insertado: INSTEAD OF puede alterar @@ROWCOUNT.
            SELECT @asignadas=COUNT(*) FROM dbo.reserva_unidad ru JOIN dbo.equipo_unidad u ON u.id=ru.unidad_id
            WHERE ru.reserva_id=@p_reserva_id AND ru.activa=1 AND u.categoria_id=@categoria;
            IF @asignadas<>@cantidad
            BEGIN
                SET @mensaje=CONCAT(N'No hay unidades suficientes para la categoría ',@categoria,N'.');
                THROW 51027,@mensaje,1;
            END;
            FETCH NEXT FROM categorias INTO @categoria,@cantidad;
        END;
        CLOSE categorias;
        DEALLOCATE categorias;
        UPDATE dbo.reserva SET estado='APROBADA',fecha_aprobacion=SYSDATETIME(),aprobado_por=@p_usuario_id
        WHERE id=@p_reserva_id;
        EXEC sys.sp_set_session_context @key=N'usuario_id',@value=@actor_anterior;
        IF @transaccion_propia=1 COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        IF CURSOR_STATUS('local','categorias')>=0 CLOSE categorias;
        IF CURSOR_STATUS('local','categorias')>=-1 DEALLOCATE categorias;
        IF @transaccion_propia=1 AND XACT_STATE()<>0 ROLLBACK TRANSACTION;
        ELSE IF @transaccion_propia=0 AND XACT_STATE()=1 ROLLBACK TRANSACTION aprobar_reserva;
        -- Si XACT_STATE()=-1 y la transacción es externa, el llamador debe hacer ROLLBACK.
        EXEC sys.sp_set_session_context @key=N'usuario_id',@value=@actor_anterior;
        THROW;
    END CATCH;
END;
GO

-- 7. Dashboard y disponibilidad por intervalo, incluidos márgenes si se consulta un evento.
CREATE OR ALTER VIEW dbo.v_unidad_estado_actual
AS
SELECT u.id,u.codigo,c.nombre AS categoria,
       CASE WHEN u.estado='NO_DISPONIBLE' THEN N'No disponible'
            WHEN EXISTS (SELECT 1 FROM dbo.reserva_unidad ru JOIN dbo.reserva r ON r.id=ru.reserva_id
                         WHERE ru.unidad_id=u.id AND ru.activa=1 AND r.estado='APROBADA'
                           AND ru.bloqueo_inicio<=SYSDATETIME() AND ru.bloqueo_fin>SYSDATETIME())
                 THEN N'Reservado' ELSE N'Disponible' END AS estado_visible
FROM dbo.equipo_unidad u JOIN dbo.categoria_equipo c ON c.id=u.categoria_id;
GO
CREATE OR ALTER VIEW dbo.v_dashboard_inventario
AS
SELECT estado_visible,COUNT_BIG(*) AS total FROM dbo.v_unidad_estado_actual GROUP BY estado_visible;
GO
CREATE OR ALTER PROCEDURE dbo.sp_disponibilidad
    @p_inicio datetime2(3)=NULL,@p_fin datetime2(3)=NULL,@p_evento_id int=NULL
AS
BEGIN
    SET NOCOUNT ON;
    IF @p_evento_id IS NOT NULL
    BEGIN
        SET @p_inicio=NULL;
        SET @p_fin=NULL;
        SELECT @p_inicio=DATEADD(MINUTE,-margen_antes_min,fecha_inicio),
               @p_fin=DATEADD(MINUTE,margen_despues_min,fecha_fin)
        FROM dbo.evento WHERE id=@p_evento_id;
    END;
    IF @p_inicio IS NULL OR @p_fin IS NULL OR @p_fin<=@p_inicio
        THROW 51028,N'Indique un evento existente o un intervalo con fin posterior al inicio.',1;
    SELECT c.id AS categoria_id,c.nombre,COUNT(u.id) AS libres
    FROM dbo.categoria_equipo c
    LEFT JOIN dbo.equipo_unidad u ON u.categoria_id=c.id AND u.estado='DISPONIBLE'
        AND NOT EXISTS (SELECT 1 FROM dbo.reserva_unidad ru
                        WHERE ru.unidad_id=u.id AND ru.activa=1
                          AND ru.bloqueo_inicio<@p_fin AND ru.bloqueo_fin>@p_inicio)
    WHERE c.activo=1 GROUP BY c.id,c.nombre ORDER BY c.nombre;
END;
GO

-- 8. Respaldo manual nativo. Archivo .bak con datos, procedimientos y triggers.
-- La ruta pertenece al SERVIDOR; su cuenta de servicio necesita poder escribirla.
-- Sin ruta se utiliza InstanceDefaultBackupPath. No se sobrescribe un respaldo existente.
CREATE OR ALTER PROCEDURE dbo.sp_respaldo_manual
    @p_usuario_id int,@p_archivo nvarchar(255)=NULL OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    IF @@TRANCOUNT<>0 THROW 51029,N'El respaldo debe ejecutarse fuera de una transacción de la aplicación.',1;
    IF NOT EXISTS (SELECT 1 FROM dbo.usuario WHERE id=@p_usuario_id AND activo=1)
        THROW 51021,N'El usuario no existe o está inactivo.',1;
    DECLARE @actor_anterior sql_variant=SESSION_CONTEXT(N'usuario_id'),@base sysname=DB_NAME(),
            @ruta nvarchar(4000),@detalle nvarchar(max),@json nvarchar(max),@id int,@id_texto nvarchar(150);
    EXEC sys.sp_set_session_context @key=N'usuario_id',@value=@p_usuario_id;
    BEGIN TRY
        IF @p_archivo IS NULL
        BEGIN
            SET @ruta=CONVERT(nvarchar(4000),SERVERPROPERTY('InstanceDefaultBackupPath'));
            IF @ruta IS NULL THROW 51030,N'Indique la ruta completa del archivo .bak en el servidor.',1;
            IF RIGHT(@ruta,1) NOT IN (N'\',N'/') SET @ruta+=N'\';
            SET @ruta+=CONCAT(@base,N'_',CONVERT(char(8),SYSDATETIME(),112),N'_',
                REPLACE(CONVERT(char(12),SYSDATETIME(),114),':',''),N'_',CONVERT(nvarchar(36),NEWID()),N'.bak');
            IF LEN(@ruta)>255 THROW 51031,N'La ruta del respaldo supera 255 caracteres.',1;
            SET @p_archivo=@ruta;
        END;
        -- NOINIT agrega un conjunto al archivo si la ruta ya existe; no lo destruye.
        BACKUP DATABASE @base TO DISK=@p_archivo WITH COPY_ONLY,CHECKSUM,NOINIT;
        INSERT dbo.respaldo(usuario_id,archivo,resultado,detalle)
        VALUES (@p_usuario_id,@p_archivo,'OK',N'Respaldo completo COPY_ONLY con CHECKSUM.');
        SET @id=CONVERT(int,SCOPE_IDENTITY());
        SET @id_texto=CONVERT(nvarchar(150),@id);
        SET @json=(SELECT @p_archivo AS archivo,N'OK' AS resultado FOR JSON PATH,WITHOUT_ARRAY_WRAPPER);
        EXEC dbo.sp_bitacora @p_accion='RESPALDO',@p_entidad=N'respaldo',@p_id=@id_texto,
                            @p_despues=@json,@p_origen='APP';
        EXEC sys.sp_set_session_context @key=N'usuario_id',@value=@actor_anterior;
    END TRY
    BEGIN CATCH
        SET @detalle=ERROR_MESSAGE();
        INSERT dbo.respaldo(usuario_id,archivo,resultado,detalle) VALUES (@p_usuario_id,@p_archivo,'ERROR',@detalle);
        SET @id=CONVERT(int,SCOPE_IDENTITY());
        SET @id_texto=CONVERT(nvarchar(150),@id);
        SET @json=(SELECT @p_archivo AS archivo,N'ERROR' AS resultado,@detalle AS detalle FOR JSON PATH,WITHOUT_ARRAY_WRAPPER);
        EXEC dbo.sp_bitacora @p_accion='RESPALDO',@p_entidad=N'respaldo',@p_id=@id_texto,
                            @p_despues=@json,@p_origen='APP';
        EXEC sys.sp_set_session_context @key=N'usuario_id',@value=@actor_anterior;
        THROW;
    END CATCH;
END;
GO
