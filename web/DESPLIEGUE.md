# Cómo publicar la web en un dominio gratuito

La carpeta `web/` tiene dos cosas:

| Carpeta | Qué es | Quién la usa |
|---|---|---|
| `web/` | La landing informativa del proyecto | Clientes, docente, cualquiera |
| `web/app/` | El **sistema de gestión en versión web**: las mismas pantallas de la app Android, con menú lateral y un dashboard de inicio | El personal del local, con su correo y contraseña |

Las dos son estáticas: HTML, CSS y JavaScript, sin servidor propio. El sistema
web habla directo con el **mismo proyecto de Firebase** que la app Android
(`pmovil-aab36`), así que una comanda enviada desde el celular aparece en la
web al instante y al revés. Los permisos los siguen poniendo las reglas de
`firestore.rules`, en el servidor.

Por eso se puede publicar gratis y para siempre, y no hay nada que se pueda
"caer".

## Dónde está publicada

Publicada en **GitHub Pages**, desde la rama `gh-pages`:

| | URL |
|---|---|
| Landing | https://andr4dev.github.io/TukumanApp/ |
| Sistema | https://andr4dev.github.io/TukumanApp/app/ |

Para volver a publicar después de cambiar algo en `web/`:

```bash
bash web/publicar.sh
```

El script copia `web/` a la rama `gh-pages` y la sube; no toca la rama en la
que se está trabajando. GitHub tarda uno o dos minutos en mostrar el cambio.

> **Firebase no necesita configuración extra.** El ingreso con correo y
> contraseña funciona desde cualquier dominio. Solo habría que agregar el
> dominio en *Authentication → Settings → Authorized domains* si algún día se
> usa ingreso con Google u otro proveedor.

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

## Alternativa rápida: Netlify Drop

**Menos de dos minutos, sin cuenta, sin instalar nada.** Sirve si algún día se
quiere un nombre de sitio distinto al de GitHub.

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

## Opción en uso: GitHub Pages

Es la que está activa. Queda enlazada al repositorio, que para un proyecto
académico suma.

GitHub Pages solo publica la raíz del repositorio o la carpeta `/docs`, no
`/web`. Por eso el sitio vive en una rama aparte, `gh-pages`, que solo
contiene lo que hay en `web/`. La configuración ya está hecha
(*Settings → Pages → Deploy from a branch → `gh-pages` / root*); para
actualizar basta con `bash web/publicar.sh`.

| | |
|---|---|
| **Ventajas** | Gratis, HTTPS, ligado al repositorio, se publica con un comando |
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

## Estado

- [x] Sitio publicado en GitHub Pages, landing y sistema.
- [x] QR regenerado con la URL definitiva,
      `https://andr4dev.github.io/TukumanApp/#pedidos`, y publicado.
- [ ] Imprimir `qr-pedidos-impresion.png` para la demostración.

Si algún día el sitio se muda a otro dominio, cambiar `URL_POR_DEFECTO` en
`generar-qr.py`, correr `python generar-qr.py` dentro de `web/`, publicar de
nuevo y volver a imprimir los códigos de las mesas.

---

## Comprobar antes de presentar

- [ ] El sitio abre en el móvil, no solo en el ordenador
- [ ] El botón «Ingresar al sistema» lleva a `/app/` y se puede entrar con una cuenta del personal
- [ ] Una comanda enviada desde la app Android aparece en la cocina de la web
- [ ] El QR escaneado con la cámara lleva a la sección de pedidos
- [ ] El video se reproduce dentro de la página
- [ ] El botón de WhatsApp abre un chat con el número correcto
- [ ] No queda ningún recuadro amarillo de «Por completar»
- [ ] El pie muestra los nombres del equipo y del docente
