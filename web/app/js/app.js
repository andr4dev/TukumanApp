// Armazon de la aplicacion web: ingreso, menu lateral y navegacion.
//
// Cada pantalla de la app Android es aqui una "pagina" que se abre desde
// el menu. La direccion queda en el enlace (#/caja, #/mesas...), asi que
// el boton Atras del navegador y recargar la pagina funcionan

import { sesion, permisos, escucharSesion, ingresar, salir } from "./sesion.js";
import { suscribir, detenerTodo, COMANDA } from "./datos.js";
import { esc, icono, iniciales, avisar, confirmar } from "./ui.js";

import inicio from "./paginas/inicio.js";
import comanda from "./paginas/comanda.js";
import cocina from "./paginas/cocina.js";
import caja from "./paginas/caja.js";
import comandas from "./paginas/comandas.js";
import mesas from "./paginas/mesas.js";
import almacen from "./paginas/almacen.js";
import movimientos from "./paginas/movimientos.js";
import horarios from "./paginas/horarios.js";
import reportes from "./paginas/reportes.js";
import productos from "./paginas/productos.js";
import categorias from "./paginas/categorias.js";
import carta from "./paginas/carta.js";
import personal from "./paginas/personal.js";

// Los permisos son los mismos del menu de HomeActivity. Ocultar la opcion
// no protege nada por si solo: las reglas de Firestore vuelven a revisar
// el rol en el servidor
const RUTAS = [
    { id: "inicio", titulo: "Inicio", icono: "inicio", pagina: inicio, permiso: () => true },

    { grupo: "Atención" },
    { id: "comanda", titulo: "Nueva comanda", corto: "Comanda", icono: "comanda", pagina: comanda, permiso: permisos.atiendeMesas },
    { id: "cocina", titulo: "Cocina", subtitulo: "Tiquetera en vivo", icono: "cocina", pagina: cocina, permiso: permisos.trabajaEnCocina, contador: "cocina" },
    { id: "caja", titulo: "Caja", subtitulo: "Cuentas por cobrar", icono: "caja", pagina: caja, permiso: permisos.manejaCaja, contador: "caja" },

    { grupo: "Operación" },
    { id: "comandas", titulo: "Comandas", subtitulo: "Historial de pedidos", icono: "lista", pagina: comandas, permiso: permisos.administra },
    { id: "mesas", titulo: "Mesas", subtitulo: "Salón y estado de cada mesa", icono: "mesa", pagina: mesas, permiso: permisos.administra },
    { id: "almacen", titulo: "Almacén", subtitulo: "Stock de insumos", icono: "almacen", pagina: almacen, permiso: permisos.administra, contador: "almacen" },
    { id: "movimientos", titulo: "Movimientos", subtitulo: "Ingresos y salidas del almacén", icono: "movimientos", pagina: movimientos, permiso: permisos.administra },
    { id: "horarios", titulo: "Horarios", subtitulo: "Turnos de la semana", icono: "reloj", pagina: horarios, permiso: permisos.administra },
    { id: "reportes", titulo: "Reportes", subtitulo: "Resumen del local", icono: "reportes", pagina: reportes, permiso: permisos.administra },

    { grupo: "Administración" },
    { id: "productos", titulo: "Productos", subtitulo: "Precios y disponibilidad", icono: "producto", pagina: productos, permiso: permisos.administra },
    { id: "categorias", titulo: "Categorías", subtitulo: "Secciones de la carta", icono: "categoria", pagina: categorias, permiso: permisos.esAdmin },
    { id: "carta", titulo: "Carta", subtitulo: "Carga inicial de los platos", icono: "carta", pagina: carta, permiso: permisos.esAdmin },
    { id: "personal", titulo: "Personal", subtitulo: "Cuentas y roles", icono: "personal", pagina: personal, permiso: permisos.esAdmin },
];

const PAGINAS = RUTAS.filter((r) => r.id);

const raiz = document.getElementById("raiz");

let desmontarPagina = null;
let bajasDelMarco = [];
let errorDeIngreso = null;

// ---------- Ingreso ----------

