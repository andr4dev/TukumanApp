# Trazabilidad de requerimientos funcionales y diagramas UML

### Tukuman Resto-Bar — TukumanApp

| Campo | Valor |
|---|---|
| Curso y sección | Programación Móvil |
| Docente | Mag. Ing. José Antonio Castro Flores |
| Equipo | Penagos Correa, Andrés Felipe · Inche Delgado, Alexander Moises |
| Empresa | Tukuman Resto-Bar |
| Representante | Eimer Vara Esteban — Gerente General, Tukuman Brothers SAC |
| Proceso planteado | Gestión de comandas, cobro y almacén |
| Fecha | 28 / 11 / 2026 |

> Los siete diagramas se elaboraron con **Mermaid**. En la versión Word se
> incluyen ya renderizados como imagen; en esta versión Markdown se muestra el
> código fuente de cada uno, que GitHub y VS Code dibujan automáticamente.

---

## 1. El proceso con problemática

### 1.1 Situación encontrada

El Tukuman Resto-Bar gestionaba sus pedidos en papel. El mozo anotaba la comanda
en una libreta, la llevaba físicamente a la cocina y conservaba una copia para
sumar la cuenta al final.

| # | Problema detectado | Consecuencia |
|---|---|---|
| P-01 | La comanda viajaba en papel hasta la cocina | Pedidos traspapelados sin poder saber cuáles |
| P-02 | Cocina no sabía qué pedido llegó primero | Platos servidos fuera de orden |
| P-03 | La cuenta se sumaba a mano | Errores de cobro |
| P-04 | El mozo iba a cocina a preguntar si estaba listo | Tiempo perdido en el salón |
| P-05 | El stock se anotaba cuando alguien se acordaba | Quiebres de stock en plena noche |
| P-06 | No se sabía la venta hasta cerrar y contar | Sin control durante el servicio |
| P-07 | Cualquiera podía ver y tocar cualquier dato | Sin trazabilidad de quién hizo qué |

### 1.2 Delimitación

**Dentro del alcance:** toma del pedido, preparación, cobro, mesas, carta,
almacén, personal, turnos y reportes operativos.

**Fuera del alcance:** facturación electrónica, contabilidad, nómina, delivery,
reservas y fidelización de clientes.

---

## 2. Matriz de trazabilidad

Cada requisito se rastrea desde el problema que lo origina hasta el código que
lo implementa y la prueba que lo verifica.

### 2.1 Autenticación y control de acceso

| RF | Requisito | Origen | Caso de uso | Clase / archivo | Verificación |
|---|---|---|---|---|---|
| RF-01 | Ingreso con correo y contraseña | P-07 | CU-01 | `MainActivity.java` | Ingreso correcto |
| RF-02 | Rechazar cuentas sin ficha | P-07 | CU-01 | `Sesion.java:88` | Cuenta sin ficha es rechazada |
| RF-03 | Rechazar cuentas inactivas | P-07 | CU-01 | `Sesion.java:99` | Cuenta inactiva es rechazada |
| RF-04 | Recuperar sesión abierta | — | CU-01 | `Sesion.recuperar()` | Reabrir no pide contraseña |
| RF-05 | Cerrar sesión | P-07 | CU-02 | `HomeActivity.volverAlLogin()` | Vuelve al login |
| RF-06 | Menú según el rol | P-07 | CU-03 | `HomeActivity.acomodarSegunElRol()` | Cada rol ve lo suyo |
| RF-07 | Verificar permiso al abrir pantalla | P-07 | CU-03 | `PantallaBase.exigir()` | Pantalla ajena se cierra |
| RF-08 | Validar rol en el servidor | P-07 | CU-03 | `firestore.rules` | Operación ajena es denegada |
| RF-09 | No poder cambiar el rol propio | P-07 | CU-03 | `firestore.rules` → `empleados` | Escritura denegada |

### 2.2 Comandas

