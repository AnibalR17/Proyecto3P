# Proyecto3P — Paleta de colores

Paleta importada de `D:\Desarrollo\Sistema_ERP-EquipoZAACC` como referencia visual para este proyecto.

Los valores provienen de `Presentacion/ProductoEstilo.cs`. Su aplicación a controles y botones se define en `Presentacion/TemaAplicacion.cs` y `Presentacion/EstiloBotones.cs`; el `README.md` del proyecto de origen describe el estándar visual.

## Tema claro

Fondos blancos y gris azulado, acciones azules y texto oscuro. Tema predeterminado.

| Nombre en origen | Uso | HEX | RGB |
| --- | --- | --- | --- |
| `Fondo` | Fondo del área principal y filas alternas | `#F4F7FB` | 244, 247, 251 |
| `Superficie` | Tarjetas, tablas y botones secundarios | `#FFFFFF` | 255, 255, 255 |
| `Lateral` | Navegación lateral y cabeceras | `#FFFFFF` | 255, 255, 255 |
| `Campo` | Campos de entrada editables | `#FFFFFF` | 255, 255, 255 |
| `Suave` | Franjas informativas, encabezados de tablas y campos de solo lectura | `#E8EEF5` | 232, 238, 245 |
| `Acento` | Fondo de acciones principales y texto de botones secundarios | `#1D4ED8` | 29, 78, 216 |
| `TextoAcento` | Texto destacado y enlaces | `#1D4ED8` | 29, 78, 216 |
| `AcentoHover` | Acción principal al pasar el puntero o presionarla | `#1E40AF` | 30, 64, 175 |
| `Seleccion` | Fondo de navegación, filas y opciones seleccionadas | `#DBEAFE` | 219, 234, 254 |
| `TextoSeleccion` | Texto de los elementos seleccionados | `#1E3A8A` | 30, 58, 138 |
| `Borde` | Bordes y separadores | `#B8C5D6` | 184, 197, 214 |
| `FondoDeshabilitado` | Fondo de botones deshabilitados | `#E2E8F0` | 226, 232, 240 |
| `TextoDeshabilitado` | Texto de controles deshabilitados | `#475569` | 71, 85, 105 |
| `Exito` | Mensajes de éxito | `#006400` | 0, 100, 0 |
| `Error` | Mensajes de error y validación | `#B22222` | 178, 34, 34 |
| `TextoSecundario` | Descripciones y texto secundario | `#475569` | 71, 85, 105 |
| `Texto` | Texto principal | `#1F2937` | 31, 41, 55 |

## Tema oscuro


Fondos grises oscuros, acciones azules y texto claro. Inspirado en VS Code Dark Modern.

| Nombre en origen | Uso | HEX | RGB |
| --- | --- | --- | --- |
| `Fondo` | Fondo del área principal y filas alternas | `#1F1F1F` | 31, 31, 31 |
| `Superficie` | Tarjetas, tablas y botones secundarios | `#252526` | 37, 37, 38 |
| `Lateral` | Navegación lateral y cabeceras | `#181818` | 24, 24, 24 |
| `Campo` | Campos de entrada editables | `#313131` | 49, 49, 49 |
| `Suave` | Franjas informativas, encabezados de tablas y campos de solo lectura | `#2B2B2B` | 43, 43, 43 |
| `Acento` | Fondo de acciones principales | `#0078D4` | 0, 120, 212 |
| `TextoAcento` | Texto destacado y enlaces | `#4DAAFC` | 77, 170, 252 |
| `AcentoHover` | Acción principal al pasar el puntero o presionarla | `#026EC1` | 2, 110, 193 |
| `Seleccion` | Fondo de navegación, filas y opciones seleccionadas | `#264F78` | 38, 79, 120 |
| `TextoSeleccion` | Texto de los elementos seleccionados | `#FFFFFF` | 255, 255, 255 |
| `Borde` | Bordes y separadores | `#3C3C3C` | 60, 60, 60 |
| `FondoDeshabilitado` | Fondo de botones deshabilitados | `#2D2D2D` | 45, 45, 45 |
| `TextoDeshabilitado` | Texto de controles deshabilitados | `#A0A0A0` | 160, 160, 160 |
| `Exito` | Mensajes de éxito | `#89D185` | 137, 209, 133 |
| `Error` | Mensajes de error y validación | `#F85149` | 248, 81, 73 |
| `TextoSecundario` | Descripciones y texto secundario | `#9D9D9D` | 157, 157, 157 |
| `Texto` | Texto principal y texto de botones secundarios | `#CCCCCC` | 204, 204, 204 |

## Uso de los colores

- **Botón principal:** fondo `Acento` y texto blanco (`#FFFFFF`, RGB 255, 255, 255) en ambos temas; al pasar el puntero o presionarlo utiliza `AcentoHover`.
- **Botón secundario:** fondo `Superficie`, borde `Borde` y texto `Acento` en tema claro o `Texto` en tema oscuro. Al pasar el puntero o presionarlo utiliza el fondo `Seleccion`.
- **Navegación:** fondo `Lateral` y texto `Texto`; la opción activa utiliza `Seleccion` y `TextoSeleccion`.
- **Botón deshabilitado:** fondo `FondoDeshabilitado`, texto `TextoDeshabilitado` y borde `Borde`.
- **Tablas:** fondo `Superficie`, filas alternas `Fondo`, encabezados `Suave`, bordes `Borde` y selección con `Seleccion` y `TextoSeleccion`.
- **Campos:** fondo `Campo` para entradas editables y `Suave` para campos de texto de solo lectura.
- **Mensajes:** usar `Exito` o `Error` acompañados de texto que explique el estado.
