// Categorias de la carta (CategoriaActivity)

import { db, collection, doc, getDocs, addDoc, deleteDoc, query, where } from "../firebase.js";
import { CATEGORIAS_CARTA } from "../carta-tukuman.js";
import { esc, icono, plural, avisar, confirmar, vacio, cargando, errorCarga } from "../ui.js";

export default {

    montar(raiz) {

        let activo = true;
        let categorias = null;
        let cuentas = new Map();

        raiz.innerHTML = `
            <section class="panel">
                <header class="panel-cabecera">
                    <div><h3>Nueva categoría</h3><p class="texto-suave">Las secciones en que se agrupa la carta</p></div>
                </header>
                <form class="formulario-linea" id="nueva" novalidate>
                    <label class="campo campo-ancho"><span>Nombre</span><input name="nombre" type="text" maxlength="40" placeholder="Bebidas sin alcohol" required></label>
                    <button type="submit" class="boton boton-primario">${icono("mas")}Agregar</button>
                </form>
            </section>

            <section class="panel">
                <header class="panel-cabecera">
                    <div><h3>Categorías</h3><p class="texto-suave" id="resumen"></p></div>
                </header>
                <div id="lista">${cargando()}</div>
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function pintar() {

            if (!categorias) return;

            $("resumen").textContent = categorias.length ? plural(categorias.length, "categoría", "categorías") : "";

            if (!categorias.length) {
                $("lista").innerHTML = `
                    <div class="vacio">${icono("categoria")}
                        <p>Todavía no hay categorías.</p>
                        <button type="button" class="boton boton-primario" id="sembrar">${icono("carta")}Cargar las ${CATEGORIAS_CARTA.length} de la carta</button>
                    </div>`;
                return;
            }

            $("lista").innerHTML = `
                <ul class="lista-tarjetas">
                    ${categorias.map((c) => {
                        const n = cuentas.get(c.nombre) || 0;
                        return `
                        <li class="tarjeta-simple">
                            <span class="kpi-icono tono-naranja">${icono("categoria")}</span>
                            <span class="fila-info"><strong>${esc(c.nombre)}</strong><small>${plural(n, "producto", "productos")}</small></span>
                            <button type="button" class="boton-icono peligro" data-eliminar="${esc(c.id)}" aria-label="Eliminar ${esc(c.nombre)}" title="Eliminar">${icono("basura")}</button>
                        </li>`;
                    }).join("")}
                </ul>`;
        }

        async function cargar() {
            try {
                const [resultado, productos] = await Promise.all([
                    getDocs(collection(db, "categorias")),
                    getDocs(collection(db, "productos")),
                ]);
                if (!activo) return;
                categorias = resultado.docs
                    .map((d) => ({ id: d.id, nombre: d.data().nombre || "" }))
                    .sort((a, b) => a.nombre.localeCompare(b.nombre, "es"));
                cuentas = new Map();
                productos.docs.forEach((d) => {
                    const nombre = d.data().categoria;
                    cuentas.set(nombre, (cuentas.get(nombre) || 0) + 1);
                });
                pintar();
            } catch (e) {
                console.error(e);
                if (activo) $("lista").innerHTML = errorCarga("Error al cargar las categorías.");
            }
        }

        $("nueva").addEventListener("submit", async (e) => {

            e.preventDefault();

            const formulario = e.target;
            const nombre = formulario.nombre.value.trim();

            if (!nombre) {
                avisar("Escriba el nombre de la categoría", "error");
                return;
            }

            if ((categorias || []).some((c) => c.nombre.toLocaleLowerCase("es") === nombre.toLocaleLowerCase("es"))) {
                avisar("Esa categoría ya existe", "error");
                return;
            }

            const boton = formulario.querySelector("button");
            boton.disabled = true;

            try {
                await addDoc(collection(db, "categorias"), { nombre });
                if (!activo) return;
                avisar("Categoría agregada");
                formulario.nombre.value = "";
                cargar();
            } catch (error) {
                console.error(error);
                avisar("Error al guardar la categoría", "error");
            } finally {
                boton.disabled = false;
            }
        });

        $("lista").addEventListener("click", async (e) => {

            if (e.target.closest("#sembrar")) {
                e.target.closest("#sembrar").disabled = true;
                try {
                    await Promise.all(CATEGORIAS_CARTA.map((nombre) => addDoc(collection(db, "categorias"), { nombre })));
                    avisar("Se cargaron las categorías de la carta");
                } catch (error) {
                    console.error(error);
                    avisar("No se pudieron cargar las categorías", "error");
                }
                cargar();
                return;
            }

            const boton = e.target.closest("[data-eliminar]");
            if (!boton) return;

            const categoria = categorias.find((c) => c.id === boton.dataset.eliminar);
            if (!categoria) return;

            const seguro = await confirmar({
                titulo: "Eliminar categoría",
                mensaje: `¿Seguro que desea eliminar <strong>${esc(categoria.nombre)}</strong>?`,
                aceptar: "Eliminar",
                peligro: true,
            });

            if (!seguro) return;

            try {
                // Si tiene productos no se borra: quedarian en el menu con
                // una categoria que ya no existe. Se pregunta a Firestore en
                // el momento, por si alguien agrego uno mientras tanto
                const productos = await getDocs(query(collection(db, "productos"), where("categoria", "==", categoria.nombre)));

                if (!productos.empty) {
                    avisar(`No se puede eliminar: hay ${plural(productos.size, "producto", "productos")} en esa categoría`, "error");
                    return;
                }

                await deleteDoc(doc(db, "categorias", categoria.id));
                avisar("Categoría eliminada");
                cargar();
            } catch (error) {
                console.error(error);
                avisar("Error al eliminar la categoría", "error");
            }
        });

        cargar();

        return () => {
            activo = false;
        };
    },
};
