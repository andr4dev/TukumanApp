// Carga inicial de la carta (CartaActivity). Pasa a Firestore los platos
// de la carta impresa que todavia no estan, sin duplicar los que ya existen

import { db, collection, doc, getDocs, addDoc, writeBatch } from "../firebase.js";
import { CATEGORIAS_CARTA, PRODUCTOS_CARTA } from "../carta-tukuman.js";
import { esc, icono, soles, plural, avisar, confirmar, cargando, errorCarga } from "../ui.js";

export default {

    montar(raiz) {

        let activo = true;
        let guardados = null;

        raiz.innerHTML = `
            <section class="panel carta-estado">
                <div id="estado">${cargando("Revisando la base de datos…")}</div>
            </section>
            <div class="rejilla-carta" id="carta"></div>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function faltantes() {
            return PRODUCTOS_CARTA.filter((p) => !guardados.has(p.nombre));
        }

        function pintar() {

            const faltan = guardados ? faltantes().length : null;

            $("estado").innerHTML = guardados ? `
                <div class="carta-resumen">
                    <dl class="cifras en-linea">
                        <div><dt>Platos en la carta</dt><dd>${PRODUCTOS_CARTA.length}</dd></div>
                        <div><dt>Productos en la base</dt><dd>${guardados.size}</dd></div>
                        <div class="${faltan ? "destacada" : ""}"><dt>Faltan por cargar</dt><dd>${faltan}</dd></div>
                    </dl>
                    <button type="button" class="boton ${faltan ? "boton-primario" : "boton-neutro"}" id="cargar" ${faltan ? "" : "disabled"}>
                        ${faltan ? `${icono("carta")}Cargar ${plural(faltan, "plato", "platos")}` : `${icono("check")}La carta ya está cargada`}
                    </button>
                </div>` : "";

            $("carta").innerHTML = CATEGORIAS_CARTA.map((categoria) => {
                const platos = PRODUCTOS_CARTA.filter((p) => p.categoria === categoria);
                return `
                <article class="panel">
                    <header class="panel-cabecera"><div><h3>${esc(categoria)}</h3><p class="texto-suave">${plural(platos.length, "plato", "platos")}</p></div></header>
                    <ul class="carta-platos">
                        ${platos.map((p) => {
                            const esta = guardados && guardados.has(p.nombre);
                            return `
                            <li>
                                <span class="fila-info"><strong>${esc(p.nombre)}</strong><small>${esc(p.descripcion)}</small></span>
                                <span class="carta-precio">${esc(soles(p.precio))}</span>
                                ${guardados ? (esta
                                    ? `<span class="chip chip-verde" title="Ya está en la base"><i></i>Cargado</span>`
                                    : `<span class="chip chip-ambar" title="Todavía no está en la base"><i></i>Falta</span>`) : ""}
                            </li>`;
                        }).join("")}
                    </ul>
                </article>`;
            }).join("");
        }

        async function revisar() {
            try {
                const resultado = await getDocs(collection(db, "productos"));
                if (!activo) return;
                guardados = new Set(resultado.docs.map((d) => d.data().nombre).filter(Boolean));
                pintar();
            } catch (e) {
                console.error(e);
                if (activo) $("estado").innerHTML = errorCarga("No se pudo revisar la base de datos.");
            }
        }

        // Primero las categorias, porque los productos tienen que caer en
        // una categoria que exista. Despues los platos en un solo lote
        async function cargar() {

            const faltan = faltantes();

            const seguro = await confirmar({
                titulo: "Cargar la carta",
                mensaje: `Se van a guardar ${plural(faltan.length, "producto", "productos")}. Los que ya existen no se vuelven a cargar.`,
                aceptar: "Cargar",
            });

            if (!seguro) return;

            const boton = $("cargar");
            boton.disabled = true;
            boton.textContent = "Cargando…";

            try {
                const existentes = await getDocs(collection(db, "categorias"));
                const nombres = new Set(existentes.docs.map((d) => d.data().nombre));

                await Promise.all(CATEGORIAS_CARTA
                    .filter((c) => !nombres.has(c))
                    .map((nombre) => addDoc(collection(db, "categorias"), { nombre })));

                const lote = writeBatch(db);
                faltan.forEach((p) => {
                    lote.set(doc(collection(db, "productos")), { ...p, disponible: true });
                });
                await lote.commit();

                avisar(`Se cargaron ${plural(faltan.length, "plato", "platos")}`);
            } catch (e) {
                console.error(e);
                avisar("No se pudo cargar la carta", "error");
            }

            if (activo) revisar();
        }

        raiz.addEventListener("click", (e) => {
            if (e.target.closest("#cargar")) cargar();
        });

        pintar();
        revisar();

        return () => {
            activo = false;
        };
    },
};
