// Tomar un pedido (NuevaComandaActivity). Se elige la mesa, se tocan los
// productos de la carta y se envia todo a cocina en una sola escritura

import { sesion } from "../sesion.js";
import { db, collection, doc, getDocs, writeBatch } from "../firebase.js";
import { suscribir, COMANDA, MESA, productoDe } from "../datos.js";
import { CATEGORIAS_CARTA } from "../carta-tukuman.js";
import {
    esc, icono, soles, plural, avisar, abrirModal, vacio, cargando, errorCarga, sinRebote,
} from "../ui.js";

export default {

    montar(raiz, parametros) {

        let activo = true;

        let mesas = null;
        let productos = null;
        let mesaId = parametros.get("mesa") || "";
        let categoria = "Todas";
        let busqueda = "";

        // Lo que se va armando antes de mandarlo a cocina
        const pedido = new Map();

        raiz.innerHTML = `
            <div class="comanda">
                <div class="comanda-armado">
                    <section class="panel">
                        <header class="panel-cabecera">
                            <div><h3><span class="paso">1</span>Mesa</h3><p class="texto-suave" id="mesa-ayuda">Elija dónde se sirve el pedido</p></div>
                            <span class="leyenda">
                                <span><i class="punto verde"></i>Libre</span>
                                <span><i class="punto naranja"></i>Ocupada</span>
                            </span>
                        </header>
                        <div id="mesas">${cargando("Cargando mesas…")}</div>
                    </section>

                    <section class="panel">
                        <header class="panel-cabecera">
                            <div><h3><span class="paso">2</span>Productos</h3><p class="texto-suave">Toque un producto para sumarlo</p></div>
                            <label class="buscador">
                                ${icono("buscar")}
                                <input type="search" id="buscar" placeholder="Buscar en la carta" aria-label="Buscar producto">
                            </label>
                        </header>
                        <div class="pestanas" id="categorias" role="tablist" aria-label="Categorías"></div>
                        <div id="catalogo">${cargando("Cargando la carta…")}</div>
                    </section>
                </div>

                <aside class="panel comanda-pedido" id="pedido" aria-label="Pedido">
                    <header class="panel-cabecera">
                        <div><h3><span class="paso">3</span>Pedido</h3><p class="texto-suave" id="pedido-mesa">Sin mesa elegida</p></div>
                        <button type="button" class="boton-texto" id="vaciar" hidden>Vaciar</button>
                    </header>
                    <div id="lineas"></div>
                    <footer class="pedido-pie">
                        <div class="pedido-total"><span>Total</span><strong id="total">S/ 0.00</strong></div>
                        <button type="button" class="boton boton-primario boton-bloque" id="enviar" disabled>${icono("cocina")}Enviar a cocina</button>
                    </footer>
                </aside>
            </div>

            <div class="pedido-flotante" id="flotante" hidden>
                <span id="flotante-texto"></span>
                <a class="boton boton-primario" href="#pedido" id="flotante-ir">Ver pedido</a>
            </div>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        // ---------- Mesas ----------

        function mesaElegida() {
            return (mesas || []).find((m) => m.id === mesaId) || null;
        }

        function pintarMesas() {

            if (!mesas) return;

            if (!mesas.length) {
                $("mesas").innerHTML = vacio("No hay mesas registradas. El encargado puede crearlas en Mesas.", "mesa");
                return;
            }

            $("mesas").innerHTML = `
                <div class="selector-mesas" role="radiogroup" aria-label="Mesa">
                    ${mesas.map((m) => {
                        const ocupada = m.estado === MESA.OCUPADA;
                        const elegida = m.id === mesaId;
                        return `
                        <button type="button" role="radio" aria-checked="${elegida}"
                                class="mesa-opcion ${ocupada ? "ocupada" : "libre"} ${elegida ? "elegida" : ""}"
                                data-mesa="${esc(m.id)}"
                                aria-label="Mesa ${m.numero}, ${ocupada ? "ocupada" : "libre"}, ${m.capacidad} personas">
                            <strong>${m.numero}</strong>
                            <small>${ocupada ? "Ocupada" : `${m.capacidad} pers.`}</small>
                        </button>`;
                    }).join("")}
                </div>`;

            pintarCabeceraPedido();
        }

        $("mesas").addEventListener("click", (e) => {
            const boton = e.target.closest("[data-mesa]");
            if (!boton) return;
            mesaId = boton.dataset.mesa;
            pintarMesas();
            pintarPedido();
        });

        // ---------- Carta ----------

        function categoriasDisponibles() {

            const presentes = [...new Set((productos || []).map((p) => p.categoria).filter(Boolean))];

            // Primero en el orden de la carta impresa, despues las demas
            const conocidas = CATEGORIAS_CARTA.filter((c) => presentes.includes(c));
            const otras = presentes.filter((c) => !CATEGORIAS_CARTA.includes(c)).sort((a, b) => a.localeCompare(b, "es"));

            return ["Todas", ...conocidas, ...otras];
        }

        function pintarCategorias() {
            $("categorias").innerHTML = categoriasDisponibles().map((c) => `
                <button type="button" role="tab" class="pestana ${c === categoria ? "activa" : ""}"
                        aria-selected="${c === categoria}" data-categoria="${esc(c)}">${esc(c)}</button>`).join("");
        }

        $("categorias").addEventListener("click", (e) => {
            const boton = e.target.closest("[data-categoria]");
            if (!boton) return;
            categoria = boton.dataset.categoria;
            pintarCategorias();
            pintarCatalogo();
        });

        function pintarCatalogo() {

            if (!productos) return;

            if (!productos.length) {
                $("catalogo").innerHTML = vacio("No hay productos disponibles en la carta.", "producto");
                return;
            }

            const texto = busqueda.toLocaleLowerCase("es");

            const visibles = productos.filter((p) =>
                (categoria === "Todas" || p.categoria === categoria)
                && (!texto || p.nombre.toLocaleLowerCase("es").includes(texto)
                    || p.categoria.toLocaleLowerCase("es").includes(texto)));

            if (!visibles.length) {
                $("catalogo").innerHTML = vacio("Ningún producto coincide con la búsqueda.", "buscar");
                return;
            }

            $("catalogo").innerHTML = `
                <div class="catalogo">
                    ${visibles.map((p) => {
                        const linea = pedido.get(p.id);
                        return `
                        <button type="button" class="producto-carta ${linea ? "en-pedido" : ""}" data-producto="${esc(p.id)}"
                                aria-label="Agregar ${esc(p.nombre)}, ${esc(soles(p.precio))}">
                            <span class="producto-nombre">${esc(p.nombre)}</span>
                            <span class="producto-desc">${esc(p.descripcion)}</span>
                            <span class="producto-pie">
                                <strong>${esc(soles(p.precio))}</strong>
                                ${linea ? `<b class="producto-cuenta">${linea.cantidad}</b>` : `<span class="producto-mas">${icono("mas")}</span>`}
                            </span>
                        </button>`;
                    }).join("")}
                </div>`;
        }

        $("catalogo").addEventListener("click", (e) => {

            const boton = e.target.closest("[data-producto]");
            if (!boton) return;

            const producto = productos.find((p) => p.id === boton.dataset.producto);
            if (!producto) return;

            // Si el producto ya esta en el pedido se suma la cantidad
            // en vez de repetir la linea
            const linea = pedido.get(producto.id);

            if (linea) {
                linea.cantidad++;
            } else {
                pedido.set(producto.id, {
                    productoId: producto.id,
                    nombre: producto.nombre,
                    precio: producto.precio,
                    cantidad: 1,
                });
            }

            pintarCatalogo();
            pintarPedido();
        });

        $("buscar").addEventListener("input", sinRebote((e) => {
            busqueda = e.target.value.trim();
            pintarCatalogo();
        }));

        // ---------- Pedido ----------

        function total() {
            let suma = 0;
            pedido.forEach((l) => (suma += l.cantidad * l.precio));
            return suma;
        }

        function unidades() {
            let suma = 0;
            pedido.forEach((l) => (suma += l.cantidad));
            return suma;
        }

        function pintarCabeceraPedido() {

            const mesa = mesaElegida();

            $("pedido-mesa").innerHTML = mesa
                ? `Mesa <strong>${mesa.numero}</strong>${mesa.zona ? ` · ${esc(mesa.zona)}` : ""}`
                    + (mesa.estado === MESA.OCUPADA ? ` · <span class="texto-aviso">ya tiene cuenta abierta</span>` : "")
                : "Sin mesa elegida";
        }

        function pintarPedido() {

            pintarCabeceraPedido();

            const lineas = [...pedido.values()];

            $("lineas").innerHTML = lineas.length
                ? `<ul class="lineas-pedido">
                    ${lineas.map((l) => `
                        <li>
                            <span class="linea-nombre">
                                <strong>${esc(l.nombre)}</strong>
                                <small>${esc(soles(l.precio))} c/u</small>
                            </span>
                            <span class="contador-cantidad" role="group" aria-label="Cantidad de ${esc(l.nombre)}">
                                <button type="button" class="boton-icono pequeno" data-menos="${esc(l.productoId)}" aria-label="Quitar uno">${icono(l.cantidad === 1 ? "basura" : "menos")}</button>
                                <output>${l.cantidad}</output>
                                <button type="button" class="boton-icono pequeno" data-mas="${esc(l.productoId)}" aria-label="Agregar uno">${icono("mas")}</button>
                            </span>
                            <span class="linea-subtotal">${esc(soles(l.cantidad * l.precio))}</span>
                        </li>`).join("")}
                   </ul>`
                : vacio("El pedido está vacío. Toque productos de la carta para agregarlos.", "comanda");

            $("total").textContent = soles(total());
            $("enviar").disabled = !lineas.length || !mesaElegida();
            $("vaciar").hidden = !lineas.length;

            const flotante = $("flotante");
            flotante.hidden = !lineas.length;
            $("flotante-texto").innerHTML = `${plural(unidades(), "ítem", "ítems")} · <strong>${esc(soles(total()))}</strong>`;
        }

        $("lineas").addEventListener("click", (e) => {

            const mas = e.target.closest("[data-mas]");
            const menos = e.target.closest("[data-menos]");

            if (mas) {
                pedido.get(mas.dataset.mas).cantidad++;
            } else if (menos) {
                const linea = pedido.get(menos.dataset.menos);
                linea.cantidad--;
                if (linea.cantidad <= 0) pedido.delete(linea.productoId);
            } else {
                return;
            }

            pintarPedido();
            pintarCatalogo();
        });

        $("vaciar").addEventListener("click", () => {
            pedido.clear();
            pintarPedido();
            pintarCatalogo();
        });

        $("flotante-ir").addEventListener("click", (e) => {
            e.preventDefault();
            $("pedido").scrollIntoView({ behavior: "smooth", block: "start" });
        });

        // ---------- Enviar ----------

        $("enviar").addEventListener("click", () => {

            const mesa = mesaElegida();
            const lineas = [...pedido.values()];

            if (!mesa) {
                avisar("Elija la mesa del pedido", "error");
                return;
            }

            if (!lineas.length) {
                avisar("Agregue productos al pedido", "error");
                return;
            }

            abrirModal({
                titulo: "Enviar a cocina",
                contenido: `
                    <p class="modal-mensaje">Mesa <strong>${mesa.numero}</strong> · ${plural(lineas.length, "producto", "productos")}</p>
                    <ul class="resumen-lineas">
                        ${lineas.map((l) => `<li><span><b>${l.cantidad}×</b> ${esc(l.nombre)}</span><span>${esc(soles(l.cantidad * l.precio))}</span></li>`).join("")}
                    </ul>
                    <p class="resumen-total"><span>Total</span><strong>${esc(soles(total()))}</strong></p>`,
                acciones: [
                    { texto: "Seguir editando" },
                    {
                        texto: "Enviar",
                        tipo: "primario",
                        ocupado: "Enviando…",
                        error: "No se pudo enviar la comanda. Revise la conexión.",
                        alPulsar: () => enviar(mesa, lineas),
                    },
                ],
            });
        });

        // Todo va en un solo lote: la comanda, sus lineas y la mesa que queda
        // ocupada. Firestore aplica el lote entero o nada, asi nunca queda
        // una comanda sin productos (el mismo cuidado que en Android)
        async function enviar(mesa, lineas) {

            const empleado = sesion.empleado;
            const referencia = doc(collection(db, "comandas"));
            const lote = writeBatch(db);

            lote.set(referencia, {
                mesa: mesa.numero,
                mesaId: mesa.id,
                mozo: empleado.nombre,
                mozoId: empleado.id,
                estado: COMANDA.ENVIADA,
                total: total(),
                cantidadItems: lineas.length,
                fecha: new Date(),
            });

            for (const linea of lineas) {
                lote.set(doc(collection(db, "detalle_comanda")), {
                    comandaId: referencia.id,
                    productoId: linea.productoId,
                    nombre: linea.nombre,
                    cantidad: linea.cantidad,
                    precio: linea.precio,
                    subtotal: linea.cantidad * linea.precio,
                });
            }

            lote.update(doc(db, "mesas", mesa.id), { estado: MESA.OCUPADA });

            await lote.commit();

            if (!activo) return;

            avisar(`Comanda de la mesa ${mesa.numero} enviada a cocina`);

            pedido.clear();
            mesaId = "";
            pintarMesas();
            pintarPedido();
            pintarCatalogo();
            window.scrollTo({ top: 0, behavior: "smooth" });
        }

        // ---------- Datos ----------

        const bajaMesas = suscribir("mesas", (lista, error) => {
            if (!activo) return;
            if (error && !lista) {
                $("mesas").innerHTML = errorCarga("No se pudieron cargar las mesas.");
                return;
            }
            mesas = lista;
            pintarMesas();
            pintarPedido();
        });

        // Solo se ofrecen los productos disponibles, para no pedir a cocina
        // algo que esta agotado
        getDocs(collection(db, "productos"))
            .then((resultado) => {
                if (!activo) return;
                productos = resultado.docs.map(productoDe)
                    .filter((p) => p.disponible)
                    .sort((a, b) => a.nombre.localeCompare(b.nombre, "es"));
                pintarCategorias();
                pintarCatalogo();
            })
            .catch((e) => {
                console.error(e);
                if (activo) $("catalogo").innerHTML = errorCarga("No se pudo cargar la carta.");
            });

        pintarPedido();

        return () => {
            activo = false;
            bajaMesas();
        };
    },
};