| RF | Requisito | Origen | Caso de uso | Clase / archivo | Verificación |
|---|---|---|---|---|---|
| RF-10 | Seleccionar mesa | P-01 | CU-04 | `NuevaComandaActivity.cargarMesas()` | Lista de mesas visible |
| RF-11 | Solo productos disponibles | P-05 | CU-04 | `NuevaComandaActivity.cargarProductos()` | Agotado no aparece |
| RF-12 | Agregar producto con cantidad | P-01 | CU-04 | `agregarAlPedido()` | Línea añadida |
| RF-13 | Sumar cantidad si se repite | P-03 | CU-04 | `agregarAlPedido()` | Una sola línea |
| RF-14 | Quitar línea del pedido | P-01 | CU-04 | `preguntarSiQuita()` | Línea eliminada |
| RF-15 | Calcular el total | P-03 | CU-04 | `calcularTotal()` + `Dinero` | Total correcto |
| RF-16 | Confirmar antes de enviar | P-01 | CU-05 | `confirmarEnvio()` | Aparece el diálogo |
| RF-17 | Guardado atómico | P-01 | CU-05 | `enviarComanda()` → `WriteBatch` | Sin comandas vacías |
| RF-18 | Marcar la mesa ocupada | P-01 | CU-05 | `enviarComanda()` | Mesa pasa a ocupada |
| RF-19 | Registrar mozo y hora | P-07 | CU-05 | `enviarComanda()` | Campos guardados |

### 2.3 Cocina

| RF | Requisito | Origen | Caso de uso | Clase / archivo | Verificación |
|---|---|---|---|---|---|
| RF-20 | Orden por antigüedad | P-02 | CU-06 | `TiqueteraActivity.ordenarPorHora()` | La más antigua arriba |
| RF-21 | Actualización automática | P-01, P-04 | CU-06 | `escucharComandas()` | Llega sin pulsar nada |
| RF-22 | Marcar en preparación | P-02 | CU-07 | `cambiarEstado()` | Estado EN COCINA |
| RF-23 | Marcar lista | P-02 | CU-07 | `cambiarEstado()` | Estado LISTA |
| RF-24 | Datos del ticket | P-02 | CU-06 | `TicketAdapter.java` | Mesa, mozo, hora, productos |
| RF-25 | Avisar al mozo | P-04 | CU-08 | **No implementado** | — |

### 2.4 Caja

| RF | Requisito | Origen | Caso de uso | Clase / archivo | Verificación |
|---|---|---|---|---|---|
| RF-26 | Ver cuentas pendientes | P-03 | CU-09 | `CajaActivity.cuentasAbiertas()` | Lista con totales |
| RF-27 | Actualización automática | P-03 | CU-09 | `escucharCuentas()` | Se actualiza sola |
| RF-28 | Confirmar antes de cobrar | P-03 | CU-10 | `confirmarCobro()` | Aparece el diálogo |
| RF-29 | Cerrar cuenta y liberar mesa | P-03 | CU-10 | `cerrarCuenta()` | Mesa libre |
| RF-30 | Registrar quién cobró | P-07 | CU-10 | `cerrarCuenta()` | Campos guardados |
| RF-31 | Venta del día | P-06 | CU-09 | `cargarVentaDelDia()` | Total correcto |
| RF-32 | Medio de pago | P-06 | CU-10 | **No implementado** | — |
| RF-33 | Dividir cuenta | P-03 | CU-11 | **No implementado** | — |

### 2.5 Mesas, carta, almacén, personal

| RF | Requisito | Origen | Caso de uso | Clase / archivo |
|---|---|---|---|---|
| RF-34 a RF-36 | Gestión de mesas | P-01 | CU-12 | `MesasActivity.java` |
| RF-37 a RF-44 | Gestión de la carta | P-05 | CU-13 | `ProductoActivity`, `EditarProductoActivity`, `ListaProductosActivity`, `CategoriaActivity`, `CartaActivity` |
| RF-45 a RF-48 | Gestión de almacén | P-05 | CU-14 | `AlmacenActivity`, `MovimientosActivity` |
| RF-49 | Descuento automático | P-05 | CU-15 | **No implementado** |
| RF-50 a RF-53 | Personal y turnos | P-07 | CU-16 | `PersonalActivity`, `RegistrarEmpleadoActivity`, `HorariosActivity` |
| RF-54 a RF-56 | Reportes | P-06 | CU-17 | `ReportesActivity`, `ComandasActivity` |

### 2.6 Cobertura

| Origen | Requisitos | Implementados | Cobertura |
|---|:---:|:---:|:---:|
| P-01 Comanda en papel | 9 | 9 | 100% |
| P-02 Orden de preparación | 4 | 4 | 100% |
| P-03 Cuenta a mano | 7 | 6 | 86% |
| P-04 Mozo va a preguntar | 2 | 1 | 50% |
| P-05 Stock sin control | 6 | 5 | 83% |
| P-06 Venta desconocida | 4 | 3 | 75% |
| P-07 Sin trazabilidad | 11 | 11 | 100% |
| **Total** | **56** | **51** | **91%** |

---

## 3. Diagramas UML

### 3.1 Casos de uso

