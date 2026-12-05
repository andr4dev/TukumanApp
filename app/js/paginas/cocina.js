// Tiquetera de cocina (TiqueteraActivity). Los pedidos entran solos, sin
// pulsar nada, ordenados del que mas espera al mas nuevo

import { db, doc, updateDoc } from "../firebase.js";
import { suscribir, reabrir, COMANDA, porAntiguedad, crearCacheDeLineas } from "../datos.js";
import {
    esc, icono, hora, plural, minutosDesde, duracion, avisar, vacio, cargando,
} from "../ui.js";

const CLAVE_SONIDO = "tukuman.cocina.sonido";

function leerPreferencia() {
    try {
        return localStorage.getItem(CLAVE_SONIDO) === "1";
    } catch (e) {
        return false;
    }
}

function guardarPreferencia(valor) {
    try {
        localStorage.setItem(CLAVE_SONIDO, valor ? "1" : "0");
    } catch (e) {
        // Navegacion privada: la preferencia dura solo esta visita
    }
}

// Dos notas cortas. El navegador solo deja sonar despues de que alguien
// toco la pagina, por eso el sonido se activa con un boton
let audio = null;

function campanilla() {
    try {
        audio = audio || new AudioContext();
        const inicio = audio.currentTime;
        [[0, 880], [0.18, 1175]].forEach(([retraso, frecuencia]) => {
            const oscilador = audio.createOscillator();
            const volumen = audio.createGain();
            oscilador.frequency.value = frecuencia;
            volumen.gain.setValueAtTime(0.0001, inicio + retraso);
            volumen.gain.exponentialRampToValueAtTime(0.25, inicio + retraso + 0.02);
            volumen.gain.exponentialRampToValueAtTime(0.0001, inicio + retraso + 0.17);
            oscilador.connect(volumen).connect(audio.destination);
            oscilador.start(inicio + retraso);
            oscilador.stop(inicio + retraso + 0.2);
        });
    } catch (e) {
        // Sin audio no pasa nada: el ticket igual aparece en pantalla
    }
}

