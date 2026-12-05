// Productos de la carta (ListaProductosActivity, ProductoActivity y
// EditarProductoActivity en una sola pantalla). El encargado los consulta;
// solo el administrador los crea, edita o borra

import { permisos } from "../sesion.js";
import {
    db, collection, doc, getDocs, addDoc, updateDoc, deleteDoc, query, where,
} from "../firebase.js";
import { productoDe } from "../datos.js";
import { CATEGORIAS_CARTA } from "../carta-tukuman.js";
import {
    esc, icono, soles, leerNumero, plural, avisar, abrirModal, confirmar,
    vacio, cargando, errorCarga, sinRebote,
} from "../ui.js";

export default {

    montar(raiz) {

        const puedeEditar = permisos.esAdmin();

        let activo = true;
        let productos = null;
        let categorias = [];
        let busqueda = "";
        let filtroCategoria = "";

        raiz.innerHTML = `
            <section class="panel">
                <div class="barra-filtros">
                    <label class="buscador">
                        ${icono("buscar")}
                        <input type="search" id="buscar" placeholder="Nombre o categoría" aria-label="Buscar producto">
                    </label>
                    <label class="campo campo-en-linea">
                        <span class="sr-only">Categoría</span>
                        <select id="categoria"><option value="">Todas las categorías</option></select>
                    </label>
                    ${puedeEditar ? `<button type="button" class="boton boton-primario" id="nuevo">${icono("mas")}Nuevo producto</button>` : ""}
                </div>
                <p class="texto-suave resumen-lista" id="resumen"></p>
                ${puedeEditar ? "" : `<p class="nota-aviso">${icono("aviso")}Solo el administrador puede cambiar la carta.</p>`}
                <div id="lista">${cargando()}</div>
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function ordenCategoria(nombre) {
            const posicion = CATEGORIAS_CARTA.indexOf(nombre);
            return posicion === -1 ? CATEGORIAS_CARTA.length : posicion;
        }

        function pintarSelector() {
            const nombres = [...new Set([...categorias, ...(productos || []).map((p) => p.categoria)])]
                .filter(Boolean)
                .sort((a, b) => ordenCategoria(a) - ordenCategoria(b) || a.localeCompare(b, "es"));
            $("categoria").innerHTML = `<option value="">Todas las categorías</option>`
                + nombres.map((c) => `<option ${c === filtroCategoria ? "selected" : ""}>${esc(c)}</option>`).join("");
        }

        function pintar() {

            if (!productos) return;

            const disponibles = productos.filter((p) => p.disponible).length;
            $("resumen").textContent = `${plural(productos.length, "producto", "productos")} · ${disponibles} disponibles · ${productos.length - disponibles} agotados`;

            const texto = busqueda.toLocaleLowerCase("es");

            const lista = productos
                .filter((p) => !filtroCategoria || p.categoria === filtroCategoria)
                .filter((p) => !texto
                    || p.nombre.toLocaleLowerCase("es").includes(texto)
                    || p.categoria.toLocaleLowerCase("es").includes(texto))
                .sort((a, b) => ordenCategoria(a.categoria) - ordenCategoria(b.categoria)
                    || a.categoria.localeCompare(b.categoria, "es")
                    || a.nombre.localeCompare(b.nombre, "es"));

            if (!lista.length) {
                $("lista").innerHTML = vacio(productos.length
                    ? "Ningún producto coincide con la búsqueda."
                    : "La carta está vacía. Cárguela desde Carta o agregue productos uno por uno.", "producto");
                return;
            }

            $("lista").innerHTML = `
                <div class="tabla-envoltura">
                    <table class="tabla">
                        <thead>
                            <tr><th>Producto</th><th>Categoría</th><th class="numero">Precio</th><th>Disponible</th>${puedeEditar ? `<th class="acciones-celda"><span class="sr-only">Acciones</span></th>` : ""}</tr>
                        </thead>
                        <tbody>
                            ${lista.map((p) => `
                                <tr class="${p.disponible ? "" : "atenuada"}">
                                    <td><strong>${esc(p.nombre)}</strong>${p.descripcion ? `<small class="bajo">${esc(p.descripcion)}</small>` : ""}</td>
                                    <td>${esc(p.categoria || "—")}</td>
                                    <td class="numero"><strong>${esc(soles(p.precio))}</strong></td>
                                    <td>${puedeEditar
                                        ? `<label class="interruptor" title="${p.disponible ? "Marcar agotado" : "Marcar disponible"}">
                                               <input type="checkbox" data-disponible="${esc(p.id)}" ${p.disponible ? "checked" : ""}>
                                               <span aria-hidden="true"></span>
                                               <span class="interruptor-texto">${p.disponible ? "Disponible" : "Agotado"}</span>
                                           </label>`
                                        : (p.disponible ? `<span class="chip chip-verde"><i></i>Disponible</span>` : `<span class="chip chip-rojo"><i></i>Agotado</span>`)}</td>
                                    ${puedeEditar ? `
                                    <td class="acciones-celda">
                                        <button type="button" class="boton-icono" data-editar="${esc(p.id)}" aria-label="Editar ${esc(p.nombre)}" title="Editar">${icono("editar")}</button>
                                        <button type="button" class="boton-icono peligro" data-eliminar="${esc(p.id)}" aria-label="Eliminar ${esc(p.nombre)}" title="Eliminar">${icono("basura")}</button>
                                    </td>` : ""}
                                </tr>`).join("")}
                        </tbody>
                    </table>
                </div>`;
        }

        async function cargar() {
            try {
                const [resultado, resultadoCategorias] = await Promise.all([
                    getDocs(collection(db, "productos")),
                    getDocs(collection(db, "categorias")),
                ]);
                if (!activo) return;
                productos = resultado.docs.map(productoDe);
                categorias = resultadoCategorias.docs.map((d) => d.data().nombre).filter(Boolean);
                pintarSelector();
                pintar();
            } catch (e) {
                console.error(e);
                if (activo) $("lista").innerHTML = errorCarga("Error al cargar los productos.");
            }
        }

        // ---------- Formulario (nuevo y editar) ----------

        function abrirFormulario(producto) {

            const editando = Boolean(producto);

            if (!categorias.length) {
                avisar("Primero registre las categorías del menú", "error");
                return;
            }

            const opciones = [...categorias];
            if (editando && producto.categoria && !opciones.includes(producto.categoria)) {
                opciones.push(producto.categoria);
            }

            abrirModal({
                titulo: editando ? "Editar producto" : "Nuevo producto",
                contenido: `
                    <label class="campo"><span>Nombre</span>
                        <input name="nombre" type="text" maxlength="80" required value="${esc(producto?.nombre || "")}"></label>
                    <div class="campos-dos">
                        <label class="campo"><span>Categoría</span>
                            <select name="categoria">${opciones.map((c) =>
                                `<option ${c === (producto?.categoria || filtroCategoria) ? "selected" : ""}>${esc(c)}</option>`).join("")}</select></label>
                        <label class="campo"><span>Precio (S/)</span>
                            <input name="precio" type="text" inputmode="decimal" required value="${producto ? esc(producto.precio) : ""}" placeholder="0.00"></label>
                    </div>
                    <label class="campo"><span>Descripción</span>
                        <textarea name="descripcion" rows="2" maxlength="200">${esc(producto?.descripcion || "")}</textarea></label>
                    <label class="casilla">
                        <input name="disponible" type="checkbox" ${!producto || producto.disponible ? "checked" : ""}>
                        <span>Disponible para pedir</span>
                    </label>`,
                acciones: [
                    { texto: "Cancelar" },
                    {
                        texto: editando ? "Guardar cambios" : "Guardar producto",
                        tipo: "primario",
                        ocupado: "Guardando…",
                        error: "Error al guardar el producto",
                        alPulsar: async (formulario) => {

                            const nombre = formulario.nombre.value.trim();
                            const precio = leerNumero(formulario.precio.value);

                            if (!nombre || !formulario.precio.value.trim()) {
                                avisar("Complete los datos", "error");
                                return false;
                            }

                            if (!Number.isFinite(precio)) {
                                avisar("El precio no es un número válido", "error");
                                return false;
                            }

                            if (precio <= 0) {
                                avisar("El precio debe ser mayor a cero", "error");
                                return false;
                            }

                            // Antes de guardar se busca si ya hay otro producto con ese nombre
                            if (!editando || nombre !== producto.nombre) {
                                const iguales = await getDocs(query(collection(db, "productos"), where("nombre", "==", nombre)));
                                if (iguales.docs.some((d) => !editando || d.id !== producto.id)) {
                                    avisar("Ya existe un producto con ese nombre", "error");
                                    return false;
                                }
                            }

                            const datos = {
                                nombre,
                                categoria: formulario.categoria.value,
                                precio,
                                descripcion: formulario.descripcion.value.trim(),
                                disponible: formulario.disponible.checked,
                            };

                            if (editando) {
                                await updateDoc(doc(db, "productos", producto.id), datos);
                                avisar("Producto actualizado");
                            } else {
                                await addDoc(collection(db, "productos"), datos);
                                avisar("Producto guardado");
                            }

                            cargar();
                        },
                    },
                ],
            });
        }

        // ---------- Eventos ----------

        if (puedeEditar) {
            $("nuevo").addEventListener("click", () => abrirFormulario(null));
        }

        $("lista").addEventListener("click", async (e) => {

            const editar = e.target.closest("[data-editar]");
            const eliminar = e.target.closest("[data-eliminar]");

            if (editar) {
                abrirFormulario(productos.find((p) => p.id === editar.dataset.editar));
                return;
            }

            if (eliminar) {

                const producto = productos.find((p) => p.id === eliminar.dataset.eliminar);
                if (!producto) return;

                const seguro = await confirmar({
                    titulo: "Eliminar producto",
                    mensaje: `¿Seguro que desea eliminar <strong>${esc(producto.nombre)}</strong>? Si solo se acabó por hoy, mejor márquelo como agotado.`,
                    aceptar: "Eliminar",
                    peligro: true,
                });

                if (!seguro) return;

                try {
                    await deleteDoc(doc(db, "productos", producto.id));
                    avisar("Producto eliminado");
                    cargar();
                } catch (error) {
                    console.error(error);
                    avisar("Error al eliminar el producto", "error");
                }
            }
        });

        // Marcar agotado o disponible sin abrir el formulario
        $("lista").addEventListener("change", async (e) => {

            const casilla = e.target.closest("[data-disponible]");
            if (!casilla) return;

            const producto = productos.find((p) => p.id === casilla.dataset.disponible);
            if (!producto) return;

            casilla.disabled = true;

            try {
                await updateDoc(doc(db, "productos", producto.id), { disponible: casilla.checked });
                producto.disponible = casilla.checked;
                avisar(`${producto.nombre}: ${casilla.checked ? "disponible" : "agotado"}`);
                if (activo) pintar();
            } catch (error) {
                console.error(error);
                casilla.checked = !casilla.checked;
                casilla.disabled = false;
                avisar("No se pudo cambiar la disponibilidad", "error");
            }
        });

        $("buscar").addEventListener("input", sinRebote((e) => {
            busqueda = e.target.value.trim();
            pintar();
        }));

        $("categoria").addEventListener("change", (e) => {
            filtroCategoria = e.target.value;
            pintar();
        });

        cargar();

        return () => {
            activo = false;
        };
    },
};
