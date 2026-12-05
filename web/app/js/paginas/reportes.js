// Reportes (ReportesActivity): un resumen de cada parte del local, con
// los mismos numeros que la app Android, y listo para imprimir

import { db, collection, getDocs } from "../firebase.js";
import { COMANDA, MESA, insumoDe } from "../datos.js";
import { ROLES } from "../sesion.js";
import { esc, icono, soles, cantidad, plural, fechaHora, cargando, errorCarga } from "../ui.js";
import { ranking } from "../graficos.js";

function bloque(titulo, nombreIcono, tono, filas, extra = "") {
    return `
        <article class="panel reporte">
            <header class="panel-cabecera">
                <div class="reporte-titulo"><span class="kpi-icono tono-${tono}">${icono(nombreIcono)}</span><h3>${esc(titulo)}</h3></div>
            </header>
            <dl class="cifras">
                ${filas.map(([rotulo, valor, destacar]) => `
                    <div class="${destacar ? "destacada" : ""}"><dt>${esc(rotulo)}</dt><dd>${valor}</dd></div>`).join("")}
            </dl>
            ${extra}
        </article>`;
}

export default {

    montar(raiz) {

        let activo = true;

        raiz.innerHTML = `
            <div class="barra-herramientas">
                <p class="texto-medio" id="generado"></p>
                <span class="grupo-botones">
                    <button type="button" class="boton boton-neutro" id="actualizar">${icono("actualizar")}Actualizar</button>
                    <button type="button" class="boton boton-neutro" id="imprimir">${icono("imprimir")}Imprimir</button>
                </span>
            </div>
            <div id="alerta"></div>
            <div class="rejilla-reportes" id="reportes">${cargando("Preparando los reportes…")}</div>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        $("imprimir").addEventListener("click", () => window.print());

        // Cada coleccion se pide por separado: si una falla, las demas igual
        // se muestran
        async function leer(nombre) {
            try {
                const resultado = await getDocs(collection(db, nombre));
                return resultado.docs;
            } catch (e) {
                console.error(e);
                return null;
            }
        }

        async function cargar() {

            $("reportes").innerHTML = cargando("Preparando los reportes…");
            $("alerta").innerHTML = "";

            const [productos, categorias, empleados, mesas, comandas, almacen] = await Promise.all(
                ["productos", "categorias", "empleados", "mesas", "comandas", "almacen"].map(leer));

            if (!activo) return;

            const fallo = errorCarga("No se pudo cargar");
            const html = [];

            // ---------- Carta ----------
            if (productos) {
                const datos = productos.map((d) => d.data());
                const disponibles = datos.filter((p) => p.disponible !== false).length;
                const suma = datos.reduce((s, p) => s + (Number(p.precio) || 0), 0);
                html.push(bloque("Carta", "producto", "naranja", [
                    ["Productos", datos.length, true],
                    ["Disponibles", disponibles],
                    ["Agotados", datos.length - disponibles],
                    ["Precio promedio", soles(datos.length ? suma / datos.length : 0)],
                    ["Categorías", categorias ? categorias.length : "—"],
                ]));
            } else {
                html.push(`<article class="panel reporte"><h3>Carta</h3>${fallo}</article>`);
            }

            // ---------- Personal ----------
            if (empleados) {
                const datos = empleados.map((d) => d.data());
                const por = (rol) => datos.filter((e) => e.rol === rol).length;
                html.push(bloque("Personal", "personal", "magenta", [
                    ["Empleados", datos.length, true],
                    ["Meseras", por(ROLES.MESERA)],
                    ["Encargados", por(ROLES.ENCARGADO)],
                    ["Cocina", por(ROLES.COCINA)],
                    ["Administradores", por(ROLES.ADMIN)],
                    ["Inactivos", datos.filter((e) => e.activo === false).length],
                ]));
            } else {
                html.push(`<article class="panel reporte"><h3>Personal</h3>${fallo}</article>`);
            }

            // ---------- Mesas ----------
            if (mesas) {
                const datos = mesas.map((d) => d.data());
                const ocupadas = datos.filter((m) => m.estado === MESA.OCUPADA).length;
                html.push(bloque("Mesas", "mesa", "verde", [
                    ["Mesas", datos.length, true],
                    ["Ocupadas", ocupadas],
                    ["Libres", datos.length - ocupadas],
                    ["Capacidad total", plural(datos.reduce((s, m) => s + (Number(m.capacidad) || 0), 0), "persona", "personas")],
                ]));
            } else {
                html.push(`<article class="panel reporte"><h3>Mesas</h3>${fallo}</article>`);
            }

            // ---------- Comandas ----------
            if (comandas) {
                const datos = comandas.map((d) => d.data());
                const cobradas = datos.filter((c) => c.estado === COMANDA.COBRADA);
                // Solo se suman las cobradas: las demas todavia pueden cambiar
                const vendido = cobradas.reduce((s, c) => s + (Number(c.total) || 0), 0);

                // Quien atendio mas mesas, entre las cobradas
                const porMozo = new Map();
                cobradas.forEach((c) => {
                    const nombre = c.mozo || "Sin nombre";
                    porMozo.set(nombre, (porMozo.get(nombre) || 0) + (Number(c.total) || 0));
                });
                const mejores = [...porMozo.entries()].sort((a, b) => b[1] - a[1]).slice(0, 5);

                html.push(bloque("Comandas", "comanda", "ambar", [
                    ["Comandas", datos.length, true],
                    ["Sin cobrar", datos.length - cobradas.length],
                    ["Cobradas", cobradas.length],
                    ["Vendido", soles(vendido), true],
                    ["Ticket promedio", soles(cobradas.length ? vendido / cobradas.length : 0)],
                ], mejores.length ? `
                    <h4 class="subtitulo-grupo">Venta por mozo</h4>
                    ${ranking(mejores.map(([nombre, total]) => ({ etiqueta: nombre, valor: total, texto: soles(total) })))}` : ""));
            } else {
                html.push(`<article class="panel reporte"><h3>Comandas</h3>${fallo}</article>`);
            }

            // ---------- Almacen ----------
            if (almacen) {
                const datos = almacen.map(insumoDe);
                const agotados = datos.filter((i) => i.agotado);
                const porAcabarse = datos.filter((i) => i.porAcabarse);

                html.push(bloque("Almacén", "almacen", "naranja", [
                    ["Artículos", datos.length, true],
                    ["Bebidas", datos.filter((i) => i.tipo === "Bebida").length],
                    ["Gaseosas", datos.filter((i) => i.tipo === "Gaseosa").length],
                    ["Agotados", agotados.length],
                    ["Por acabarse", porAcabarse.length],
                ]));

                // Si no falta nada no se muestra ninguna alerta
                if (agotados.length || porAcabarse.length) {
                    $("alerta").innerHTML = `
                        <div class="alerta ${agotados.length ? "alerta-critica" : "alerta-aviso"}" role="alert">
                            ${icono("aviso")}
                            <div>
                                <strong>${agotados.length
                                    ? `¡Faltan ${plural(agotados.length, "artículo", "artículos")} en almacén!`
                                    : `Hay ${plural(porAcabarse.length, "artículo", "artículos")} por acabarse`}</strong>
                                <ul>
                                    ${agotados.map((i) => `<li><b>Agotado</b> ${esc(i.nombre)}</li>`).join("")}
                                    ${porAcabarse.map((i) => `<li><b>Por acabarse</b> ${esc(i.nombre)} (queda ${esc(cantidad(i.stock))} ${esc(i.unidad)})</li>`).join("")}
                                </ul>
                            </div>
                            <a class="boton boton-neutro" href="#/almacen">Ir al almacén</a>
                        </div>`;
                }
            } else {
                html.push(`<article class="panel reporte"><h3>Almacén</h3>${fallo}</article>`);
            }

            $("reportes").innerHTML = html.join("");
            $("generado").textContent = `Generado el ${fechaHora(new Date())}`;
        }

        $("actualizar").addEventListener("click", cargar);

        cargar();

        return () => {
            activo = false;
        };
    },
};
