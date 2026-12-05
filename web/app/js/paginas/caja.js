// Caja (CajaActivity). Las cuentas aparecen en cuanto el mozo envia el
// pedido y desaparecen al cobrarlas, aqui o en otra caja abierta

import { sesion } from "../sesion.js";
import { db, collection, doc, getDocs, query, where, writeBatch } from "../firebase.js";
import {
    suscribir, reabrir, COMANDA, MESA, chipComanda, crearCacheDeLineas,
} from "../datos.js";
import {
    esc, icono, soles, hora, plural, inicioDelDia, minutosDesde, duracion,
    avisar, abrirModal, vacio, cargando, errorCarga,
} from "../ui.js";

export default {

    montar(raiz) {

        let activo = true;
        let abiertas = null;
        let cobradas = null;
        let mesas = null;
        let errorAbiertas = null;

        const lineas = crearCacheDeLineas(() => {
            if (activo) pintarCuentas();
        });

        raiz.innerHTML = `
            <section class="kpis kpis-3" id="kpis" aria-label="Resumen de caja"></section>

            <div class="caja-diseno">
                <section class="panel">
                    <header class="panel-cabecera">
                        <div><h3>Cuentas por cobrar</h3><p class="texto-suave" id="cuentas-resumen"></p></div>
                    </header>
                    <div id="cuentas">${cargando()}</div>
                </section>

                <section class="panel">
                    <header class="panel-cabecera">
                        <div><h3>Cobradas hoy</h3><p class="texto-suave" id="cobradas-resumen"></p></div>
                    </header>
                    <div id="cobradas">${cargando()}</div>
                </section>
            </div>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function cobradasDeHoy() {
            const hoy = inicioDelDia();
            return (cobradas || [])
                .filter((c) => c.fechaCobro && c.fechaCobro >= hoy)
                .sort((a, b) => b.fechaCobro - a.fechaCobro);
        }

        function pintarKpis() {

            const deHoy = cobradasDeHoy();
            const vendido = deHoy.reduce((s, c) => s + c.total, 0);
            const porCobrar = (abiertas || []).reduce((s, c) => s + c.total, 0);

            const tarjeta = (rotulo, valor, pie, nombreIcono, tono) => `
                <div class="kpi">
                    <span class="kpi-cabecera">
                        <span class="kpi-icono tono-${tono}">${icono(nombreIcono)}</span>
                        <span class="kpi-rotulo">${rotulo}</span>
                    </span>
                    <strong class="kpi-valor">${valor}</strong>
                    <span class="kpi-pie">${pie}</span>
                </div>`;

            $("kpis").innerHTML = [
                tarjeta("Por cobrar",
                    abiertas ? soles(porCobrar) : "—",
                    abiertas ? plural(abiertas.length, "cuenta abierta", "cuentas abiertas") : "",
                    "comanda", "magenta"),
                tarjeta("Vendido hoy",
                    cobradas ? soles(vendido) : "—",
                    cobradas ? plural(deHoy.length, "comanda cobrada", "comandas cobradas") : "",
                    "caja", "verde"),
                tarjeta("Ticket promedio",
                    cobradas ? soles(deHoy.length ? vendido / deHoy.length : 0) : "—",
                    "Lo que deja cada mesa, en promedio",
                    "reportes", "naranja"),
            ].join("");
        }

        function pintarCuentas() {

            if (errorAbiertas && !abiertas) {
                $("cuentas").innerHTML = `
                    <div class="vacio error">${icono("aviso")}
                        <p>No se pudieron cargar las cuentas.</p>
                        <button type="button" class="boton boton-neutro" data-reintentar>${icono("actualizar")}Reintentar</button>
                    </div>`;
                return;
            }

            if (!abiertas) return;

            const total = abiertas.reduce((s, c) => s + c.total, 0);
            $("cuentas-resumen").textContent = abiertas.length
                ? `${plural(abiertas.length, "cuenta", "cuentas")} · ${soles(total)}`
                : "";

            if (!abiertas.length) {
                $("cuentas").innerHTML = vacio("No hay cuentas por cobrar.");
                return;
            }

            // Por numero de mesa, que es como las pide el cliente
            const ordenadas = abiertas.slice().sort((a, b) => a.mesa - b.mesa || (a.fecha - b.fecha));

            $("cuentas").innerHTML = `<div class="cuentas">${ordenadas.map((c) => {

                const deLaComanda = lineas.de(c.id);

                return `
                <article class="cuenta">
                    <header class="ticket-cabecera">
                        <strong>Mesa ${c.mesa}</strong>
                        ${chipComanda(c.estado)}
                    </header>
                    <p class="ticket-meta">${esc(c.mozo || "—")} · ${hora(c.fecha)} · hace ${duracion(minutosDesde(c.fecha))}</p>
                    ${deLaComanda
                        ? `<ul class="cuenta-lineas">${deLaComanda.map((l) => `
                            <li><span><b>${l.cantidad}×</b> ${esc(l.nombre)}</span><span>${esc(soles(l.cantidad * l.precio))}</span></li>`).join("")}
                           </ul>`
                        : `<p class="texto-suave">Cargando productos…</p>`}
                    <footer class="cuenta-pie">
                        <span>Total</span>
                        <strong>${esc(soles(c.total))}</strong>
                    </footer>
                    <button type="button" class="boton boton-primario boton-bloque" data-cobrar="${esc(c.id)}">
                        ${icono("caja")}Cobrar
                    </button>
                </article>`;
            }).join("")}</div>`;
        }

        function pintarCobradas() {

            if (!cobradas) return;

            const deHoy = cobradasDeHoy();

            $("cobradas-resumen").textContent = deHoy.length
                ? `${plural(deHoy.length, "comanda", "comandas")} · ${soles(deHoy.reduce((s, c) => s + c.total, 0))}`
                : "";

            if (!deHoy.length) {
                $("cobradas").innerHTML = vacio("Todavía no se cobró nada hoy.", "caja");
                return;
            }

            $("cobradas").innerHTML = `
                <div class="tabla-envoltura">
                    <table class="tabla">
                        <thead><tr><th>Hora</th><th>Mesa</th><th>Cobró</th><th class="numero">Total</th></tr></thead>
                        <tbody>
                            ${deHoy.map((c) => `
                                <tr>
                                    <td>${hora(c.fechaCobro)}</td>
                                    <td>Mesa ${c.mesa}</td>
                                    <td>${esc(c.cobradoPor || "—")}</td>
                                    <td class="numero">${esc(soles(c.total))}</td>
                                </tr>`).join("")}
                        </tbody>
                    </table>
                </div>`;
        }

        // ---------- Cobrar ----------

        // La mesa se libera solo si no le queda otra cuenta abierta. Antes
        // de buscarla por numero se usa el documento exacto que guardo la
        // comanda, como hace la app Android con las comandas nuevas
        async function mesaParaLiberar(comanda) {

            const otras = (abiertas || []).filter((c) => c.id !== comanda.id
                && (comanda.mesaId ? c.mesaId === comanda.mesaId : c.mesa === comanda.mesa));

            if (otras.length) return null;

            if (comanda.mesaId) {
                // Si la mesa se elimino, actualizarla haria fallar todo el cobro
                const existe = !mesas || mesas.some((m) => m.id === comanda.mesaId);
                return existe ? doc(db, "mesas", comanda.mesaId) : null;
            }

            // Las comandas de antes solo guardaban el numero de la mesa
            const resultado = await getDocs(query(collection(db, "mesas"), where("numero", "==", comanda.mesa)));
            return resultado.empty ? null : resultado.docs[0].ref;
        }

        async function cobrar(comanda) {

            const empleado = sesion.empleado;
            const mesa = await mesaParaLiberar(comanda);

            const lote = writeBatch(db);

            lote.update(doc(db, "comandas", comanda.id), {
                estado: COMANDA.COBRADA,
                fechaCobro: new Date(),
                cobradoPor: empleado.nombre,
                cobradoPorId: empleado.id,
            });

            if (mesa) lote.update(mesa, { estado: MESA.LIBRE });

            await lote.commit();

            // No se recarga nada: la cuenta sale de la consulta en vivo
            if (activo) avisar(`Mesa ${comanda.mesa} cobrada · ${soles(comanda.total)}`);
        }

        raiz.addEventListener("click", (e) => {

            if (e.target.closest("[data-reintentar]")) {
                reabrir("abiertas");
                return;
            }

            const boton = e.target.closest("[data-cobrar]");
            if (!boton) return;

            const comanda = (abiertas || []).find((c) => c.id === boton.dataset.cobrar);
            if (!comanda) return;

            const deLaComanda = lineas.de(comanda.id) || [];

            abrirModal({
                titulo: `Cobrar mesa ${comanda.mesa}`,
                contenido: `
                    <p class="modal-mensaje">Atendió <strong>${esc(comanda.mozo || "—")}</strong> · ${chipComanda(comanda.estado)}</p>
                    ${deLaComanda.length ? `
                    <ul class="resumen-lineas">
                        ${deLaComanda.map((l) => `<li><span><b>${l.cantidad}×</b> ${esc(l.nombre)}</span><span>${esc(soles(l.cantidad * l.precio))}</span></li>`).join("")}
                    </ul>` : ""}
                    <p class="resumen-total"><span>Total a cobrar</span><strong>${esc(soles(comanda.total))}</strong></p>
                    ${comanda.estado !== COMANDA.LISTA
                        ? `<p class="nota-aviso">${icono("aviso")}Cocina todavía no marcó este pedido como listo.</p>`
                        : ""}`,
                acciones: [
                    { texto: "Cancelar" },
                    {
                        texto: "Cobrar",
                        tipo: "primario",
                        ocupado: "Cobrando…",
                        error: "No se pudo cobrar. Revise la conexión.",
                        alPulsar: () => cobrar(comanda),
                    },
                ],
            });
        });

        // ---------- Datos ----------

        const bajas = [

            suscribir("abiertas", (lista, error) => {
                if (!activo) return;
                abiertas = lista;
                errorAbiertas = error;
                if (lista) lineas.asegurar(lista.map((c) => c.id));
                pintarKpis();
                pintarCuentas();
            }),

            suscribir("cobradas", (lista, error) => {
                if (!activo) return;
                cobradas = lista;
                if (error && !lista) {
                    $("cobradas").innerHTML = errorCarga("No se pudo calcular la venta del día.");
                    return;
                }
                pintarKpis();
                pintarCobradas();
            }),

            suscribir("mesas", (lista) => {
                mesas = lista;
            }),
        ];

        pintarKpis();

        return () => {
            activo = false;
            bajas.forEach((baja) => baja());
        };
    },
};
