# Especificación de Requisitos de Software (SRS)

### Sistema de Gestión para Tukuman Resto-Bar

Basado en **IEEE 830 / ISO/IEC/IEEE 29148**

| Campo | Valor |
|---|---|
| Nombre del sistema | TukumanApp — Sistema de Gestión de Salón, Cocina y Almacén |
| Proyecto / Curso | Programación Móvil |
| Empresa seleccionada | Tukuman Resto-Bar |
| Representante de la empresa | Eimer Vara Esteban — Gerente General, Tukuman Brothers SAC |
| Rubro | Restaurantes y bares (servicio de alimentos y bebidas) |
| Versión del documento | v1.1 |
| Fecha | 05 / 12 / 2026 |
| Equipo | Penagos Correa, Andrés Felipe · Inche Delgado, Alexander Moises |
| Docente | Mag. Ing. José Antonio Castro Flores |

---

## 1. Introducción

### 1.1 Propósito

Este documento especifica los requisitos del sistema de gestión desarrollado para
el Tukuman Resto-Bar. Está dirigido al equipo de desarrollo, al docente del curso
y al representante de la empresa, y sirve como referencia para verificar que lo
construido corresponde a lo acordado.

### 1.2 Alcance

**TukumanApp** es un sistema con dos clientes, una aplicación Android y una
versión web para el navegador, que cubre el ciclo operativo del local: la toma
del pedido en la mesa, su preparación en cocina, el cobro en caja y el control
del almacén y del personal. Los dos clientes usan la misma base de datos y las
mismas reglas de seguridad, así que trabajan juntos en tiempo real.

**Lo que el sistema hace:**

- Registra las comandas por mesa y las envía a cocina en tiempo real.
- Controla el estado de cada comanda y de cada mesa.
- Calcula el total de la cuenta y registra el cobro.
- Lleva el stock de insumos con su historial de movimientos.
- Administra la carta, el personal y los turnos.
- Entrega reportes operativos del día.
- Ofrece, en la versión web, un dashboard de inicio con los indicadores del día según el rol.

**Lo que el sistema no hace** (fuera del alcance de esta versión):

- No emite comprobantes electrónicos ni se integra con SUNAT.
- No registra el medio de pago (efectivo, Yape, tarjeta).
- No divide cuentas entre varios comensales.
- No descuenta insumos automáticamente al vender un producto.
- No gestiona delivery ni pedidos para llevar.
- No tiene aplicación nativa para iOS; desde un iPhone se usa la versión web.

### 1.3 Definiciones y abreviaturas

| Término | Significado |
|---|---|
| **Comanda** | Pedido de una mesa. Agrupa varios productos y tiene un estado |
| **Detalle de comanda** | Cada línea del pedido: producto, cantidad y precio |
| **Tiquetera** | Pantalla de cocina donde llegan las comandas pendientes |
| **Mozo** | Persona que atiende las mesas y toma los pedidos |
| **Insumo** | Artículo del almacén (pollo, papas, licor) |
| **SRS** | Software Requirements Specification |
| **RF / RNF** | Requisito Funcional / Requisito No Funcional |
| **Firestore** | Base de datos en la nube de Google, orientada a documentos |
| **UID** | Identificador único que Firebase asigna a cada cuenta |

### 1.4 Referencias

- IEEE 830-1998 — Recommended Practice for Software Requirements Specifications
- ISO/IEC/IEEE 29148:2018 — Requirements engineering
- Documentación oficial de Firebase Authentication y Cloud Firestore
- Carta impresa del Tukuman Resto-Bar (44 productos, 5 categorías)
- Entrevista con el representante de la empresa

---

## 2. Descripción general

### 2.1 Perspectiva del producto

El sistema es autónomo: no reemplaza ni se integra con ningún software previo.
Antes del proyecto, el local trabajaba con comandas en papel y cuentas sumadas
a mano.

El personal puede trabajar desde la app Android o desde la versión web,
publicada en GitHub Pages. Las dos leen y escriben en el mismo proyecto de
Firebase: una comanda enviada desde el celular aparece al instante en la cocina
de la web, y al revés.

```mermaid
graph TB
    MZ["Móvil del mozo<br/>App Android"]
    CO["Tablet de cocina<br/>App Android"]
    CA["Móvil de caja<br/>App Android"]
    WB["Computadora o celular<br/>Versión web"]
    FB["Firebase<br/>Authentication · Cloud Firestore<br/>Reglas de seguridad"]
    GH["GitHub Pages<br/>Aloja la versión web"]
    MZ --> FB
    CO --> FB
    CA --> FB
    WB --> FB
    WB -. carga la página .-> GH
```

