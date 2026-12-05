// Almacen (AlmacenActivity). Lo que hay en bodega para preparar la carta:
// botellas, gaseosas, insumos y descartables, con aviso de lo que falta

import { sesion } from "../sesion.js";
import { db, collection, doc, addDoc, writeBatch, increment } from "../firebase.js";
import { suscribir, TIPOS_INSUMO } from "../datos.js";
import {
    esc, icono, cantidad, leerNumero, plural, avisar, abrirModal, vacio, cargando, errorCarga, sinRebote,
} from "../ui.js";

export default {

    montar(raiz) {

        let activo = true;
        let insumos = null;
        let filtro = "";
        let busqueda = "";

        raiz.innerHTML = `
            <section class="panel">
                <header class="panel-cabecera">
                    <div><h3>Nuevo artículo</h3><p class="texto-suave">Entra con stock cero. Después registre su ingreso.</p></div>
                    <a class="enlace" href="#/movimientos">Ver movimientos ${icono("flecha")}</a>
                </header>
                <form class="formulario-linea" id="nuevo" novalidate>
                    <label class="campo campo-ancho"><span>Nombre</span><input name="nombre" type="text" maxlength="60" placeholder="Pisco quebranta" required></label>
                    <label class="campo"><span>Tipo</span>
                        <select name="tipo">${TIPOS_INSUMO.map((t) => `<option>${t}</option>`).join("")}</select>
                    </label>
                    <label class="campo"><span>Unidad</span><input name="unidad" type="text" maxlength="20" placeholder="botellas" required></label>
                    <label class="campo"><span>Stock mínimo</span><input name="minimo" type="text" inputmode="decimal" placeholder="0"></label>
                    <button type="submit" class="boton boton-primario">${icono("mas")}Agregar</button>
                </form>
            </section>

            <section class="panel">
                <div class="barra-filtros">
                    <div class="pestanas" id="filtros" role="tablist" aria-label="Filtrar"></div>
                    <label class="buscador">
                        ${icono("buscar")}
                        <input type="search" id="buscar" placeholder="Buscar artículo" aria-label="Buscar artículo">
                    </label>
                </div>
                <p class="texto-suave resumen-lista" id="resumen"></p>
                <div id="lista">${cargando()}</div>
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function chipStock(insumo) {
            if (insumo.agotado) return `<span class="chip chip-rojo"><i></i>Agotado</span>`;
            if (insumo.porAcabarse) return `<span class="chip chip-ambar"><i></i>Por acabarse</span>`;
            return `<span class="chip chip-verde"><i></i>En stock</span>`;
        }

        function pintarFiltros() {

            const opciones = [
                { valor: "", texto: "Todos", cuenta: insumos ? insumos.length : 0 },
                { valor: "alerta", texto: "Con alerta", cuenta: insumos ? insumos.filter((i) => i.agotado || i.porAcabarse).length : 0 },
                ...TIPOS_INSUMO.map((t) => ({ valor: t, texto: t, cuenta: insumos ? insumos.filter((i) => i.tipo === t).length : 0 })),
            ];

            $("filtros").innerHTML = opciones.map((o) => `
                <button type="button" role="tab" class="pestana ${o.valor === filtro ? "activa" : ""}" aria-selected="${o.valor === filtro}" data-filtro="${esc(o.valor)}">
                    ${esc(o.texto)} <span class="pestana-cuenta">${o.cuenta}</span>
                </button>`).join("");
        }

        function pintar() {

            if (!insumos) return;

            const agotados = insumos.filter((i) => i.agotado).length;
            const porAcabarse = insumos.filter((i) => i.porAcabarse).length;

            $("resumen").textContent = insumos.length
                ? `${plural(insumos.length, "artículo", "artículos")} · ${agotados} agotados · ${porAcabarse} por acabarse`
                : "";

            pintarFiltros();

            const texto = busqueda.toLocaleLowerCase("es");

            // Primero lo que falta, que es lo que hay que reponer
            const gravedad = (i) => (i.agotado ? 0 : i.porAcabarse ? 1 : 2);

            const lista = insumos
                .filter((i) => !filtro
                    || (filtro === "alerta" ? i.agotado || i.porAcabarse : i.tipo === filtro))
                .filter((i) => !texto || i.nombre.toLocaleLowerCase("es").includes(texto))
                .sort((a, b) => gravedad(a) - gravedad(b) || a.nombre.localeCompare(b.nombre, "es"));

            if (!lista.length) {
                $("lista").innerHTML = vacio(insumos.length
                    ? "Ningún artículo coincide con el filtro."
                    : "El almacén está vacío. Agregue el primer artículo arriba.", "almacen");
                return;
            }

            $("lista").innerHTML = `
                <div class="tabla-envoltura">
                    <table class="tabla">
                        <thead>
                            <tr><th>Artículo</th><th class="numero">Stock</th><th class="numero">Mínimo</th><th>Estado</th><th class="acciones-celda"><span class="sr-only">Acciones</span></th></tr>
                        </thead>
                        <tbody>
                            ${lista.map((i) => `
                                <tr>
                                    <td><strong>${esc(i.nombre)}</strong><small class="bajo">${esc(i.tipo)}</small></td>
                                    <td class="numero"><strong>${esc(cantidad(i.stock))}</strong> <small>${esc(i.unidad)}</small></td>
                                    <td class="numero">${esc(cantidad(i.stockMinimo))}</td>
                                    <td>${chipStock(i)}</td>
                                    <td class="acciones-celda">
                                        <button type="button" class="boton boton-pequeno boton-neutro" data-ingreso="${esc(i.id)}" aria-label="Registrar ingreso de ${esc(i.nombre)}">${icono("mas")}Ingreso</button>
                                        <button type="button" class="boton boton-pequeno boton-neutro" data-salida="${esc(i.id)}" aria-label="Registrar salida de ${esc(i.nombre)}" ${i.stock <= 0 ? "disabled" : ""}>${icono("menos")}Salida</button>
                                    </td>
                                </tr>`).join("")}
                        </tbody>
                    </table>
                </div>`;
        }

        $("nuevo").addEventListener("submit", async (e) => {

            e.preventDefault();

            const formulario = e.target;
            const nombre = formulario.nombre.value.trim();
            const unidad = formulario.unidad.value.trim();
            const textoMinimo = formulario.minimo.value.trim();

            if (!nombre || !unidad) {
                avisar("Escriba el nombre y la unidad", "error");
                return;
            }

            const minimo = textoMinimo ? leerNumero(textoMinimo) : 0;

            if (!Number.isFinite(minimo) || minimo < 0) {
                avisar("El stock mínimo no es válido", "error");
                return;
            }

            // Dos articulos con el mismo nombre confunden al reponer
            if ((insumos || []).some((i) => i.nombre.toLocaleLowerCase("es") === nombre.toLocaleLowerCase("es"))) {
                avisar("Ese artículo ya existe", "error");
                return;
            }

            const boton = formulario.querySelector("button[type=submit]");
            boton.disabled = true;

            try {
                await addDoc(collection(db, "almacen"), {
                    nombre,
                    tipo: formulario.tipo.value,
                    unidad,
                    stock: 0,
                    stockMinimo: minimo,
                });
                if (!activo) return;
                avisar("Artículo agregado. Registre su ingreso para cargar el stock.");
                formulario.nombre.value = "";
                formulario.unidad.value = "";
                formulario.minimo.value = "";
                formulario.nombre.focus();
            } catch (error) {
                console.error(error);
                avisar("Error al guardar el artículo", "error");
            } finally {
                boton.disabled = false;
            }
        });

        // El stock nuevo y el registro del movimiento se guardan juntos,
        // para que el historial siempre cuadre con lo que hay en almacen
        function pedirMovimiento(insumo, esIngreso) {

            const tipo = esIngreso ? "INGRESO" : "SALIDA";

            abrirModal({
                titulo: `${esIngreso ? "Ingreso" : "Salida"} de ${insumo.nombre}`,
                contenido: `
                    <p class="modal-mensaje">Stock actual: <strong>${esc(cantidad(insumo.stock))} ${esc(insumo.unidad)}</strong> · mínimo ${esc(cantidad(insumo.stockMinimo))}</p>
                    <label class="campo"><span>Cantidad en ${esc(insumo.unidad)}</span>
                        <input name="cantidad" type="text" inputmode="decimal" autocomplete="off" required></label>
                    <label class="campo"><span>${esIngreso ? "Proveedor o motivo" : "Motivo (consumo, merma…)"}</span>
                        <input name="motivo" type="text" maxlength="80"></label>`,
                acciones: [
                    { texto: "Cancelar" },
                    {
                        texto: "Registrar",
                        tipo: "primario",
                        ocupado: "Guardando…",
                        error: "No se pudo registrar el movimiento",
                        alPulsar: async (formulario) => {

                            const valor = leerNumero(formulario.cantidad.value);

                            if (!Number.isFinite(valor) || valor <= 0) {
                                avisar("La cantidad debe ser un número mayor a cero", "error");
                                return false;
                            }

                            // No se puede sacar mas de lo que hay guardado
                            if (!esIngreso && valor > insumo.stock) {
                                avisar(`Solo hay ${cantidad(insumo.stock)} ${insumo.unidad} en almacén`, "error");
                                return false;
                            }

                            // increment suma en el servidor: si dos personas registran a la
                            // vez, ninguna pisa el numero de la otra
                            const lote = writeBatch(db);
                            lote.update(doc(db, "almacen", insumo.id), { stock: increment(esIngreso ? valor : -valor) });
                            lote.set(doc(collection(db, "movimientos")), {
                                insumoId: insumo.id,
                                nombre: insumo.nombre,
                                tipo,
                                cantidad: valor,
                                motivo: formulario.motivo.value.trim(),
                                usuario: sesion.empleado.nombre,
                                fecha: new Date(),
                            });

                            await lote.commit();
                            avisar(`${esIngreso ? "Ingreso" : "Salida"} registrado: ${cantidad(valor)} ${insumo.unidad} de ${insumo.nombre}`);
                        },
                    },
                ],
            });
        }

        $("lista").addEventListener("click", (e) => {
            const ingreso = e.target.closest("[data-ingreso]");
            const salida = e.target.closest("[data-salida]");
            const id = (ingreso || salida)?.dataset[ingreso ? "ingreso" : "salida"];
            const insumo = id && insumos.find((i) => i.id === id);
            if (insumo) pedirMovimiento(insumo, Boolean(ingreso));
        });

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

        const baja = suscribir("almacen", (lista, error) => {
            if (!activo) return;
            if (error && !lista) {
                $("lista").innerHTML = errorCarga("Error al cargar el almacén.");
                return;
            }
            insumos = lista;
            pintar();
        });

        return () => {
            activo = false;
            baja();
        };
    },
};
