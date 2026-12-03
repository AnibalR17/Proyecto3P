/*
 ARA / ejemplos para SSMS. Ejecutar por bloques, seleccionando el que se necesite.
 Las consultas iniciales no modifican datos. El ejemplo de flujo está comentado.
 Los identificadores de los ejemplos deben obtenerse de los INSERT o de consultas;
 no se debe asumir que un ID concreto exista.
*/
USE [ara_inventario];
GO

-- Tablas instaladas y estado del inventario.
SELECT name AS tabla FROM sys.tables WHERE schema_id=SCHEMA_ID(N'dbo') ORDER BY name;
SELECT * FROM dbo.v_dashboard_inventario;
SELECT * FROM dbo.v_unidad_estado_actual ORDER BY categoria,codigo;
SELECT id,nombre,email,rol,activo FROM dbo.usuario; -- No consultar/exponer el hash en la interfaz.
GO

-- Disponibilidad: intervalo completo, de inicio de montaje a fin de desmontaje.
DECLARE @inicio datetime2(3)=DATEADD(DAY,1,SYSDATETIME()),
        @fin datetime2(3)=DATEADD(HOUR,4,DATEADD(DAY,1,SYSDATETIME()));
EXEC dbo.sp_disponibilidad @p_inicio=@inicio,@p_fin=@fin;
-- Alternativa que calcula automáticamente los márgenes del evento:
-- EXEC dbo.sp_disponibilidad @p_evento_id=15;
GO

/*
-- 1. La aplicación debe generar un hash real (p. ej. BCrypt/Argon2) y guardarlo.
-- El marcador inicial REEMPLAZAR_HASH no es una contraseña utilizable.
UPDATE dbo.usuario SET password_hash=N'HASH_REAL_GENERADO_POR_LA_APLICACION'
WHERE email=N'admin@empresa.com';

-- 2. Flujo completo de ejemplo. Cambie los datos según el caso.
DECLARE @usuario int=(SELECT id FROM dbo.usuario WHERE email=N'admin@empresa.com'),
        @categoria int=(SELECT id FROM dbo.categoria_equipo WHERE prefijo='MIC'),
        @ubicacion int=(SELECT id FROM dbo.ubicacion WHERE nombre=N'Bodega principal'),
        @evento int,@reserva int,@tecnico int,
        @inicio datetime2(3)=DATEADD(DAY,7,SYSDATETIME()),
        @fin datetime2(3)=DATEADD(HOUR,3,DATEADD(DAY,7,SYSDATETIME()));
EXEC sys.sp_set_session_context @key=N'usuario_id',@value=@usuario;
EXEC sys.sp_set_session_context @key=N'ip',@value=N'127.0.0.1';

INSERT dbo.equipo_unidad(categoria_id,marca,modelo,ubicacion_id,creado_por)
VALUES (@categoria,N'Marca',N'Modelo',@ubicacion,@usuario),
       (@categoria,N'Marca',N'Modelo',@ubicacion,@usuario);
-- Se generan MIC-0001, MIC-0002... El formato crece sin truncarse al superar 9999.

INSERT dbo.tecnico(nombre,telefono) VALUES (N'Técnico de ejemplo',N'9999-9999');
SET @tecnico=CONVERT(int,SCOPE_IDENTITY());

INSERT dbo.evento(nombre,responsable,area_solicitante,solicitante,lugar,
                 fecha_inicio,fecha_fin,margen_antes_min,margen_despues_min,creado_por)
VALUES (N'Conferencia',N'Responsable',N'Comunicaciones',N'Solicitante',N'Auditorio',
        @inicio,@fin,60,30,@usuario);
SET @evento=CONVERT(int,SCOPE_IDENTITY());
INSERT dbo.evento_tecnico(evento_id,tecnico_id) VALUES (@evento,@tecnico);

INSERT dbo.reserva(evento_id,creado_por,observaciones)
VALUES (@evento,@usuario,N'Dos micrófonos para la conferencia');
SET @reserva=CONVERT(int,SCOPE_IDENTITY());
INSERT dbo.reserva_detalle(reserva_id,categoria_id,cantidad) VALUES (@reserva,@categoria,2);
EXEC dbo.sp_aprobar_reserva @p_reserva_id=@reserva,@p_usuario_id=@usuario;

SELECT id,numero_solicitud,estado FROM dbo.reserva WHERE id=@reserva;
SELECT ru.*,u.codigo FROM dbo.reserva_unidad ru JOIN dbo.equipo_unidad u ON u.id=ru.unidad_id
WHERE ru.reserva_id=@reserva;

-- La aplicación genera primero el PDF y el QR y luego registra su ruta/token.
INSERT dbo.informe(reserva_id,ruta_pdf,generado_por)
VALUES (@reserva,N'/informes/solicitud.pdf',@usuario);
SELECT id,token_qr,ruta_pdf,CONCAT('EVT-',RIGHT('00000000'+CONVERT(varchar(10),@evento),8)) AS codigo_evento
FROM dbo.informe WHERE reserva_id=@reserva;
-- La aplicación representa token_qr en un QR y envía el correo.

INSERT dbo.movimiento(reserva_id,tipo,tecnico_id,registrado_por,notas)
VALUES (@reserva,'SALIDA',@tecnico,@usuario,N'Equipo entregado completo');
-- Ejecutar al recibir físicamente todo el equipo; no hay devoluciones parciales.
INSERT dbo.movimiento(reserva_id,tipo,tecnico_id,registrado_por,notas)
VALUES (@reserva,'DEVOLUCION',@tecnico,@usuario,N'Equipo devuelto completo');
-- Se finaliza la reserva y se liberan sus unidades. El evento se finaliza cuando
-- ya no le quedan otras reservas aprobadas pendientes de devolución.

-- 3. Cancelación: también cancela reservas pendientes/aprobadas y libera unidades.
-- UPDATE dbo.evento SET estado='CANCELADO' WHERE id=@evento;
-- O cancelar únicamente una reserva:
-- UPDATE dbo.reserva SET estado='CANCELADA' WHERE id=@reserva;

-- 4. Avería: produce alertas si la unidad tiene asignaciones activas futuras.
-- UPDATE dbo.equipo_unidad SET estado='NO_DISPONIBLE' WHERE id=...;
-- SELECT * FROM dbo.alerta WHERE atendida=0;
-- El editor debe resolver la reasignación en la interfaz, dentro de una transacción.

-- 5. Registro explícito de consultas y login por la aplicación.
EXEC dbo.sp_bitacora @p_accion='CONSULTA',@p_entidad=N'equipo_unidad',@p_origen='APP';
EXEC dbo.sp_bitacora @p_accion='LOGIN',@p_entidad=N'usuario',@p_origen='APP';

EXEC sys.sp_set_session_context @key=N'usuario_id',@value=NULL;
EXEC sys.sp_set_session_context @key=N'ip',@value=NULL;
*/
GO