### 2.2 Funciones del producto

| Módulo | Función principal |
|---|---|
| Inicio | Menú con las pantallas del rol y, en la versión web, dashboard con los indicadores del día |
| Autenticación | Ingreso con correo y contraseña, con rol asociado |
| Comandas | Tomar el pedido y enviarlo a cocina |
| Tiquetera | Ver y avanzar las comandas en preparación |
| Caja | Cobrar cuentas y ver la venta del día |
| Mesas | Registrar mesas y conocer su estado |
| Carta | Administrar productos, precios y categorías |
| Almacén | Controlar stock y registrar movimientos |
| Personal | Registrar empleados y asignar roles |
| Horarios | Asignar turnos al personal |
| Reportes | Resumen operativo del local |

### 2.3 Características de los usuarios

| Rol | Perfil | Conocimiento técnico |
|---|---|---|
| **Administrador** | Dueño o gerente. Acceso total | Bajo |
| **Encargado** | Supervisor de turno. Cobra, controla almacén y ve reportes | Bajo |
| **Mesera** | Atiende mesas y toma pedidos | Bajo |
| **Cocina** | Prepara los pedidos | Bajo |

Ningún usuario tiene formación informática. La interfaz usa el vocabulario del
local (mesa, comanda, mozo, carta) y no términos técnicos.

### 2.4 Restricciones

| # | Restricción |
|---|---|
| C-01 | App: Android 7.0 (API 24) o superior. Versión web: navegador actualizado (Chrome, Edge, Firefox o Safari) |
| C-02 | App en Java, sin frameworks multiplataforma. Versión web en HTML, CSS y JavaScript, sin frameworks ni servidor propio |
| C-03 | Requiere conexión a internet para sincronizar |
| C-04 | Depende del plan gratuito de Firebase (Spark): 50 000 lecturas/día |
| C-05 | Moneda fija en soles peruanos (S/) |
| C-06 | Las cuentas de usuario solo las crea el administrador; no hay registro público |
| C-07 | La versión web se publica como sitio estático en GitHub Pages, por lo que el repositorio debe ser público |

### 2.5 Suposiciones y dependencias

- El local cuenta con wifi en la zona de mesas y en la cocina.
- Cada empleado dispone de un dispositivo Android o de un equipo con navegador, propio o del local.
- El proyecto de Firebase está activo y con las reglas de seguridad publicadas.
- Los precios de la carta se mantienen relativamente estables.

---

## 3. Requisitos específicos

### 3.1 Requisitos funcionales

Prioridad: **Alta** = imprescindible · **Media** = importante · **Baja** = deseable

#### Autenticación y sesión

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-01 | El sistema debe permitir el ingreso con correo y contraseña | Alta | Implementado |
| RF-02 | El sistema debe rechazar cuentas sin ficha de empleado registrada | Alta | Implementado |
| RF-03 | El sistema debe rechazar cuentas marcadas como inactivas | Alta | Implementado |
| RF-04 | El sistema debe recuperar la sesión sin volver a pedir la contraseña si sigue abierta | Media | Implementado |
| RF-05 | El sistema debe permitir cerrar sesión | Alta | Implementado |

#### Control de acceso por rol

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-06 | El menú debe mostrar únicamente las opciones correspondientes al rol | Alta | Implementado |
| RF-07 | Cada pantalla debe verificar el permiso al abrirse | Alta | Implementado |
| RF-08 | El servidor debe validar el rol en cada operación sobre la base de datos | Alta | Implementado |
| RF-09 | Un empleado no debe poder modificar su propio rol | Alta | Implementado |

#### Comandas

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-10 | El mozo debe poder seleccionar una mesa para la comanda | Alta | Implementado |
| RF-11 | El sistema debe ofrecer solo los productos marcados como disponibles | Alta | Implementado |
| RF-12 | El mozo debe poder agregar productos indicando la cantidad | Alta | Implementado |
| RF-13 | Al repetir un producto, el sistema debe sumar la cantidad en vez de duplicar la línea | Media | Implementado |
| RF-14 | El mozo debe poder quitar una línea del pedido antes de enviarlo | Media | Implementado |
| RF-15 | El sistema debe calcular y mostrar el total mientras se arma el pedido | Alta | Implementado |
| RF-16 | El sistema debe pedir confirmación antes de enviar la comanda a cocina | Media | Implementado |
| RF-17 | La comanda y sus líneas deben guardarse de forma atómica | Alta | Implementado |
| RF-18 | Al enviar la comanda, la mesa debe quedar marcada como ocupada | Alta | Implementado |
| RF-19 | El sistema debe registrar qué mozo tomó cada comanda y a qué hora | Alta | Implementado |