function pintarIngreso() {

    document.title = "Ingresar · Tukuman";

    raiz.innerHTML = `
        <main class="ingreso">
            <section class="ingreso-marca" aria-hidden="true">
                <div class="ingreso-marca-contenido">
                    <img src="../logo-tukuman.png" alt="" width="96" height="81">
                    <h2>El pedido llega a cocina antes que el mozo.</h2>
                    <ul>
                        <li>${icono("comanda")} Comandas por mesa, con el total al momento</li>
                        <li>${icono("cocina")} Tiquetera de cocina en tiempo real</li>
                        <li>${icono("caja")} Caja, mesas, almacén y personal en un solo lugar</li>
                    </ul>
                    <p>Conectado con la app Android: lo que se hace en una aparece en la otra.</p>
                </div>
            </section>

            <section class="ingreso-panel">
                <form class="ingreso-form" novalidate>
                    <img class="ingreso-logo" src="../logo-tukuman.png" alt="Tukuman Resto-Bar" width="64" height="54">
                    <h1>Ingresar al sistema</h1>
                    <p class="texto-suave">Use la cuenta que le entregó el administrador.</p>

                    <label class="campo">
                        <span>Correo</span>
                        <input type="email" name="correo" autocomplete="username" inputmode="email" required>
                    </label>

                    <label class="campo">
                        <span>Contraseña</span>
                        <input type="password" name="clave" autocomplete="current-password" required>
                    </label>

                    <p class="ingreso-error" role="alert" ${errorDeIngreso ? "" : "hidden"}>${icono("aviso")}<span>${esc(errorDeIngreso || "")}</span></p>

                    <button type="submit" class="boton boton-primario boton-bloque">Ingresar</button>

                    <a class="ingreso-volver" href="../">${icono("web")} Conocer el proyecto</a>
                </form>
            </section>
        </main>`;

    const formulario = raiz.querySelector(".ingreso-form");
    const boton = formulario.querySelector("button");
    const caja = formulario.querySelector(".ingreso-error");

    function mostrarError(texto) {
        caja.querySelector("span").textContent = texto;
        caja.hidden = false;
    }

    formulario.addEventListener("submit", async (e) => {

        e.preventDefault();

        const correo = formulario.correo.value.trim();
        const clave = formulario.clave.value;

        if (!correo || !clave) {
            mostrarError("Escriba el correo y la contraseña");
            return;
        }

        caja.hidden = true;
        boton.disabled = true;
        boton.textContent = "Entrando…";

        const error = await ingresar(correo, clave);

        // Si la clave fue aceptada, escucharSesion se encarga del resto
        if (error) {
            mostrarError(error);
            boton.disabled = false;
            boton.textContent = "Ingresar";
            formulario.clave.select();
        }
    });

    formulario.correo.focus();
}

// ---------- Marco: menu lateral, barra superior y barra inferior ----------

function enlaceDelMenu(ruta) {
    return `
        <a class="nav-enlace" href="#/${ruta.id}" data-ruta="${ruta.id}">
            ${icono(ruta.icono)}
            <span>${esc(ruta.titulo)}</span>
            ${ruta.contador ? `<b class="contador" data-contador="${ruta.contador}" hidden></b>` : ""}
        </a>`;
}

function armarMenu() {

    let html = "";
    let grupoPendiente = null;

    for (const ruta of RUTAS) {

        if (ruta.grupo) {
            grupoPendiente = ruta.grupo;
            continue;
        }

        if (!ruta.permiso()) continue;

        // El titulo del grupo solo aparece si queda alguna opcion debajo
        if (grupoPendiente) {
            html += `<p class="nav-grupo">${esc(grupoPendiente)}</p>`;
            grupoPendiente = null;
        }

        html += enlaceDelMenu(ruta);
    }

    return html;
}

// En el celular, las cuatro opciones del puesto van abajo, a mano del
// pulgar. El resto queda en el menu completo
function armarBarraInferior() {

    const principales = PAGINAS.filter((r) => r.permiso()).slice(0, 4);

    return principales.map((ruta) => `
        <a class="inferior-enlace" href="#/${ruta.id}" data-ruta="${ruta.id}">
            <span class="inferior-icono">${icono(ruta.icono)}${ruta.contador ? `<b class="contador" data-contador="${ruta.contador}" hidden></b>` : ""}</span>
            <span>${esc(ruta.corto || ruta.titulo)}</span>
        </a>`).join("") + `
        <button type="button" class="inferior-enlace" data-abrir-menu>
            <span class="inferior-icono">${icono("menu")}</span>
            <span>Más</span>
        </button>`;
}