```mermaid
graph LR
    subgraph actores[" "]
        MZ([Mesera])
        CO([Cocina])
        EN([Encargado])
        AD([Administrador])
    end

    subgraph sistema["Sistema TukumanApp"]
        CU01[CU-01 Iniciar sesión]
        CU04[CU-04 Armar pedido]
        CU05[CU-05 Enviar a cocina]
        CU06[CU-06 Ver tiquetera]
        CU07[CU-07 Avanzar comanda]
        CU09[CU-09 Ver cuentas]
        CU10[CU-10 Cobrar]
        CU12[CU-12 Gestionar mesas]
        CU13[CU-13 Gestionar carta]
        CU14[CU-14 Gestionar almacén]
        CU16[CU-16 Gestionar personal]
        CU17[CU-17 Ver reportes]
    end

    MZ --> CU01
    MZ --> CU04
    MZ --> CU05

    CO --> CU01
    CO --> CU06
    CO --> CU07

    EN --> CU01
    EN --> CU09
    EN --> CU10
    EN --> CU12
    EN --> CU14
    EN --> CU17

    AD --> CU13
    AD --> CU16
    AD --> CU17

    CU05 -.incluye.-> CU04
    CU10 -.incluye.-> CU09
```

> El **Administrador** hereda todos los casos de uso del Encargado y de la Mesera.
> Se omiten las flechas para no saturar el diagrama.

---

### 3.2 Diagrama de clases

```mermaid
classDiagram
    class Empleado {
        -String id
        -String nombre
        -String correo
        -String rol
        -boolean activo
        +esAdmin() boolean
        +administra() boolean
        +atiendeMesas() boolean
        +manejaCaja() boolean
        +trabajaEnCocina() boolean
        +tieneRolConocido() boolean
    }

    class Comanda {
        -String id
        -int mesa
        -String mesaId
        -String mozo
        -String mozoId
        -String estado
        -double total
        -Date fecha
        -Date fechaCobro
        +getHora() String
    }

    class DetalleComanda {
        -String id
        -String comandaId
        -String productoId
        -String nombre
        -int cantidad
        -double precio
        +getSubtotal() double
    }

    class Producto {
        -String id
        -String nombre
        -String categoria
        -double precio
        -String descripcion
        -boolean disponible
    }

    class Mesa {
        -String id
        -int numero
        -String zona
        -String estado
    }

    class Insumo {
        -String id
        -String nombre
        -String unidad
        -double stock
        -double stockMinimo
        +estaAgotado() boolean
        +estaPorAgotarse() boolean
    }

    class Movimiento {
        -String id
        -String insumoId
        -String tipo
        -double cantidad
        -Date fecha
    }

    class Turno {
        -String id
        -String empleadoId
        -Date fecha
        -String horaInicio
        -String horaFin
    }

    class Dinero {
        <<utilidad>>
        +soles(double) String
        +numero(double) String
    }

    class Sesion {
        <<estatico>>
        -Empleado empleado
        +recuperar(Oyente) void
        +buscarFicha(usuario, Oyente) void
        +esAdmin() boolean
    }

    Comanda "1" *-- "muchos" DetalleComanda : contiene
    Comanda "muchos" --> "1" Mesa : ocupa
    Comanda "muchos" --> "1" Empleado : tomada por
    DetalleComanda "muchos" --> "1" Producto : referencia
    Movimiento "muchos" --> "1" Insumo : afecta
    Turno "muchos" --> "1" Empleado : asignado a
    Sesion --> Empleado : mantiene
```

---

### 3.3 Secuencia — Enviar una comanda a cocina (CU-05)

```mermaid
sequenceDiagram
    actor Mozo
    participant NC as NuevaComandaActivity
    participant FS as Firestore
    participant TQ as TiqueteraActivity
    actor Cocina

    Mozo->>NC: Selecciona mesa y productos
    NC->>NC: calcularTotal()
    Mozo->>NC: Pulsa Enviar
    NC->>Mozo: Pide confirmación
    Mozo->>NC: Confirma

    Note over NC,FS: Un solo lote: o entra todo o no entra nada
    NC->>FS: batch.set(comanda)
    NC->>FS: batch.set(detalle × N)
    NC->>FS: batch.update(mesa → OCUPADA)
    NC->>FS: commit()

    FS-->>NC: Confirmación
    NC->>Mozo: "Comanda enviada a cocina"

    Note over FS,TQ: Suscripción activa en cocina
    FS-->>TQ: Cambio en la consulta
    TQ->>TQ: mostrarTickets()
    TQ-->>Cocina: El ticket aparece solo
```