#### Cocina (tiquetera)

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-20 | La cocina debe ver las comandas pendientes ordenadas de la más antigua a la más reciente | Alta | Implementado |
| RF-21 | La lista de cocina debe actualizarse sola al llegar una comanda nueva | Alta | Implementado |
| RF-22 | La cocina debe poder marcar una comanda como "en preparación" | Alta | Implementado |
| RF-23 | La cocina debe poder marcar una comanda como "lista" | Alta | Implementado |
| RF-24 | El ticket debe mostrar mesa, mozo, hora y los productos con su cantidad | Alta | Implementado |
| RF-25 | El sistema debe avisar al mozo cuando un pedido esté listo | Media | **Pendiente** |

#### Caja

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-26 | La caja debe ver las cuentas pendientes de cobro con su total | Alta | Implementado |
| RF-27 | La lista de cuentas debe actualizarse sola | Alta | Implementado |
| RF-28 | El sistema debe pedir confirmación antes de cobrar | Media | Implementado |
| RF-29 | Al cobrar, la mesa debe quedar libre y la comanda cerrada | Alta | Implementado |
| RF-30 | El sistema debe registrar quién cobró y a qué hora | Alta | Implementado |
| RF-31 | La caja debe mostrar el total vendido en el día | Alta | Implementado |
| RF-32 | El sistema debe registrar el medio de pago utilizado | Alta | **Pendiente** |
| RF-33 | El sistema debe permitir dividir una cuenta | Baja | **Pendiente** |

#### Mesas

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-34 | El administrador debe poder registrar mesas con número y zona | Alta | Implementado |
| RF-35 | El sistema debe mostrar el estado de cada mesa | Alta | Implementado |
| RF-36 | El sistema debe impedir registrar dos mesas con el mismo número | Media | Implementado |

#### Carta

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-37 | El administrador debe poder registrar productos con nombre, categoría, precio y descripción | Alta | Implementado |
| RF-38 | El administrador debe poder editar y eliminar productos | Alta | Implementado |
| RF-39 | El sistema debe pedir confirmación antes de eliminar un producto | Media | Implementado |
| RF-40 | El sistema debe impedir productos duplicados | Media | Implementado |
| RF-41 | El administrador debe poder marcar un producto como no disponible | Alta | Implementado |
| RF-42 | El sistema debe permitir buscar productos por nombre o categoría | Media | Implementado |
| RF-43 | El administrador debe poder administrar las categorías | Media | Implementado |
| RF-44 | El sistema debe permitir cargar la carta completa del local de una sola vez | Baja | Implementado |

#### Almacén

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-45 | El encargado debe poder registrar insumos con unidad y stock mínimo | Alta | Implementado |
| RF-46 | El encargado debe poder registrar ingresos y salidas de stock | Alta | Implementado |
| RF-47 | El sistema debe avisar qué insumos están agotados o por acabarse | Alta | Implementado |
| RF-48 | El sistema debe guardar el historial de movimientos | Alta | Implementado |
| RF-49 | El sistema debe descontar insumos automáticamente al vender un producto | Media | **Pendiente** |

#### Personal y horarios

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-50 | El administrador debe poder registrar empleados con su rol | Alta | Implementado |
| RF-51 | El registro de un empleado no debe cerrar la sesión del administrador | Alta | Implementado |
| RF-52 | El administrador debe poder activar y desactivar cuentas | Alta | Implementado |
| RF-53 | El administrador debe poder asignar turnos al personal | Media | Implementado |

#### Reportes

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-54 | El sistema debe mostrar un resumen de carta, personal, mesas y comandas | Media | Implementado |
| RF-55 | El sistema debe mostrar los insumos faltantes | Media | Implementado |
| RF-56 | El administrador debe poder consultar el historial de comandas con filtro por estado | Media | Implementado |

#### Versión web y navegación