function pintarMarco() {

    const empleado = sesion.empleado;

    raiz.innerHTML = `
        <div class="marco">
            <aside class="lateral" id="lateral" aria-label="Menú principal">
                <a class="lateral-marca" href="#/inicio">
                    <img src="../logo-tukuman.png" alt="" width="40" height="34">
                    <span><strong>Tukuman</strong><small>Resto-Bar</small></span>
                </a>

                <nav class="lateral-nav">${armarMenu()}</nav>

                <div class="lateral-pie">
                    <span class="avatar">${esc(iniciales(empleado.nombre))}</span>
                    <span class="lateral-usuario">
                        <strong>${esc(empleado.nombre)}</strong>
                        <small>${esc(empleado.rol)}</small>
                    </span>
                    <button type="button" class="boton-icono" data-salir title="Cerrar sesión" aria-label="Cerrar sesión">${icono("salir")}</button>
                </div>
            </aside>

            <div class="velo" data-cerrar-menu></div>

            <div class="principal">
                <header class="superior">
                    <button type="button" class="boton-icono solo-movil" data-abrir-menu aria-label="Abrir menú">${icono("menu")}</button>
                    <div class="superior-titulo">
                        <h1 id="titulo-pagina"></h1>
                        <p id="subtitulo-pagina"></p>
                    </div>
                    <div class="superior-extra">
                        <span class="conexion" id="conexion"></span>
                        <time class="reloj" id="reloj"></time>
                    </div>
                </header>

                <main id="contenido" class="contenido" tabindex="-1"></main>
            </div>

            <nav class="inferior" aria-label="Accesos rápidos">${armarBarraInferior()}</nav>
        </div>`;

    raiz.querySelectorAll("[data-abrir-menu]").forEach((b) => b.addEventListener("click", abrirMenu));
    raiz.querySelector("[data-cerrar-menu]").addEventListener("click", cerrarMenu);

    raiz.querySelector("[data-salir]").addEventListener("click", async () => {
        const seguro = await confirmar({
            titulo: "Cerrar sesión",
            mensaje: `¿Salir de la cuenta de <strong>${esc(empleado.nombre)}</strong>?`,
            aceptar: "Cerrar sesión",
        });
        if (seguro) cerrarSesion();
    });

    activarReloj();
    activarConexion();
    activarContadores();
}

function abrirMenu() {
    document.body.classList.add("menu-abierto");
}

function cerrarMenu() {
    document.body.classList.remove("menu-abierto");
}

function activarReloj() {

    const reloj = document.getElementById("reloj");

    function marcar() {
        const ahora = new Date();
        reloj.textContent = ahora.toLocaleTimeString("es-PE", { hour: "2-digit", minute: "2-digit" });
        reloj.dateTime = ahora.toISOString();
    }

    marcar();
    const intervalo = setInterval(marcar, 15000);
    bajasDelMarco.push(() => clearInterval(intervalo));
}

// Sin internet la app sigue mostrando lo ultimo que guardo, y lo que se
// haga se envia al volver la conexion. Se avisa para que nadie crea que
// la cocina ya recibio el pedido
function activarConexion() {

    const marca = document.getElementById("conexion");

    function marcar() {
        const enLinea = navigator.onLine;
        marca.className = `conexion ${enLinea ? "" : "sin-red"}`;
        marca.innerHTML = enLinea
            ? `<i></i>En vivo`
            : `<i></i>Sin conexión · se enviará al volver`;
    }

    marcar();
    window.addEventListener("online", marcar);
    window.addEventListener("offline", marcar);
    bajasDelMarco.push(() => {
        window.removeEventListener("online", marcar);
        window.removeEventListener("offline", marcar);
    });
}

function ponerContador(nombre, valor, alerta = false) {
    document.querySelectorAll(`[data-contador="${nombre}"]`).forEach((marca) => {
        marca.textContent = valor > 99 ? "99+" : String(valor);
        marca.hidden = !valor;
        marca.classList.toggle("urgente", alerta);
    });
}

