# TukumanApp

Sistema de gestión de salón, cocina y almacén para el **Tukuman Resto-Bar**.
Proyecto de la materia Programación Móvil.

La aplicación conecta al mozo, la cocina y la caja: la comanda que se toma en la
mesa aparece en la pantalla de cocina en segundos, y se cobra sin volver a
escribirla.

**Versión web:** https://andr4dev.github.io/TukumanApp/app/ — el mismo sistema
en el navegador, con menú lateral y un dashboard de inicio. Usa la misma base
de Firebase que la app Android, así que las dos trabajan juntas en tiempo real.

## Tecnologías

- Java
- Android (Activity + layouts XML), minSdk 24
- Firebase Authentication (ingreso del personal, con rol)
- Cloud Firestore (base de datos en tiempo real)
- Reglas de seguridad de Firestore (permisos validados en el servidor)

## Roles

Cada empleado entra con su cuenta y ve solo las pantallas de su puesto.

| Pantalla | Administrador | Encargado | Mesera | Cocina |
|---|:---:|:---:|:---:|:---:|
| Nueva comanda | ✓ | ✓ | ✓ | |
| Tiquetera (cocina) | ✓ | | | ✓ |
| Caja | ✓ | ✓ | | |
| Comandas, Mesas, Almacén, Movimientos, Horarios, Reportes | ✓ | ✓ | | |
| Ver productos | ✓ | ✓ | | |
| Registrar/editar productos, Categorías, Carta, Personal | ✓ | | | |

## Funcionalidades

**Salón y cocina**
- Tomar la comanda por mesa, con el total calculado mientras se arma
- Envío a cocina en una sola escritura atómica
- Tiquetera en tiempo real: los tickets llegan solos, sin pulsar nada
- Estados de la comanda: ENVIADA → EN COCINA → LISTA → COBRADA
- Estado de cada mesa: libre u ocupada, actualizado al enviar y al cobrar

**Caja**
- Cuentas por cobrar en vivo y venta del día
- Al cobrar se cierra la comanda y la mesa queda libre
- Registro de quién cobró y a qué hora

**Almacén**
- Insumos con unidad, stock y stock mínimo
- Avisos de agotado y por acabarse
- Historial de movimientos, que no se puede alterar

**Administración**
- Carta: productos, categorías, precios y disponibilidad
- Personal: alta de empleados con su rol, y cuentas que se pueden desactivar
- Horarios y turnos
- Reportes operativos

## Versión web

`web/app/` es el sistema completo para el navegador: una sola página en
JavaScript, sin compilar, que usa el SDK web de Firebase contra el mismo
proyecto y las mismas reglas que la app Android.

- **Menú lateral** con las pantallas agrupadas en Atención, Operación y
  Administración. Cada rol ve solo las suyas, igual que en Android. En el
  celular el menú pasa a una barra inferior con las opciones del puesto.
- **Dashboard de inicio** según el rol: venta del día y de la semana, cuentas
  por cobrar, mapa del salón, comandas en curso con su tiempo de espera, lo más
  pedido hoy y alertas del almacén. Todo se actualiza solo.
- **Contadores en vivo** en el menú: tickets en cocina, cuentas abiertas e
  insumos con alerta.
- Tiquetera de cocina en dos columnas con aviso sonoro opcional, caja con las
  cobradas del día, historial con filtros, tablero semanal de horarios y
  reportes imprimibles.

Se publica con `bash web/publicar.sh`. Detalles en
[`web/DESPLIEGUE.md`](web/DESPLIEGUE.md).

## Estructura del proyecto

```
app/src/main/java/com/alexander/tukumanapp/
    model/          Empleado, Comanda, DetalleComanda, Producto, Mesa,
                    Insumo, Movimiento, Turno, Categoria, Dinero
    PantallaBase    control de permisos y ciclo de vida, común a todas
    Sesion          empleado conectado y su rol
    DetalleComandas carga de líneas de comanda por tandas
    *Activity       las 18 pantallas
    *Adapter        adaptadores de las listas

app/src/main/res/layout/    los diseños de cada pantalla
firestore.rules             reglas de seguridad del servidor
docs/                       SRS, trazabilidad y diagramas UML (Word y Markdown)
docs/diagramas/             los diagramas exportados como PNG
web/                        landing informativa del proyecto
web/app/                    sistema de gestión en versión web
capturas/                   imágenes de la aplicación corriendo
```