| ID | Requisito | Prioridad | Estado |
|---|---|:---:|:---:|
| RF-57 | El sistema debe poder usarse desde un navegador web con las mismas cuentas, roles y datos que la app Android | Alta | Implementado |
| RF-58 | Las funciones de cada rol deben reunirse en un menú de navegación: lateral en computadora y barra inferior en celular | Alta | Implementado |
| RF-59 | La pantalla de inicio debe mostrar un dashboard con indicadores en vivo según el rol: venta del día y de la semana, cuentas por cobrar, mesas ocupadas y comandas en cocina | Alta | Implementado |
| RF-60 | El menú debe mostrar contadores en vivo de comandas en cocina, cuentas abiertas e insumos con alerta | Media | Implementado |
| RF-61 | El dashboard debe mostrar el mapa del salón y abrir la comanda de una mesa al tocarla | Media | Implementado |

**Resumen:** 61 requisitos funcionales · 56 implementados (92%) · 5 pendientes

---

### 3.2 Requisitos no funcionales

#### Usabilidad

| ID | Requisito | Criterio de aceptación |
|---|---|---|
| RNF-01 | Enviar una comanda debe tomar pocos pasos | No más de 6 toques para un pedido de un producto |
| RNF-02 | Los textos deben usar el vocabulario del local | Validado con el representante de la empresa |
| RNF-03 | Los botones deben ser cómodos de tocar con prisa | Altura mínima de 54 dp |
| RNF-04 | Las acciones destructivas deben pedir confirmación | Eliminar y cobrar muestran diálogo |
| RNF-05 | Un empleado nuevo debe aprender a tomar comandas sin manual | Menos de 10 minutos de inducción |

#### Rendimiento

| ID | Requisito | Criterio de aceptación |
|---|---|---|
| RNF-06 | Una comanda debe aparecer en cocina casi al instante | Menos de 3 segundos con conexión normal |
| RNF-07 | Las consultas deben pedir solo los datos que se muestran | Ninguna pantalla descarga una colección completa |
| RNF-08 | El coste de operación no debe crecer con la historia del local | Consultas con filtro y límite |

#### Seguridad

| ID | Requisito | Criterio de aceptación |
|---|---|---|
| RNF-09 | Las contraseñas no deben almacenarse en el proyecto | Las gestiona Firebase Authentication |
| RNF-10 | Los permisos deben validarse en el servidor | Reglas de Firestore por rol |
| RNF-11 | Una cuenta sin ficha de empleado no debe tener acceso | Verificado al iniciar sesión y en las reglas |
| RNF-12 | El historial de movimientos de almacén no debe poder alterarse | Las reglas prohíben la modificación |

#### Fiabilidad

| ID | Requisito | Criterio de aceptación |
|---|---|---|
| RNF-13 | No deben quedar comandas sin productos | Escritura en lote atómico |
| RNF-14 | La app no debe cerrarse al abrir una pantalla sin permiso | Verificación al entrar y guarda de ciclo de vida |
| RNF-15 | La app debe seguir mostrando datos si se pierde la conexión | Caché local de Firestore |

#### Mantenibilidad

| ID | Requisito | Criterio de aceptación |
|---|---|---|
| RNF-16 | El formato de los montos debe estar centralizado | Una sola clase `Dinero` |
| RNF-17 | El código debe estar comentado en español | Comentarios que explican el porqué |
| RNF-18 | El análisis estático no debe reportar errores | `lintDebug` sin errores |

#### Portabilidad

| ID | Requisito | Criterio de aceptación |
|---|---|---|
| RNF-19 | La versión web debe adaptarse a celular, tablet y computadora | Sin desplazamiento horizontal desde 360 px de ancho |
| RNF-20 | La versión web no debe requerir un servidor propio | Sitio estático en GitHub Pages; los datos van directo a Firebase |

---

### 3.3 Interfaces externas

| Tipo | Descripción |
|---|---|
| **Usuario** | App Android: interfaz táctil, pantallas de 5" a 10". Versión web: menú lateral en computadora y barra inferior en celular. Las dos usan la paleta tomada del logo del local |
| **Hardware** | Dispositivo Android con API 24+ o cualquier equipo con un navegador actualizado; conexión wifi o datos |
| **Software** | Firebase Authentication (correo/contraseña) y Cloud Firestore, con el SDK de Android y el SDK web. GitHub Pages aloja la versión web |
| **Comunicación** | HTTPS contra los servidores de Firebase |

---

## 4. Modelo de datos

Nueve colecciones en Cloud Firestore:

