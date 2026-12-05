// Historial del almacen (MovimientosActivity). No se corrige: si alguien
// se equivoco, se registra el movimiento contrario

import { db, collection, getDocs, query, orderBy, limit } from "../firebase.js";
import {
    esc, icono, cantidad, fechaDe, fechaCorta, plural, vacio, cargando, errorCarga, sinRebote,
} from "../ui.js";

const CUANTOS = 300;

const FILTROS = [
    { valor: "", texto: "Todos" },
    { valor: "INGRESO", texto: "Ingresos" },
    { valor: "SALIDA", texto: "Salidas" },
];

export default {

    montar(raiz) {

        let activo = true;
        let todos = null;
        let filtro = "";
        let busqueda = "";

        raiz.innerHTML = `
            <section class="panel">
                <div class="barra-filtros">
                    <div class="pestanas" id="filtros" role="tablist" aria-label="Tipo"></div>
                    <label class="buscador">
                        ${icono("buscar")}
                        <input type="search" id="buscar" placeholder="Artículo o persona" aria-label="Buscar">
                    </label>
                    <a class="boton boton-neutro" href="#/almacen">${icono("almacen")}Ir al almacén</a>
                </div>
                <p class="texto-suave resumen-lista" id="resumen"></p>
                <div id="lista">${cargando()}</div>
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function pintar() {

            if (!todos) return;

            const ingresos = todos.filter((m) => m.tipo === "INGRESO").length;

            $("filtros").innerHTML = FILTROS.map((f) => {
                const cuenta = !f.valor ? todos.length : f.valor === "INGRESO" ? ingresos : todos.length - ingresos;
                return `<button type="button" role="tab" class="pestana ${f.valor === filtro ? "activa" : ""}" aria-selected="${f.valor === filtro}" data-filtro="${f.valor}">
                    ${f.texto} <span class="pestana-cuenta">${cuenta}</span></button>`;
            }).join("");

            $("resumen").textContent = `${plural(ingresos, "ingreso", "ingresos")} · ${plural(todos.length - ingresos, "salida", "salidas")}`
                + (todos.length >= CUANTOS ? ` · se muestran los últimos ${CUANTOS}` : "");

            const texto = busqueda.toLocaleLowerCase("es");

            const lista = todos.filter((m) => (!filtro || m.tipo === filtro)
                && (!texto || m.nombre.toLocaleLowerCase("es").includes(texto)
                    || m.usuario.toLocaleLowerCase("es").includes(texto)));

            if (!lista.length) {
                $("lista").innerHTML = vacio(todos.length
                    ? "Ningún movimiento coincide con el filtro."
                    : "Todavía no hay movimientos. Se registran desde el almacén.", "movimientos");
                return;
            }

            $("lista").innerHTML = `
                <div class="tabla-envoltura">
                    <table class="tabla">
                        <thead>
                            <tr><th>Fecha</th><th>Artículo</th><th>Tipo</th><th class="numero">Cantidad</th><th>Motivo</th><th>Registró</th></tr>
                        </thead>
                        <tbody>
                            ${lista.map((m) => {
                                const ingreso = m.tipo === "INGRESO";
                                return `
                                <tr>
                                    <td>${fechaCorta(m.fecha)}</td>
                                    <td><strong>${esc(m.nombre)}</strong></td>
                                    <td>${ingreso
                                        ? `<span class="chip chip-verde"><i></i>Ingreso</span>`
                                        : `<span class="chip chip-neutro"><i></i>Salida</span>`}</td>
                                    <td class="numero"><strong>${ingreso ? "+" : "−"}${esc(cantidad(m.cantidad))}</strong></td>
                                    <td>${esc(m.motivo || "—")}</td>
                                    <td>${esc(m.usuario || "—")}</td>
                                </tr>`;
                            }).join("")}
                        </tbody>
                    </table>
                </div>`;
        }

        $("filtros").addEventListener("click", (e) => {
            const boton = e.target.closest("[data-filtro]");
            if (!boton) return;
            filtro = boton.dataset.filtro;
            pintar();
        });

        $("buscar").addEventListener("input", sinRebote((e) => {
            busqueda = e.target.value.trim();
            pintar();
        }));

        // Del mas nuevo al mas viejo. El orden lo da Firestore
        getDocs(query(collection(db, "movimientos"), orderBy("fecha", "desc"), limit(CUANTOS)))
            .then((resultado) => {
                if (!activo) return;
                todos = resultado.docs.map((documento) => {
                    const d = documento.data();
                    return {
                        id: documento.id,
                        nombre: d.nombre || "",
                        tipo: d.tipo || "",
                        cantidad: Number(d.cantidad) || 0,
                        motivo: d.motivo || "",
                        usuario: d.usuario || "",
                        fecha: fechaDe(d.fecha),
                    };
                });
                pintar();
            })
            .catch((e) => {
                console.error(e);
                if (activo) $("lista").innerHTML = errorCarga("Error al cargar los movimientos.");
            });

        return () => {
            activo = false;
        };
    },
};
