// Herramientas de pantalla que comparten todas las paginas: formatos,
// avisos, ventanas de confirmacion e iconos

// ---------- Texto seguro ----------

// Todo dato que viene de Firestore pasa por aqui antes de entrar al HTML.
// Un nombre de producto como <img onerror=...> se mostraria tal cual
// en vez de ejecutarse
const ENTIDADES = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" };

export function esc(valor) {
    return String(valor ?? "").replace(/[&<>"']/g, (c) => ENTIDADES[c]);
}

export function icono(nombre, clase = "ico") {
    return `<svg class="${clase}" aria-hidden="true"><use href="#i-${nombre}"/></svg>`;
}

// ---------- Montos y cantidades ----------

// El sol se escribe siempre con punto decimal, como en Dinero.java
const DOS_DECIMALES = new Intl.NumberFormat("en-US", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
});

const HASTA_DOS_DECIMALES = new Intl.NumberFormat("en-US", { maximumFractionDigits: 2 });

export function soles(monto) {
    return "S/ " + DOS_DECIMALES.format(Number(monto) || 0);
}

// Para el stock del almacen: 12 y no 12.00, pero 1.5 si hace falta
export function cantidad(valor) {
    return HASTA_DOS_DECIMALES.format(Number(valor) || 0);
}

// Acepta coma o punto, como hacia la app Android con replace(",", ".")
export function leerNumero(texto) {
    const limpio = String(texto ?? "").trim().replace(",", ".");
    if (limpio === "") return NaN;
    return Number(limpio);
}

export function plural(n, singular, varios) {
    return `${n} ${n === 1 ? singular : varios}`;
}

// ---------- Fechas ----------

// Firestore devuelve Timestamp; la copia local a veces un Date
export function fechaDe(valor) {
    if (!valor) return null;
    if (valor instanceof Date) return valor;
    if (typeof valor.toDate === "function") return valor.toDate();
    return null;
}

const dos = (n) => String(n).padStart(2, "0");

export function hora(fecha) {
    return fecha ? `${dos(fecha.getHours())}:${dos(fecha.getMinutes())}` : "";
}

export function fechaHora(fecha) {
    return fecha
        ? `${dos(fecha.getDate())}/${dos(fecha.getMonth() + 1)}/${fecha.getFullYear()} ${hora(fecha)}`
        : "";
}

export function fechaCorta(fecha) {
    return fecha ? `${dos(fecha.getDate())}/${dos(fecha.getMonth() + 1)} ${hora(fecha)}` : "";
}

export const DIAS_CORTOS = ["Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"];

export function fechaLarga(fecha) {
    const texto = fecha.toLocaleDateString("es-PE", {
        weekday: "long",
        day: "numeric",
        month: "long",
    });
    return texto.charAt(0).toUpperCase() + texto.slice(1);
}

export function minutosDesde(fecha) {
    if (!fecha) return null;
    return Math.max(0, Math.floor((Date.now() - fecha.getTime()) / 60000));
}

export function duracion(minutos) {
    if (minutos === null) return "";
    if (minutos < 1) return "recién";
    if (minutos < 60) return `${minutos} min`;
    return `${Math.floor(minutos / 60)} h ${dos(minutos % 60)} min`;
}

// Medianoche de hoy, o de hace unos dias con un desplazamiento negativo
export function inicioDelDia(desplazamiento = 0) {
    const dia = new Date();
    dia.setHours(0, 0, 0, 0);
    dia.setDate(dia.getDate() + desplazamiento);
    return dia;
}

export function mismoDia(una, otra) {
    return una && otra
        && una.getFullYear() === otra.getFullYear()
        && una.getMonth() === otra.getMonth()
        && una.getDate() === otra.getDate();
}

// ---------- Avisos ----------

export function avisar(texto, tipo = "info") {

    let pila = document.querySelector(".avisos");

    if (!pila) {
        pila = document.createElement("div");
        pila.className = "avisos";
        pila.setAttribute("role", "status");
        pila.setAttribute("aria-live", "polite");
        document.body.append(pila);
    }

    const aviso = document.createElement("div");
    aviso.className = `aviso aviso-${tipo}`;
    aviso.innerHTML = icono(tipo === "error" ? "aviso" : "check") + `<span>${esc(texto)}</span>`;
    pila.append(aviso);

    setTimeout(() => {
        aviso.classList.add("saliendo");
        setTimeout(() => aviso.remove(), 260);
    }, tipo === "error" ? 5500 : 3200);
}

// ---------- Ventanas ----------

// Abre una ventana modal. Cada accion puede devolver false para que la
// ventana siga abierta (por ejemplo, si un campo no es valido). Mientras
// una accion trabaja, los botones quedan apagados para no guardar dos veces
export function abrirModal({ titulo, contenido = "", acciones = [], ancho = "", alCerrar }) {

    const fondo = document.createElement("div");
    fondo.className = "modal-fondo";

    fondo.innerHTML = `
        <div class="modal ${ancho}" role="dialog" aria-modal="true" aria-labelledby="modal-titulo">
            <header class="modal-cabecera">
                <h2 id="modal-titulo">${esc(titulo)}</h2>
                <button type="button" class="boton-icono" data-cerrar aria-label="Cerrar">${icono("cerrar")}</button>
            </header>
            <form class="modal-cuerpo" novalidate></form>
            <footer class="modal-pie"></footer>
        </div>`;

    const cuerpo = fondo.querySelector(".modal-cuerpo");
    const pie = fondo.querySelector(".modal-pie");

    if (typeof contenido === "string") {
        cuerpo.innerHTML = contenido;
    } else {
        cuerpo.append(contenido);
    }

    const anterior = document.activeElement;
    let cerrado = false;

    function cerrar() {
        if (cerrado) return;
        cerrado = true;
        document.removeEventListener("keydown", alTeclear);
        fondo.classList.add("saliendo");
        setTimeout(() => fondo.remove(), 160);
        if (anterior && anterior.focus) anterior.focus({ preventScroll: true });
        if (alCerrar) alCerrar();
    }

    const botones = acciones.map((accion) => {

        const boton = document.createElement("button");
        boton.type = "button";
        boton.className = `boton boton-${accion.tipo || "neutro"}`;
        boton.textContent = accion.texto;

        boton.addEventListener("click", async () => {

            if (!accion.alPulsar) {
                cerrar();
                return;
            }

            botones.forEach((b) => (b.disabled = true));
            const textoOriginal = boton.textContent;
            if (accion.ocupado) boton.textContent = accion.ocupado;

            let seguir;

            try {
                seguir = await accion.alPulsar(cuerpo);
            } catch (e) {
                console.error(e);
                avisar(accion.error || "No se pudo completar la operación", "error");
                seguir = false;
            }

            if (seguir === false) {
                botones.forEach((b) => (b.disabled = false));
                boton.textContent = textoOriginal;
                return;
            }

            cerrar();
        });

        pie.append(boton);
        return boton;
    });

    if (!acciones.length) pie.remove();

    // Enter dentro de un formulario dispara la accion principal
    cuerpo.addEventListener("submit", (e) => {
        e.preventDefault();
        const principal = botones.find((b, i) => ["primario", "peligro"].includes(acciones[i].tipo));
        if (principal && !principal.disabled) principal.click();
    });

    function alTeclear(e) {
        if (e.key === "Escape") cerrar();
    }

    document.addEventListener("keydown", alTeclear);
    fondo.querySelector("[data-cerrar]").addEventListener("click", cerrar);
    fondo.addEventListener("mousedown", (e) => {
        if (e.target === fondo) cerrar();
    });

    document.body.append(fondo);

    const primerCampo = cuerpo.querySelector("input:not([type=hidden]):not([disabled]), select, textarea");
    const principal = botones.find((b, i) => acciones[i].tipo === "primario");
    (primerCampo || principal || fondo.querySelector("[data-cerrar]")).focus();

    return { cerrar, cuerpo };
}

export function confirmar({ titulo, mensaje, aceptar = "Aceptar", peligro = false }) {

    return new Promise((resolver) => {

        let respuesta = false;

        abrirModal({
            titulo,
            contenido: `<p class="modal-mensaje">${mensaje}</p>`,
            acciones: [
                { texto: "Cancelar" },
                {
                    texto: aceptar,
                    tipo: peligro ? "peligro" : "primario",
                    alPulsar: () => {
                        respuesta = true;
                    },
                },
            ],
            alCerrar: () => resolver(respuesta),
        });
    });
}

// ---------- Piezas repetidas ----------

export function vacio(texto, nombreIcono = "check") {
    return `<div class="vacio">${icono(nombreIcono)}<p>${esc(texto)}</p></div>`;
}

export function cargando(texto = "Cargando…") {
    return `<div class="vacio cargando"><span class="girador" aria-hidden="true"></span><p>${esc(texto)}</p></div>`;
}

export function errorCarga(texto = "No se pudieron cargar los datos. Revise la conexión.") {
    return `<div class="vacio error">${icono("aviso")}<p>${esc(texto)}</p></div>`;
}

export function iniciales(nombre) {
    const partes = String(nombre || "?").trim().split(/\s+/);
    return ((partes[0] || "")[0] + ((partes[1] || "")[0] || "")).toUpperCase();
}

// Los cambios en un buscador esperan a que se deje de escribir
export function sinRebote(funcion, espera = 160) {
    let temporizador;
    return (...argumentos) => {
        clearTimeout(temporizador);
        temporizador = setTimeout(() => funcion(...argumentos), espera);
    };
}