| Colección | Contenido | Campos principales |
|---|---|---|
| `empleados` | Ficha de cada trabajador. El id es el UID de Firebase | nombre, correo, rol, activo |
| `productos` | Carta del local | nombre, categoria, precio, descripcion, disponible |
| `categorias` | Secciones de la carta | nombre |
| `mesas` | Mesas del salón | numero, capacidad, zona, estado |
| `comandas` | Cabecera del pedido | mesa, mesaId, mozo, mozoId, estado, total, fecha, fechaCobro |
| `detalle_comanda` | Líneas del pedido | comandaId, productoId, nombre, cantidad, precio, subtotal |
| `almacen` | Insumos | nombre, tipo, unidad, stock, stockMinimo |
| `movimientos` | Historial de almacén | insumoId, nombre, tipo, cantidad, motivo, usuario, fecha |
| `turnos` | Horarios del personal | empleadoId, nombre, rol, dia, horaInicio, horaFin |

### Estados de una comanda

```mermaid
graph LR
    A([ENVIADA]) --> B([EN COCINA]) --> C([LISTA]) --> D([COBRADA])
```

### Estados de una mesa

```mermaid
graph LR
    L([LIBRE]) -- se le envía una comanda --> O([OCUPADA])
    O -- se cobra la cuenta --> L
```

---

## 5. Matriz de permisos

La misma matriz rige en la app Android y en la versión web. Las reglas de
Firestore la aplican en el servidor para las dos.

| Pantalla | Administrador | Encargado | Mesera | Cocina |
|---|:---:|:---:|:---:|:---:|
| Inicio (dashboard) | ✓ | ✓ | ✓ | ✓ |
| Nueva comanda | ✓ | ✓ | ✓ | |
| Tiquetera | ✓ | | | ✓ |
| Caja | ✓ | ✓ | | |
| Historial de comandas | ✓ | ✓ | | |
| Mesas | ✓ | ✓ | | |
| Almacén | ✓ | ✓ | | |
| Movimientos | ✓ | ✓ | | |
| Horarios | ✓ | ✓ | | |
| Reportes | ✓ | ✓ | | |
| Ver productos | ✓ | ✓ | | |
| Registrar / editar productos | ✓ | | | |
| Categorías | ✓ | | | |
| Cargar carta | ✓ | | | |
| Personal | ✓ | | | |
| Registrar empleado | ✓ | | | |

---

## 6. Verificación

| RF | Prueba | Resultado esperado |
|---|---|---|
| RF-02 | Ingresar con una cuenta de Firebase sin ficha en `empleados` | Acceso denegado con mensaje |
| RF-07 | Abrir la caja con un usuario de cocina | La pantalla se cierra con aviso |
| RF-09 | Intentar cambiar el propio rol desde la base de datos | Las reglas lo rechazan |
| RF-13 | Agregar dos veces el mismo producto al pedido | Una sola línea, con la cantidad sumada |
| RF-17 | Cortar la conexión al enviar una comanda | O se guarda completa o no se guarda |
| RF-21 | Enviar una comanda desde otro dispositivo | Aparece en cocina sin pulsar nada |
| RF-29 | Cobrar una cuenta | La mesa pasa a libre y sale de la lista |
| RF-31 | Cobrar dos comandas | El total del día suma ambas |
| RF-47 | Dejar un insumo por debajo de su mínimo | Aparece marcado como por acabarse |
| RF-57 | Entrar en la versión web con la cuenta de una mesera | Ve solo Inicio y Nueva comanda; si escribe la dirección de Caja, vuelve al inicio con un aviso |
| RF-58 | Abrir la versión web en un celular | El menú pasa a una barra inferior y no hay desplazamiento horizontal |
| RF-59 | Cobrar una cuenta en la app Android con el dashboard web abierto | La venta de hoy sube sola, sin recargar la página |

---

## 7. Pendientes y evolución

| RF | Funcionalidad | Motivo |
|---|---|---|
| RF-32 | Medio de pago | Requisito detectado en la entrevista con el gerente |
| RF-49 | Descuento automático de almacén | Necesita definir recetas por producto |
| RF-25 | Aviso de pedido listo al mozo | Requiere notificaciones push |
| RF-33 | División de cuentas | Implica rediseñar el modelo de comandas |
| — | Comprobante electrónico SUNAT | Por confirmar si es obligatorio para el local |

---

## 8. Control de versiones

| Versión | Fecha | Cambios | Autor |
|---|---|---|---|
| v1.0 | 28/11/2026 | Versión inicial | Penagos Correa, Andrés Felipe · Inche Delgado, Alexander Moises |
| v1.1 | 05/12/2026 | Versión web (RF-57 a RF-61, RNF-19, RNF-20) y campos corregidos en el modelo de datos | Penagos Correa, Andrés Felipe · Inche Delgado, Alexander Moises |
