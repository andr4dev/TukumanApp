// Historial de comandas (ComandasActivity). El encargado solo las mira:
// las envia el mozo, las trabaja cocina y las cierra la caja

import { db, collection, getDocs, query, orderBy, limit } from "../firebase.js";
import { COMANDA, comandaDe, chipComanda, cargarLineas } from "../datos.js";
import {
    esc, icono, soles, fechaHora, plural, abrirModal, vacio, cargando, errorCarga, sinRebote,
} from "../ui.js";

// Las ultimas, de la mas reciente a la mas antigua. Nadie revisa mas
// alla de las primeras en una lista, y bajar toda la historia cada vez
// se haria mas lento y mas caro con los meses
const CUANTAS = 200;

const FILTROS = [
    { valor: "", texto: "Todas" },
    { valor: COMANDA.ENVIADA, texto: "Por empezar" },
    { valor: COMANDA.EN_COCINA, texto: "En cocina" },
    { valor: COMANDA.LISTA, texto: "Listas" },
    { valor: COMANDA.COBRADA, texto: "Cobradas" },
];

export default {

    montar(raiz) {

        let activo = true;
        let todas = null;
        let filtro = "";
        let busqueda = "";

        raiz.innerHTML = `
            <section class="panel">
                <div class="barra-filtros">
                    <div class="pestanas" id="filtros" role="tablist" aria-label="Estado"></div>
                    <label class="buscador">
                        ${icono("buscar")}
                        <input type="search" id="buscar" placeholder="Mesa o mozo" aria-label="Buscar por mesa o mozo">
                    </label>
                    <button type="button" class="boton boton-neutro" id="actualizar">${icono("actualizar")}Actualizar</button>
                </div>
                <p class="texto-suave resumen-lista" id="resumen"></p>
                <div id="lista">${cargando()}</div>
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function pintarFiltros() {
            $("filtros").innerHTML = FILTROS.map((f) => {
                const cuenta = todas ? todas.filter((c) => !f.valor || c.estado === f.valor).length : "";
                return `<button type="button" role="tab" class="pestana ${f.valor === filtro ? "activa" : ""}"
                                aria-selected="${f.valor === filtro}" data-filtro="${f.valor}">
                            ${esc(f.texto)}${todas ? ` <span class="pestana-cuenta">${cuenta}</span>` : ""}
                        </button>`;
            }).join("");
        }

        function visibles() {
            const texto = busqueda.toLocaleLowerCase("es");
            return todas.filter((c) => (!filtro || c.estado === filtro)
                && (!texto || String(c.mesa) === texto || c.mozo.toLocaleLowerCase("es").includes(texto)));
        }

        function pintarLista() {

            if (!todas) return;

            const lista = visibles();
            const total = lista.reduce((s, c) => s + c.total, 0);

            $("resumen").textContent = `${plural(lista.length, "comanda", "comandas")} · total ${soles(total)}`
                + (todas.length >= CUANTAS ? ` · se muestran las últimas ${CUANTAS}` : "");

            if (!lista.length) {
                $("lista").innerHTML = vacio(todas.length
                    ? "Ninguna comanda coincide con el filtro."
                    : "Todavía no hay comandas registradas.", "lista");
                return;
            }

            $("lista").innerHTML = `
                <div class="tabla-envoltura">
                    <table class="tabla tabla-clic">
                        <thead>
                            <tr><th>Fecha</th><th>Mesa</th><th>Mozo</th><th>Estado</th><th class="numero">Productos</th><th class="numero">Total</th></tr>
                        </thead>
                        <tbody>
                            ${lista.map((c) => `
                                <tr data-comanda="${esc(c.id)}" tabindex="0">
                                    <td>${fechaHora(c.fecha)}</td>
                                    <td><strong>Mesa ${c.mesa}</strong></td>
                                    <td>${esc(c.mozo || "—")}</td>
                                    <td>${chipComanda(c.estado)}</td>
                                    <td class="numero">${c.cantidadItems || "—"}</td>
                                    <td class="numero">${esc(soles(c.total))}</td>
                                </tr>`).join("")}
                        </tbody>
                    </table>
                </div>`;
        }

        async function cargar() {

            $("lista").innerHTML = cargando();

            try {
                const resultado = await getDocs(query(collection(db, "comandas"), orderBy("fecha", "desc"), limit(CUANTAS)));
                if (!activo) return;
                todas = resultado.docs.map(comandaDe);
                pintarFiltros();
                pintarLista();
            } catch (e) {
                console.error(e);
                if (activo) $("lista").innerHTML = errorCarga("Error al cargar las comandas.");
            }
        }

        async function mostrarDetalle(comanda) {

            const modal = abrirModal({
                titulo: `Mesa ${comanda.mesa}`,
                contenido: cargando("Cargando productos…"),
                acciones: [{ texto: "Cerrar" }],
            });

            const lineas = (await cargarLineas([comanda.id])).get(comanda.id);

            const datos = `
                <dl class="datos">
                    <div><dt>Estado</dt><dd>${chipComanda(comanda.estado)}</dd></div>
                    <div><dt>Mozo</dt><dd>${esc(comanda.mozo || "—")}</dd></div>
                    <div><dt>Enviada</dt><dd>${fechaHora(comanda.fecha)}</dd></div>
                    ${comanda.fechaCobro ? `<div><dt>Cobrada</dt><dd>${fechaHora(comanda.fechaCobro)}${comanda.cobradoPor ? ` · ${esc(comanda.cobradoPor)}` : ""}</dd></div>` : ""}
                </dl>`;

            modal.cuerpo.innerHTML = datos + (lineas
                ? (lineas.length
                    ? `<ul class="resumen-lineas">${lineas.map((l) => `<li><span><b>${l.cantidad}×</b> ${esc(l.nombre)}</span><span>${esc(soles(l.cantidad * l.precio))}</span></li>`).join("")}</ul>`
                    : `<p class="texto-suave">Esta comanda no tiene productos registrados.</p>`)
                : `<p class="texto-suave">No se pudieron cargar los productos.</p>`)
                + `<p class="resumen-total"><span>Total</span><strong>${esc(soles(comanda.total))}</strong></p>`;
        }

        $("filtros").addEventListener("click", (e) => {
            const boton = e.target.closest("[data-filtro]");
            if (!boton) return;
            filtro = boton.dataset.filtro;
            pintarFiltros();
            pintarLista();
        });

        $("buscar").addEventListener("input", sinRebote((e) => {
            busqueda = e.target.value.trim();
            pintarLista();
        }));

        $("actualizar").addEventListener("click", cargar);

        function abrirFila(e) {
            const fila = e.target.closest("[data-comanda]");
            if (!fila) return;
            if (e.type === "keydown" && e.key !== "Enter" && e.key !== " ") return;
            e.preventDefault();
            const comanda = todas.find((c) => c.id === fila.dataset.comanda);
            if (comanda) mostrarDetalle(comanda);
        }

        $("lista").addEventListener("click", abrirFila);
        $("lista").addEventListener("keydown", abrirFila);

        pintarFiltros();
        cargar();

        return () => {
            activo = false;
        };
    },
};