// Los numeros junto a Cocina, Caja y Almacen se mueven solos: avisan de un
// ticket nuevo o de un insumo agotado desde cualquier pantalla
function activarContadores() {

    bajasDelMarco.push(suscribir("abiertas", (abiertas) => {
        if (!abiertas) return;
        const enCocina = abiertas.filter((c) => c.estado === COMANDA.ENVIADA || c.estado === COMANDA.EN_COCINA);
        ponerContador("cocina", enCocina.length);
        ponerContador("caja", abiertas.length);
    }));

    if (permisos.administra()) {
        bajasDelMarco.push(suscribir("almacen", (insumos) => {
            if (!insumos) return;
            const agotados = insumos.filter((i) => i.agotado).length;
            const porAcabarse = insumos.filter((i) => i.porAcabarse).length;
            ponerContador("almacen", agotados + porAcabarse, agotados > 0);
        }));
    }
}

// ---------- Navegacion ----------

function leerRuta() {
    const [camino, consulta = ""] = location.hash.replace(/^#\/?/, "").split("?");
    return { id: camino || "inicio", parametros: new URLSearchParams(consulta) };
}

function navegar() {

    if (!sesion.empleado) return;

    const { id, parametros } = leerRuta();
    const ruta = PAGINAS.find((r) => r.id === id);

    if (!ruta) {
        location.replace("#/inicio");
        return;
    }

    if (!ruta.permiso()) {
        avisar(`Su rol no tiene acceso a ${ruta.titulo}`, "error");
        location.replace("#/inicio");
        return;
    }

    if (desmontarPagina) desmontarPagina();
    desmontarPagina = null;

    cerrarMenu();

    document.querySelectorAll("[data-ruta]").forEach((enlace) => {
        const activa = enlace.dataset.ruta === ruta.id;
        enlace.classList.toggle("activo", activa);
        if (activa) enlace.setAttribute("aria-current", "page");
        else enlace.removeAttribute("aria-current");
    });

    document.title = `${ruta.titulo} · Tukuman`;
    document.getElementById("titulo-pagina").textContent = ruta.titulo;
    document.getElementById("subtitulo-pagina").textContent =
        ruta.id === "inicio" ? `${sesion.empleado.nombre} · ${sesion.empleado.rol}` : (ruta.subtitulo || "");

    // Cada pagina recibe un contenedor nuevo. Si se reusara el anterior,
    // los eventos que la pagina le agrego se sumarian en cada visita y un
    // solo clic en Cobrar abriria dos ventanas
    const anterior = document.getElementById("contenido");
    const contenido = anterior.cloneNode(false);
    anterior.replaceWith(contenido);
    contenido.className = `contenido pagina-${ruta.id}`;

    try {
        desmontarPagina = ruta.pagina.montar(contenido, parametros) || null;
    } catch (e) {
        console.error(e);
        contenido.innerHTML = `<div class="vacio error">${icono("aviso")}<p>Esta pantalla no se pudo abrir. Recargue la página.</p></div>`;
    }

    window.scrollTo(0, 0);
    contenido.focus({ preventScroll: true });
}

function cerrarSesion() {

    if (desmontarPagina) desmontarPagina();
    desmontarPagina = null;

    bajasDelMarco.forEach((baja) => baja());
    bajasDelMarco = [];

    // Primero se sueltan las suscripciones: con la sesion cerrada Firestore
    // las rechazaria y llenaria la consola de errores de permiso
    detenerTodo();
    salir();
}

// ---------- Arranque ----------

window.addEventListener("hashchange", navegar);

escucharSesion((empleado, error) => {

    if (!empleado) {

        if (desmontarPagina) desmontarPagina();
        desmontarPagina = null;
        bajasDelMarco.forEach((baja) => baja());
        bajasDelMarco = [];
        detenerTodo();

        errorDeIngreso = error;
        pintarIngreso();
        return;
    }

    errorDeIngreso = null;
    pintarMarco();

    // replaceState no dispara hashchange, asi la pagina no se monta dos veces
    if (!location.hash) history.replaceState(null, "", "#/inicio");
    navegar();
});