/*
-- 6. Respaldo manual (requiere permiso BACKUP DATABASE en la conexión).
-- No ejecutarlo dentro de BEGIN TRAN de la aplicación.
DECLARE @usuario int=(SELECT id FROM dbo.usuario WHERE email=N'admin@empresa.com'),@archivo nvarchar(255);
EXEC dbo.sp_respaldo_manual @p_usuario_id=@usuario,@p_archivo=@archivo OUTPUT;
SELECT @archivo AS archivo_en_el_servidor;
-- O especifique una carpeta existente en el servidor:
-- SET @archivo=N'C:\Respaldos\ara_inventario_20261129.bak';
-- EXEC dbo.sp_respaldo_manual @usuario,@archivo OUTPUT;

-- Comprobar el archivo físico, sin restaurar ni alterar la base:
RESTORE VERIFYONLY FROM DISK=@archivo WITH CHECKSUM;
SELECT * FROM dbo.respaldo ORDER BY id DESC;
-- Un .bak contiene tablas, datos, índices, vistas, procedimientos y triggers.
-- El registro OK se inserta DESPUÉS del respaldo, por lo que no está en ese .bak.
-- En SSMS: Databases > Restore Database > Device > elegir el archivo .bak.
-- Para validar una restauración use otro nombre de base y rutas de archivos nuevas.
*/
GO

-- 7. Historial y parámetros iniciales. No se modifica ni elimina la bitácora.
SELECT TOP (100) id,fecha_hora,usuario_id,accion,entidad,entidad_id,origen,ip,
                 datos_antes,datos_despues FROM dbo.bitacora ORDER BY id DESC;
SELECT clave,valor FROM dbo.configuracion ORDER BY clave;
GO