export default {

    montar(raiz) {

        let activo = true;
        let comandas = null;
        let conSonido = leerPreferencia();
        let vistas = null;

        const lineas = crearCacheDeLineas(() => {
            if (activo) pintar();
        });

        raiz.innerHTML = `
            <div class="barra-herramientas">
                <p class="texto-medio" id="resumen" aria-live="polite"></p>
                <button type="button" class="boton boton-neutro" id="sonido" aria-pressed="${conSonido}"></button>
            </div>

            <div class="tablero-cocina">
                <section class="columna-cocina" aria-labelledby="titulo-enviadas">
                    <header>
                        <h3 id="titulo-enviadas"><i class="punto ambar"></i>Por empezar</h3>
                        <b class="columna-cuenta" id="n-enviadas">0</b>
                    </header>
                    <div class="tickets" id="enviadas">${cargando()}</div>
                </section>

                <section class="columna-cocina" aria-labelledby="titulo-preparando">
                    <header>
                        <h3 id="titulo-preparando"><i class="punto naranja"></i>En preparación</h3>
                        <b class="columna-cuenta" id="n-preparando">0</b>
                    </header>
                    <div class="tickets" id="preparando">${cargando()}</div>
                </section>
            </div>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function pintarBotonSonido() {
            const boton = $("sonido");
            boton.setAttribute("aria-pressed", String(conSonido));
            boton.innerHTML = conSonido
                ? `${icono("sonido")}Sonido activado`
                : `${icono("silencio")}Activar sonido`;
        }

        $("sonido").addEventListener("click", () => {
            conSonido = !conSonido;
            guardarPreferencia(conSonido);
            pintarBotonSonido();
            if (conSonido) campanilla();
        });

        pintarBotonSonido();

        function ticket(comanda) {

            const minutos = minutosDesde(comanda.fecha);
            const demora = minutos >= 25 ? "alta" : minutos >= 15 ? "media" : "";
            const deLaComanda = lineas.de(comanda.id);
            const empezar = comanda.estado === COMANDA.ENVIADA;

            return `
                <article class="ticket ${demora ? `ticket-${demora}` : ""}">
                    <header class="ticket-cabecera">
                        <strong>Mesa ${comanda.mesa}</strong>
                        <span class="espera ${demora}" title="Tiempo desde que se envió">
                            ${icono("reloj")}${minutos === null ? "—" : duracion(minutos)}
                            ${demora === "alta" ? `<span class="sr-only">, demorado</span>` : ""}
                        </span>
                    </header>
                    <p class="ticket-meta">${esc(comanda.mozo || "—")} · ${hora(comanda.fecha)}</p>
                    ${deLaComanda
                        ? (deLaComanda.length
                            ? `<ul class="ticket-lineas">${deLaComanda.map((l) =>
                                `<li><b>${l.cantidad}</b><span>${esc(l.nombre)}</span></li>`).join("")}</ul>`
                            : `<p class="texto-suave">Sin productos registrados</p>`)
                        : `<p class="texto-suave">Cargando productos…</p>`}
                    <button type="button" class="boton ${empezar ? "boton-primario" : "boton-exito"} boton-bloque"
                            data-comanda="${esc(comanda.id)}" data-mesa="${comanda.mesa}"
                            data-estado="${empezar ? COMANDA.EN_COCINA : COMANDA.LISTA}">
                        ${empezar ? `${icono("cocina")}Empezar a preparar` : `${icono("check")}Marcar lista`}
                    </button>
                </article>`;
        }

        function pintar() {

            if (!comandas) return;

            const enviadas = comandas.filter((c) => c.estado === COMANDA.ENVIADA);
            const preparando = comandas.filter((c) => c.estado === COMANDA.EN_COCINA);

            $("resumen").textContent = comandas.length
                ? `${plural(comandas.length, "comanda", "comandas")} en cocina · ${enviadas.length} sin empezar`
                : "Cocina al día";

            $("n-enviadas").textContent = enviadas.length;
            $("n-preparando").textContent = preparando.length;

            $("enviadas").innerHTML = enviadas.length
                ? enviadas.map(ticket).join("")
                : vacio("No hay pedidos nuevos.");

            $("preparando").innerHTML = preparando.length
                ? preparando.map(ticket).join("")
                : vacio("Nada en preparación.", "cocina");
        }

        // La lista no se recarga a mano: Firestore aplica el cambio en su
        // copia local al instante y la suscripcion mueve el ticket sola
        raiz.addEventListener("click", async (e) => {

            const boton = e.target.closest("[data-comanda]");
            if (!boton) return;

            boton.disabled = true;

            const estado = boton.dataset.estado;

            try {
                await updateDoc(doc(db, "comandas", boton.dataset.comanda), { estado });
                if (activo) {
                    avisar(estado === COMANDA.LISTA
                        ? `Mesa ${boton.dataset.mesa}: lista para servir`
                        : `Mesa ${boton.dataset.mesa}: en preparación`);
                }
            } catch (error) {
                console.error(error);
                if (activo) avisar("No se pudo cambiar el estado", "error");
                boton.disabled = false;
            }
        });

        const baja = suscribir("abiertas", (lista, error) => {

            if (!activo) return;

            if (error && !lista) {
                const html = `
                    <div class="vacio error">${icono("aviso")}
                        <p>No se pudieron cargar las comandas.</p>
                        <button type="button" class="boton boton-neutro" data-reintentar>${icono("actualizar")}Reintentar</button>
                    </div>`;
                $("enviadas").innerHTML = html;
                $("preparando").innerHTML = "";
                $("enviadas").querySelector("[data-reintentar]")
                    .addEventListener("click", () => reabrir("abiertas"));
                return;
            }

            if (!lista) return;

            comandas = lista
                .filter((c) => c.estado === COMANDA.ENVIADA || c.estado === COMANDA.EN_COCINA)
                .sort(porAntiguedad);

            // Aviso de pedido nuevo. La primera carga no suena: son los
            // pedidos que ya estaban cuando se abrio la pantalla
            const nuevas = vistas
                ? comandas.filter((c) => c.estado === COMANDA.ENVIADA && !vistas.has(c.id))
                : [];

            vistas = new Set(lista.map((c) => c.id));

            if (nuevas.length) {
                if (conSonido) campanilla();
                nuevas.forEach((c) => avisar(`Nueva comanda · Mesa ${c.mesa}`));
            }

            lineas.asegurar(comandas.map((c) => c.id));
            pintar();
        });

        const reloj = setInterval(pintar, 30000);

        return () => {
            activo = false;
            clearInterval(reloj);
            baja();
        };
    },
};
