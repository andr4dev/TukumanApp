// Dashboard de inicio. Lo que se ve depende del puesto: la caja y el
// encargado ven el dinero; la mesera, el salon; la cocina, la cola de
// pedidos. Todo se mueve solo, sin recargar

import { sesion, permisos, ROLES } from "../sesion.js";
import {
    suscribir, COMANDA, MESA, chipComanda, porAntiguedad, crearCacheDeLineas,
} from "../datos.js";
import {
    esc, icono, soles, cantidad, plural, fechaLarga, inicioDelDia, mismoDia, DIAS_CORTOS,
    minutosDesde, duracion, vacio, cargando, errorCarga,
} from "../ui.js";
import { barrasVerticales, activarGlobos, ranking } from "../graficos.js";

function saludo() {
    const h = new Date().getHours();
    if (h < 12) return "Buenos días";
    if (h < 19) return "Buenas tardes";
    return "Buenas noches";
}

const MENSAJES = {
    [ROLES.ADMIN]: "Así va el local en este momento.",
    [ROLES.ENCARGADO]: "Así va el local en este momento.",
    [ROLES.MESERA]: "Toque una mesa para tomar su pedido.",
    [ROLES.COCINA]: "Los pedidos nuevos entran solos a la tiquetera.",
};

function tarjeta({ rotulo, valor, pie = "", iconoNombre, tono, enlace, medidor }) {

    const etiqueta = enlace ? "a" : "div";

    return `
        <${etiqueta} class="kpi" ${enlace ? `href="${enlace}"` : ""}>
            <span class="kpi-cabecera">
                <span class="kpi-icono tono-${tono}">${icono(iconoNombre)}</span>
                <span class="kpi-rotulo">${esc(rotulo)}</span>
            </span>
            <strong class="kpi-valor">${valor}</strong>
            ${medidor !== undefined
                ? `<span class="medidor" role="presentation"><span style="width:${Math.round(medidor * 100)}%"></span></span>`
                : ""}
            <span class="kpi-pie">${pie}</span>
        </${etiqueta}>`;
}