---

### 3.4 Secuencia — Cobrar una cuenta (CU-10)

```mermaid
sequenceDiagram
    actor Encargado
    participant CA as CajaActivity
    participant FS as Firestore

    Encargado->>CA: Toca una cuenta
    CA->>Encargado: Muestra total y pide confirmación
    Encargado->>CA: Confirma

    alt La comanda guarda mesaId
        CA->>CA: Usa el documento directo de la mesa
    else Comanda antigua, solo número
        CA->>FS: Busca la mesa por número
        FS-->>CA: Referencia
    end

    CA->>FS: batch.update(comanda → COBRADA, fechaCobro)
    CA->>FS: batch.update(mesa → LIBRE)
    CA->>FS: commit()

    FS-->>CA: Confirmación
    FS-->>CA: La cuenta sale de la consulta
    CA->>CA: Recalcula la venta del día
    CA-->>Encargado: "Mesa N cobrada"
```

---

### 3.5 Estados de una comanda

```mermaid
stateDiagram-v2
    [*] --> ENVIADA : el mozo la envía

    ENVIADA --> EN_COCINA : cocina empieza a prepararla
    EN_COCINA --> LISTA : cocina la marca lista
    LISTA --> COBRADA : la caja cobra

    ENVIADA --> COBRADA : cobro directo (bebidas)

    COBRADA --> [*]

    note right of ENVIADA
        Visible en la tiquetera
        y en la caja
    end note

    note right of LISTA
        Sale de cocina
        pero sigue pendiente de cobro
    end note
```

---

### 3.6 Estados de una mesa

```mermaid
stateDiagram-v2
    [*] --> LIBRE : el administrador la registra
    LIBRE --> OCUPADA : se le envía una comanda
    OCUPADA --> LIBRE : se cobra la cuenta
```

---

### 3.7 Arquitectura de componentes

```mermaid
graph TB
    subgraph app["Aplicación Android"]
        subgraph vista["Capa de pantallas"]
            PB[PantallaBase<br/>permisos + ciclo de vida]
            ACT[18 Activities]
            ADP[Adaptadores de lista]
        end

        subgraph logica["Capa de apoyo"]
            SES[Sesion<br/>rol en memoria]
            DET[DetalleComandas<br/>carga por tandas]
            DIN[Dinero<br/>formato de montos]
        end

        subgraph modelo["Modelo"]
            MOD[Empleado · Comanda · DetalleComanda<br/>Producto · Mesa · Insumo · Movimiento · Turno]
        end
    end

    subgraph firebase["Firebase"]
        AUTH[Authentication]
        FS[(Cloud Firestore<br/>9 colecciones)]
        REG[Reglas de seguridad<br/>validación por rol]
    end

    ACT --> PB
    ACT --> ADP
    ACT --> SES
    ACT --> DET
    ADP --> DIN
    ACT --> MOD
    SES --> AUTH
    ACT --> FS
    DET --> FS
    FS --> REG
    REG --> AUTH
```

---

## 4. Decisiones de diseño

| Decisión | Alternativa descartada | Motivo |
|---|---|---|
| Suscripciones en vivo en cocina y caja | Consultar al pulsar un botón | La cocina no mira la pantalla si no hay nada que la llame |
| Validar el rol en las reglas de Firestore | Solo ocultar botones en la app | Esconder un botón no impide hablar con la base de datos |
| Escritura en lote atómico | Guardar cabecera y luego líneas | Evita comandas sin productos si falla la red |
| Guardar `mesaId` en la comanda | Buscar la mesa por su número | Dos mesas con el mismo número rompían el cobro |
| Clase base `PantallaBase` | Repetir el control en cada Activity | El control faltaba en 7 pantallas |
| Clase `Dinero` centralizada | `String.format` en cada pantalla | Sin Locale, el separador decimal cambiaba según el teléfono |
| Consultas con filtro y límite | Descargar la colección y filtrar en el móvil | El coste crecía con la historia del local |

---

## 5. Pendientes

| RF | Funcionalidad | Esfuerzo | Bloqueo |
|---|---|---|---|
| RF-32 | Medio de pago | Bajo | Confirmar con el gerente qué medios acepta |
| RF-25 | Aviso de pedido listo | Medio | Decidir entre pantalla propia o notificación push |
| RF-49 | Descuento automático de almacén | Alto | Hace falta definir las recetas de cada producto |
| RF-33 | División de cuentas | Alto | Implica rediseñar el modelo de comandas |
