# TukumanApp

Aplicacion Android para la administracion de productos de un resto-bar.
Proyecto de la materia Programacion Movil.

## Tecnologias

- Java
- Android (Activity + layouts XML)
- Firebase Authentication (ingreso del administrador)
- Firebase Firestore (base de datos de los productos)

## Funcionalidades

- Ingreso del administrador con correo y contrasena
- Registrar un producto (nombre, categoria, precio, descripcion)
- Ver la lista de los productos guardados
- Editar el nombre y el precio de un producto
- Eliminar un producto (pregunta antes de borrar)
- Ver las categorias del menu
- Cerrar sesion

## Estructura del proyecto

```
app/src/main/java/com/alexander/tukumanapp/
    model/Producto.java              clase del modelo
    MainActivity.java                pantalla de ingreso
    HomeActivity.java                menu del administrador
    ProductoActivity.java            registrar producto
    ListaProductosActivity.java      lista de productos
    EditarProductoActivity.java      editar y eliminar
    CategoriaActivity.java           categorias del menu

app/src/main/res/layout/             los disenos de cada pantalla
```

## Etapas del desarrollo

El proyecto se fue construyendo por partes. Cada etapa es un commit:

| Etapa | Que se hizo |
|-------|-------------|
| 1 | Configuracion inicial del proyecto en Java y conexion con Firebase |
| 2 | Clase Producto del modelo con sus atributos y metodos get/set |
| 3 | Pantalla de ingreso del administrador usando Firebase Authentication |
| 4 | Menu del panel administrador y opcion de cerrar sesion |
| 5 | Pantalla para registrar productos y guardarlos en Firestore |
| 6 | Lista de los productos usando ListView y ArrayAdapter |
| 7 | Editar y eliminar un producto tocandolo en la lista |
| 8 | Validaciones de los campos y mensaje cuando la lista esta vacia |
| 9 | README con las etapas del desarrollo |
| 10 | Correccion del espacio de la barra de estado |
| 11 | Colores sacados del logo del restaurante |
| 12 | Logo en la pantalla de ingreso |
| 13 | Spinner para escoger la categoria |
| 14 | Pantalla con las categorias del menu |
| 15 | Precio mostrado con dos decimales |
| 16 | Confirmacion antes de eliminar un producto |

Para ver las etapas:

```
git log --oneline --reverse
```

## Como ejecutar el proyecto

1. Abrir el proyecto en Android Studio.
2. Esperar que Gradle termine de sincronizar.
3. Conectar un celular o abrir un emulador.
4. Presionar Run.

Para ingresar se necesita un usuario registrado en el Firebase Authentication
del proyecto.

## Capturas

En la carpeta `capturas/` estan las imagenes de la aplicacion corriendo en el
emulador.

## Notas

- El archivo `app/google-services.json` es el que conecta la aplicacion con el
  proyecto de Firebase. Sin ese archivo la aplicacion no compila.
- El precio acepta punto o coma como separador de decimales.
- Las categorias estan en `res/values/strings.xml` dentro del string-array
  llamado `categorias`. La pantalla de categorias y el spinner leen de ahi,
  entonces agregar una categoria nueva se hace en un solo lugar.
- Para que funcione la parte de los productos, el proyecto de Firebase
  necesita tener creada la base de datos de Cloud Firestore.