export default {

    montar(raiz) {

        const empleado = sesion.empleado;
        const verDinero = permisos.manejaCaja();
        const verAlmacen = permisos.administra();
        const atiende = permisos.atiendeMesas();
        const enCocina = permisos.trabajaEnCocina();

        const datos = { abiertas: null, mesas: null, cobradas: null, insumos: null };
        const errores = {};

        let activo = true;

        const lineas = crearCacheDeLineas(() => {
            if (activo) pintarTop();
        });

        const accesos = [
            atiende && `<a class="boton boton-primario" href="#/comanda">${icono("mas")}Nueva comanda</a>`,
            enCocina && `<a class="boton boton-neutro" href="#/cocina">${icono("cocina")}Abrir cocina</a>`,
            verDinero && `<a class="boton boton-neutro" href="#/caja">${icono("caja")}Ir a caja</a>`,
        ].filter(Boolean).join("");

        const primerNombre = (empleado.nombre || "").split(" ")[0];

        raiz.innerHTML = `
            <section class="bienvenida">
                <div>
                    <p class="sobretitulo">${esc(fechaLarga(new Date()))}</p>
                    <h2>${saludo()}, ${esc(primerNombre)}</h2>
                    <p class="texto-medio">${esc(MENSAJES[empleado.rol] || "")}</p>
                </div>
                <div class="acciones-rapidas">${accesos}</div>
            </section>

            <section class="kpis" id="kpis" aria-label="Indicadores en vivo"></section>

            <section class="tablero">
                ${verDinero ? `
                <article class="panel panel-ventas">
                    <header class="panel-cabecera">
                        <div><h3>Ventas de la semana</h3><p class="texto-suave" id="ventas-resumen"></p></div>
                    </header>
                    <div id="ventas">${cargando()}</div>
                </article>` : ""}

                <article class="panel panel-salon">
                    <header class="panel-cabecera">
                        <div><h3>Salón</h3><p class="texto-suave" id="salon-resumen"></p></div>
                        <span class="leyenda">
                            <span><i class="punto verde"></i>Libre</span>
                            <span><i class="punto naranja"></i>Ocupada</span>
                        </span>
                    </header>
                    <div id="salon">${cargando()}</div>
                </article>

                <article class="panel panel-curso">
                    <header class="panel-cabecera">
                        <div><h3>Comandas en curso</h3><p class="texto-suave" id="curso-resumen"></p></div>
                        ${enCocina ? `<a class="enlace" href="#/cocina">Cocina ${icono("flecha")}</a>`
                            : verDinero ? `<a class="enlace" href="#/caja">Caja ${icono("flecha")}</a>` : ""}
                    </header>
                    <div id="en-curso">${cargando()}</div>
                </article>

                ${verDinero ? `
                <article class="panel panel-top">
                    <header class="panel-cabecera">
                        <div><h3>Lo más pedido hoy</h3><p class="texto-suave" id="top-resumen"></p></div>
                    </header>
                    <div id="top">${cargando()}</div>
                </article>` : ""}

                ${verAlmacen ? `
                <article class="panel panel-almacen">
                    <header class="panel-cabecera">
                        <div><h3>Almacén</h3><p class="texto-suave" id="almacen-resumen"></p></div>
                        <a class="enlace" href="#/almacen">Ver todo ${icono("flecha")}</a>
                    </header>
                    <div id="alertas">${cargando()}</div>
                </article>` : ""}
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        // ---------- Indicadores ----------

        function pintarKpis() {

            const abiertas = datos.abiertas || [];
            const mesas = datos.mesas || [];

            const ocupadas = mesas.filter((m) => m.estado === MESA.OCUPADA).length;
            const porEmpezar = abiertas.filter((c) => c.estado === COMANDA.ENVIADA).length;
            const preparando = abiertas.filter((c) => c.estado === COMANDA.EN_COCINA).length;
            const listas = abiertas.filter((c) => c.estado === COMANDA.LISTA).length;

            const sinDatoComandas = !datos.abiertas;
            const guion = "—";

            const mesasTarjeta = tarjeta({
                rotulo: "Mesas ocupadas",
                valor: datos.mesas ? `${ocupadas}<small>/${mesas.length}</small>` : guion,
                pie: datos.mesas ? (mesas.length ? plural(mesas.length - ocupadas, "libre", "libres") : "Sin mesas registradas") : "",
                medidor: mesas.length ? ocupadas / mesas.length : 0,
                iconoNombre: "mesa",
                tono: "naranja",
                enlace: verAlmacen ? "#/mesas" : atiende ? "#/comanda" : "",
            });

            let html;

            if (verDinero) {

                const hoy = inicioDelDia();
                const ayer = inicioDelDia(-1);
                const cobradas = datos.cobradas || [];

                const deHoy = cobradas.filter((c) => c.fechaCobro && c.fechaCobro >= hoy);
                const deAyer = cobradas.filter((c) => c.fechaCobro && c.fechaCobro >= ayer && c.fechaCobro < hoy);

                const ventaHoy = deHoy.reduce((s, c) => s + c.total, 0);
                const ventaAyer = deAyer.reduce((s, c) => s + c.total, 0);
                const porCobrar = abiertas.reduce((s, c) => s + c.total, 0);

                // A esta hora ayer aun no se habia vendido todo, asi que la
                // comparacion es con lo vendido ayer hasta la misma hora
                const mismaHoraAyer = new Date(Date.now() - 24 * 3600 * 1000);
                const ayerHastaAhora = deAyer
                    .filter((c) => c.fechaCobro <= mismaHoraAyer)
                    .reduce((s, c) => s + c.total, 0);

                let tendencia = "";
                if (ayerHastaAhora > 0) {
                    const cambio = Math.round(((ventaHoy - ayerHastaAhora) / ayerHastaAhora) * 100);
                    tendencia = cambio >= 0
                        ? `<span class="tendencia sube">▲ ${cambio}%</span> vs. ayer a esta hora`
                        : `<span class="tendencia baja">▼ ${Math.abs(cambio)}%</span> vs. ayer a esta hora`;
                } else if (ventaAyer > 0) {
                    tendencia = `Ayer: ${soles(ventaAyer)}`;
                }

                const promedio = deHoy.length ? ventaHoy / deHoy.length : 0;

                html = [
                    tarjeta({
                        rotulo: "Ventas de hoy",
                        valor: datos.cobradas ? soles(ventaHoy) : guion,
                        pie: datos.cobradas
                            ? `${plural(deHoy.length, "cobrada", "cobradas")}${deHoy.length ? ` · ticket prom. ${soles(promedio)}` : ""}${tendencia ? `<br>${tendencia}` : ""}`
                            : (errores.cobradas ? "Sin conexión" : ""),
                        iconoNombre: "caja",
                        tono: "verde",
                        enlace: "#/caja",
                    }),
                    tarjeta({
                        rotulo: "Por cobrar",
                        valor: sinDatoComandas ? guion : soles(porCobrar),
                        pie: sinDatoComandas ? "" : plural(abiertas.length, "cuenta abierta", "cuentas abiertas"),
                        iconoNombre: "comanda",
                        tono: "magenta",
                        enlace: "#/caja",
                    }),
                    mesasTarjeta,
                    tarjeta({
                        rotulo: "En cocina",
                        valor: sinDatoComandas ? guion : String(porEmpezar + preparando),
                        pie: sinDatoComandas ? "" : `${porEmpezar} por empezar · ${plural(listas, "lista", "listas")} para servir`,
                        iconoNombre: "cocina",
                        tono: "ambar",
                        enlace: enCocina ? "#/cocina" : "",
                    }),
                ];

            } else {

                html = [
                    mesasTarjeta,
                    tarjeta({
                        rotulo: "Por empezar",
                        valor: sinDatoComandas ? guion : String(porEmpezar),
                        pie: "Pedidos que cocina aún no toma",
                        iconoNombre: "comanda",
                        tono: "ambar",
                        enlace: enCocina ? "#/cocina" : "",
                    }),
                    tarjeta({
                        rotulo: "En preparación",
                        valor: sinDatoComandas ? guion : String(preparando),
                        pie: "Cocina ya los está haciendo",
                        iconoNombre: "cocina",
                        tono: "magenta",
                        enlace: enCocina ? "#/cocina" : "",
                    }),
                    tarjeta({
                        rotulo: "Listas para servir",
                        valor: sinDatoComandas ? guion : String(listas),
                        pie: listas ? "Pasar a recoger a cocina" : "Nada esperando",
                        iconoNombre: "check",
                        tono: "verde",
                    }),
                ];
            }

            $("kpis").innerHTML = html.join("");
        }

        // ---------- Salon ----------

        // Lo abierto de cada mesa. Las comandas antiguas solo guardaban el
        // numero de la mesa, por eso se busca tambien por numero
        function cuentasDe(mesa) {
            return (datos.abiertas || []).filter((c) =>
                c.mesaId ? c.mesaId === mesa.id : c.mesa === mesa.numero);
        }

        function pintarSalon() {

            if (errores.mesas) {
                $("salon").innerHTML = errorCarga("No se pudieron cargar las mesas.");
                return;
            }

            if (!datos.mesas) return;

            const mesas = datos.mesas;

            if (!mesas.length) {
                $("salon").innerHTML = vacio("Aún no hay mesas registradas.", "mesa");
                $("salon-resumen").textContent = "";
                return;
            }

            const ocupadas = mesas.filter((m) => m.estado === MESA.OCUPADA).length;
            $("salon-resumen").textContent = `${ocupadas} ocupadas · ${mesas.length - ocupadas} libres`;

            $("salon").innerHTML = `<div class="salon">${mesas.map((mesa) => {

                const ocupada = mesa.estado === MESA.OCUPADA;
                const cuentas = cuentasDe(mesa);
                const total = cuentas.reduce((s, c) => s + c.total, 0);
                const primera = cuentas.slice().sort(porAntiguedad)[0];
                const espera = primera ? duracion(minutosDesde(primera.fecha)) : "";

                const detalle = ocupada
                    ? (verDinero && total ? soles(total) : espera || "Ocupada")
                    : `${mesa.capacidad} pers.`;

                const titulo = `Mesa ${mesa.numero} · ${ocupada ? "Ocupada" : "Libre"}`
                    + (mesa.zona ? ` · ${mesa.zona}` : "")
                    + (cuentas.length ? ` · ${plural(cuentas.length, "comanda", "comandas")}` : "");

                const contenido = `
                    <strong>${mesa.numero}</strong>
                    <small>${ocupada ? "Ocupada" : "Libre"}</small>
                    <em>${esc(detalle)}</em>`;

                return atiende
                    ? `<a class="mesa-mini ${ocupada ? "ocupada" : "libre"}" href="#/comanda?mesa=${encodeURIComponent(mesa.id)}" title="${esc(titulo)} · tomar pedido" aria-label="${esc(titulo)}">${contenido}</a>`
                    : `<div class="mesa-mini ${ocupada ? "ocupada" : "libre"}" title="${esc(titulo)}">${contenido}</div>`;
            }).join("")}</div>`;
        }

        // ---------- Comandas en curso ----------

        function pintarEnCurso() {

            if (errores.abiertas) {
                $("en-curso").innerHTML = errorCarga("No se pudieron cargar las comandas.");
                return;
            }

            if (!datos.abiertas) return;

            const abiertas = datos.abiertas.slice().sort(porAntiguedad);

            $("curso-resumen").textContent = abiertas.length
                ? `${plural(abiertas.length, "comanda abierta", "comandas abiertas")}, primero la que más espera`
                : "";

            if (!abiertas.length) {
                $("en-curso").innerHTML = vacio("No hay comandas abiertas en este momento.");
                return;
            }

            const visibles = abiertas.slice(0, 7);

            $("en-curso").innerHTML = `
                <ul class="filas">
                    ${visibles.map((c) => {
                        const minutos = minutosDesde(c.fecha);
                        const demora = c.estado !== COMANDA.LISTA && minutos >= 25 ? "alta"
                            : c.estado !== COMANDA.LISTA && minutos >= 15 ? "media" : "";
                        const propia = c.mozoId && c.mozoId === empleado.id;
                        return `
                        <li class="fila">
                            <span class="fila-mesa">${c.mesa}</span>
                            <span class="fila-info">
                                <strong>Mesa ${c.mesa}${propia ? ` <span class="marca-propia">Suya</span>` : ""}</strong>
                                <small>${esc(c.mozo || "—")} · <span class="espera ${demora}">${minutos === null ? "" : duracion(minutos)}</span></small>
                            </span>
                            ${chipComanda(c.estado)}
                            ${verDinero ? `<span class="fila-monto">${soles(c.total)}</span>` : ""}
                        </li>`;
                    }).join("")}
                </ul>
                ${abiertas.length > visibles.length
                    ? `<p class="texto-suave pie-lista">y ${plural(abiertas.length - visibles.length, "comanda más", "comandas más")}</p>`
                    : ""}`;
        }

        // ---------- Ventas de la semana ----------

        function pintarVentas() {

            if (!verDinero) return;

            if (errores.cobradas) {
                $("ventas").innerHTML = errorCarga("No se pudo calcular la venta.");
                return;
            }

            if (!datos.cobradas) return;

            const dias = [];

            for (let i = -6; i <= 0; i++) {
                const inicio = inicioDelDia(i);
                const delDia = datos.cobradas.filter((c) => mismoDia(c.fechaCobro, inicio));
                dias.push({
                    etiqueta: i === 0 ? "Hoy" : DIAS_CORTOS[inicio.getDay()],
                    sub: String(inicio.getDate()),
                    valor: delDia.reduce((s, c) => s + c.total, 0),
                    detalle: plural(delDia.length, "comanda", "comandas"),
                    destacar: i === 0,
                });
            }

            const total = dias.reduce((s, d) => s + d.valor, 0);
            const cuantas = datos.cobradas.length;

            $("ventas-resumen").textContent = `${soles(total)} en 7 días · ${plural(cuantas, "comanda cobrada", "comandas cobradas")}`;

            $("ventas").innerHTML = barrasVerticales(dias, { titulo: "Ventas de los últimos 7 días" })
                + (total === 0 ? `<p class="texto-suave nota-grafico">Todavía no hay ventas cobradas esta semana.</p>` : "");

            activarGlobos($("ventas"));
        }

        // ---------- Lo mas pedido hoy ----------

        function pintarTop() {

            if (!verDinero) return;

            if (!datos.abiertas || !datos.cobradas) return;

            const hoy = inicioDelDia();

            const deHoy = new Map();
            [...datos.abiertas, ...datos.cobradas]
                .filter((c) => c.fecha && c.fecha >= hoy)
                .forEach((c) => deHoy.set(c.id, c));

            const ids = [...deHoy.keys()];

            lineas.asegurar(ids);

            const pendientes = ids.filter((id) => !lineas.de(id));

            const cuenta = new Map();

            ids.forEach((id) => {
                (lineas.de(id) || []).forEach((linea) => {
                    cuenta.set(linea.nombre, (cuenta.get(linea.nombre) || 0) + linea.cantidad);
                });
            });

            const orden = [...cuenta.entries()].sort((a, b) => b[1] - a[1]);
            const unidades = orden.reduce((s, [, n]) => s + n, 0);

            if (!orden.length) {
                $("top").innerHTML = pendientes.length ? cargando() : vacio("Todavía no hay pedidos hoy.", "producto");
                $("top-resumen").textContent = "";
                return;
            }

            $("top-resumen").textContent = `${plural(unidades, "unidad pedida", "unidades pedidas")} en ${plural(ids.length, "comanda", "comandas")}`;

            $("top").innerHTML = ranking(orden.slice(0, 6).map(([nombre, n]) => ({
                etiqueta: nombre,
                valor: n,
                texto: `${n}`,
            })));
        }

        // ---------- Almacen ----------

        function pintarAlmacen() {

            if (!verAlmacen) return;

            if (errores.insumos) {
                $("alertas").innerHTML = errorCarga("No se pudo revisar el almacén.");
                return;
            }

            if (!datos.insumos) return;

            const agotados = datos.insumos.filter((i) => i.agotado);
            const porAcabarse = datos.insumos.filter((i) => i.porAcabarse);

            $("almacen-resumen").textContent = datos.insumos.length
                ? `${plural(datos.insumos.length, "artículo", "artículos")} · ${agotados.length} agotados · ${porAcabarse.length} por acabarse`
                : "";

            if (!datos.insumos.length) {
                $("alertas").innerHTML = vacio("Aún no hay artículos en el almacén.", "almacen");
                return;
            }

            if (!agotados.length && !porAcabarse.length) {
                $("alertas").innerHTML = vacio("Todo el almacén está por encima del mínimo.");
                return;
            }

            const lista = [
                ...agotados.map((i) => ({ i, chip: `<span class="chip chip-rojo"><i></i>Agotado</span>` })),
                ...porAcabarse.map((i) => ({ i, chip: `<span class="chip chip-ambar"><i></i>Por acabarse</span>` })),
            ];

            $("alertas").innerHTML = `
                <ul class="filas">
                    ${lista.slice(0, 6).map(({ i, chip }) => `
                        <li class="fila">
                            <span class="fila-info">
                                <strong title="${esc(i.nombre)}">${esc(i.nombre)}</strong>
                                <small>Quedan ${esc(cantidad(i.stock))} ${esc(i.unidad)} · mín. ${esc(cantidad(i.stockMinimo))}</small>
                            </span>
                            ${chip}
                        </li>`).join("")}
                </ul>
                ${lista.length > 6 ? `<p class="texto-suave pie-lista">y ${lista.length - 6} más</p>` : ""}`;
        }

        // ---------- Suscripciones ----------

        function oyente(clave, ...pintores) {
            return (lista, error) => {
                if (!activo) return;
                datos[clave] = lista;
                errores[clave] = error;
                pintarKpis();
                pintores.forEach((pintar) => pintar());
            };
        }

        pintarKpis();

        const bajas = [
            suscribir("abiertas", oyente("abiertas", pintarEnCurso, pintarSalon, pintarTop)),
            suscribir("mesas", oyente("mesas", pintarSalon)),
        ];

        if (verDinero) bajas.push(suscribir("cobradas", oyente("cobradas", pintarVentas, pintarTop)));
        if (verAlmacen) bajas.push(suscribir("almacen", oyente("insumos", pintarAlmacen)));

        // Los minutos de espera avanzan aunque no cambie nada en la base
        const reloj = setInterval(() => {
            pintarEnCurso();
            pintarSalon();
        }, 30000);

        return () => {
            activo = false;
            clearInterval(reloj);
            bajas.forEach((baja) => baja());
        };
    },
};