## Documentación

Los dos documentos del curso están en Word, con el formato de la facultad, y
también en Markdown para leerlos en GitHub.

| Documento | Contenido | Entrega |
|---|---|---|
| Especificación de requisitos (IEEE 830 / ISO/IEC/IEEE 29148) | 61 RF, 20 RNF, modelo de datos, matriz de permisos y plan de verificación | [`docs/SRS-TukumanApp.docx`](docs/SRS-TukumanApp.docx) · [`.md`](docs/SRS-TukumanApp.md) |
| Trazabilidad y diagramas UML | 7 problemas, matriz RF → caso de uso → código → prueba, y 7 diagramas | [`docs/Trazabilidad-y-UML-TukumanApp.docx`](docs/Trazabilidad-y-UML-TukumanApp.docx) · [`.md`](docs/trazabilidad-y-uml.md) |
| Despliegue de la web | Cómo publicar la landing y el sistema web | [`web/DESPLIEGUE.md`](web/DESPLIEGUE.md) |

Los diagramas se escriben en Mermaid dentro de los `.md` y se exportan a
`docs/diagramas/` como PNG, que es lo que se incrusta en los Word y lo que se
puede pegar en las diapositivas.

## Cómo ejecutar el proyecto

1. Abrir el proyecto en Android Studio.
2. Esperar que Gradle termine de sincronizar.
3. Conectar un celular o abrir un emulador.
4. Presionar Run.

Por línea de comandos:

```
gradlew.bat :app:assembleDebug     genera el APK
gradlew.bat :app:installDebug      lo instala en el dispositivo conectado
gradlew.bat :app:lintDebug         análisis estático
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Puesta en marcha de Firebase

Sin esto la aplicación compila pero no se puede usar.

1. **Publicar las reglas.** Copiar `firestore.rules` en la consola de Firebase:
   *Firestore Database → Reglas → Publicar*.

2. **Crear la cuenta del administrador.** Antes de publicar las reglas hay que
   asegurarse de que exista su ficha, o nadie podrá entrar:

   - En *Authentication*, crear el usuario con correo y contraseña.
   - En *Firestore*, crear el documento `empleados/{uid}` con los campos:
     ```
     nombre:  "Nombre del administrador"
     correo:  "correo@ejemplo.com"
     rol:     "ADMINISTRADOR"
     activo:  true
     ```
   El `uid` es el que aparece en Authentication.

3. **Cargar los datos iniciales.** Desde la app, con el administrador: usar
   *Carta* para cargar los 44 productos de una vez, y *Mesas* para registrar
   las mesas del local.

4. **Crear el resto de cuentas** desde *Personal → Nuevo*, que crea la cuenta y
   su ficha a la vez sin cerrar la sesión del administrador.

## Notas

- `app/google-services.json` conecta la aplicación con el proyecto de Firebase.
  Sin ese archivo no compila.
- Una cuenta de Firebase sin ficha en `empleados` **no puede entrar**. Es
  intencional: antes entraba como administrador, lo que permitía que cualquier
  correo registrado tomara control del local.
- Los montos se formatean en un solo lugar, la clase `Dinero`.
- La aplicación guarda caché local, así que sigue mostrando los últimos datos
  si se cae la conexión.

## Pendientes conocidos

| Funcionalidad | Estado |
|---|---|
| Registrar el medio de pago (efectivo, Yape, tarjeta) | No implementado |
| Aviso al mozo cuando un pedido está listo | No implementado |
| Descuento automático de insumos al vender | No implementado |
| División de cuentas | No implementado |
| Textos en `strings.xml` (hoy están en el código y los layouts) | Pendiente |

## Equipo

- Andrés Penagos
- Alexander Inche

Programación Móvil — Tukuman Resto-Bar
