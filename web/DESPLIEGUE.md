# Cómo publicar la landing en un dominio gratuito

La carpeta `web/` es un sitio estático: HTML, CSS e imágenes, sin servidor ni
base de datos. Eso significa que se puede publicar gratis y para siempre en
varios sitios, y que no hay nada que se pueda "caer".

---

## Antes de publicar

Tres cosas que hay que dejar cerradas, **en este orden**:

1. **Pegar el enlace del video** en `index.html`, sección `#video`.
2. **Completar los datos del equipo** en el pie de página.
3. **Regenerar el QR con la URL definitiva.** Es el último paso porque necesita
   saber ya el dominio real:
   ```
   cd web
   python generar-qr.py https://TU-DOMINIO-REAL/#pedidos
   ```
   Y cambiar el número de WhatsApp en la sección `#pedidos`.

> Si imprimen los códigos de las mesas antes de tener el dominio definitivo,
> hay que volver a imprimirlos. El QR lleva la URL dentro, no es un enlace que
> se pueda redirigir después.

---

## Opción recomendada: Netlify Drop

**La más rápida: menos de dos minutos, sin cuenta, sin instalar nada.**

1. Entrar en [app.netlify.com/drop](https://app.netlify.com/drop)
2. Arrastrar la carpeta `web/` completa a la página
3. Listo. Da una URL del tipo `https://nombre-aleatorio-123.netlify.app`

Para cambiarle el nombre a algo presentable hay que crear una cuenta gratuita
(*Site settings → Change site name*) y queda como
`https://tukuman-resto-bar.netlify.app`.

| | |
|---|---|
| **Ventajas** | Inmediato, HTTPS incluido, no caduca, sin tarjeta |
| **Desventajas** | Para actualizar hay que volver a arrastrar la carpeta |
| **Ideal para** | Tener el sitio funcionando hoy mismo |

---

## Opción para el repositorio: GitHub Pages

**La mejor si quieren que el sitio se actualice solo al hacer push.** Además
queda enlazado al repositorio, que para un proyecto académico suma.

```bash
# Desde la raíz del repositorio
git add web/ docs/
git commit -m "Agrego la landing informativa y la documentacion del proyecto"
git push origin master
```

Después, en GitHub:

1. *Settings → Pages*
2. En **Source**, elegir `Deploy from a branch`
3. Branch: `master`, carpeta: `/web`
4. Guardar y esperar un par de minutos

Queda publicado en `https://TU-USUARIO.github.io/TukumanApp/`

| | |
|---|---|
| **Ventajas** | Se actualiza con cada push, gratis, HTTPS, ligado al repositorio |
| **Desventajas** | El repositorio debe ser público; tarda unos minutos en reflejar cambios |
| **Ojo** | La URL lleva `/TukumanApp/` al final. Hay que usarla completa al generar el QR |

---

## Otras opciones válidas

| Servicio | Cómo | Cuándo elegirla |
|---|---|---|
| **Vercel** | Conectar el repo en [vercel.com](https://vercel.com), *Root directory* = `web` | Si ya usan Vercel; despliegue automático y muy rápido |
| **Cloudflare Pages** | Conectar el repo, *Build output* = `web` | Si esperan mucho tráfico; la red es la más rápida |
| **Firebase Hosting** | `firebase init hosting` con *public directory* = `web` | **Tiene sentido aquí**: el proyecto ya usa Firebase, así queda todo en una sola consola |

### Si eligen Firebase Hosting

Como ya tienen el proyecto de Firebase creado para la app, esto lo deja todo junto:

```bash
npm install -g firebase-tools
firebase login
firebase init hosting     # public directory: web   ·   single-page app: No
firebase deploy --only hosting
```

Queda en `https://EL-ID-DEL-PROYECTO.web.app`. Es gratis en el plan Spark.

---

## Sobre el dominio

Las URLs de arriba (`.netlify.app`, `.github.io`, `.web.app`) son gratis y no
caducan. Para la sustentación son más que suficientes.

Si más adelante el local quiere un dominio propio tipo `tukumanrestobar.com`:

- Un `.com` cuesta unos 10–15 USD al año. **No existen dominios `.com` gratis.**
- Los tres servicios permiten conectar un dominio propio sin coste adicional.
- [Is-a.dev](https://is-a.dev) y [js.org](https://js.org) dan subdominios gratis,
  pero solo para proyectos de desarrolladores: no encajan con un restaurante.

**Recomendación:** usar el subdominio gratuito ahora. Si el gerente decide
seguir con el sistema, que compre el dominio él, a su nombre.

---

## Qué hacer hoy

1. **Netlify Drop** con la carpeta `web/` → URL funcionando en dos minutos.
2. Crear cuenta y renombrar el sitio a algo presentable.
3. Regenerar el QR con esa URL.
4. Imprimir `qr-pedidos-impresion.png` para la demostración.
5. Si da tiempo, además publicar en GitHub Pages para que quede en el repositorio.

---

## Comprobar antes de presentar

- [ ] El sitio abre en el móvil, no solo en el ordenador
- [ ] El QR escaneado con la cámara lleva a la sección de pedidos
- [ ] El video se reproduce dentro de la página
- [ ] El botón de WhatsApp abre un chat con el número correcto
- [ ] No queda ningún recuadro amarillo de «Por completar»
- [ ] El pie muestra los nombres del equipo y del docente
