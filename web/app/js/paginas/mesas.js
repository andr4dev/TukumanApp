// Mesas del salon (MesasActivity). Se ocupan solas al enviar una comanda
// y se liberan al cobrar; aqui el encargado las crea y corrige a mano

import { db, collection, doc, addDoc, updateDoc, deleteDoc } from "../firebase.js";
import { suscribir, MESA, chipMesa } from "../datos.js";
import {
    esc, icono, plural, avisar, abrirModal, confirmar, vacio, cargando, errorCarga,
} from "../ui.js";

export default {

    montar(raiz) {

        let activo = true;
        let mesas = null;

        raiz.innerHTML = `
            <section class="panel">
                <header class="panel-cabecera">
                    <div><h3>Nueva mesa</h3><p class="texto-suave">El número es el que ven las meseras al tomar el pedido</p></div>
                </header>
                <form class="formulario-linea" id="nueva" novalidate>
                    <label class="campo"><span>Número</span><input name="numero" type="number" min="1" step="1" inputmode="numeric" required></label>
                    <label class="campo"><span>Capacidad</span><input name="capacidad" type="number" min="1" step="1" inputmode="numeric" placeholder="Personas" required></label>
                    <label class="campo campo-ancho"><span>Zona</span><input name="zona" type="text" maxlength="40" placeholder="Salón, terraza, barra…" required list="zonas"></label>
                    <datalist id="zonas"></datalist>
                    <button type="submit" class="boton boton-primario">${icono("mas")}Agregar mesa</button>
                </form>
            </section>

            <section class="panel">
                <header class="panel-cabecera">
                    <div><h3>Salón</h3><p class="texto-suave" id="resumen"></p></div>
                    <span class="leyenda">
                        <span><i class="punto verde"></i>Libre</span>
                        <span><i class="punto naranja"></i>Ocupada</span>
                    </span>
                </header>
                <div id="lista">${cargando()}</div>
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function pintar() {

            if (!mesas) return;

            const zonas = [...new Set(mesas.map((m) => m.zona).filter(Boolean))];
            $("zonas").innerHTML = zonas.map((z) => `<option value="${esc(z)}">`).join("");

            if (!mesas.length) {
                $("resumen").textContent = "";
                $("lista").innerHTML = vacio("Todavía no hay mesas. Agregue la primera arriba.", "mesa");
                return;
            }

            const ocupadas = mesas.filter((m) => m.estado === MESA.OCUPADA).length;
            const puestos = mesas.reduce((s, m) => s + m.capacidad, 0);

            $("resumen").textContent = `${plural(mesas.length, "mesa", "mesas")} · ${ocupadas} ocupadas · capacidad ${plural(puestos, "persona", "personas")}`;

            // Agrupadas por zona, en el orden en que aparece cada zona
            const grupos = new Map();
            mesas.forEach((m) => {
                const zona = m.zona || "Sin zona";
                if (!grupos.has(zona)) grupos.set(zona, []);
                grupos.get(zona).push(m);
            });

            $("lista").innerHTML = [...grupos.entries()].map(([zona, deLaZona]) => `
                <h4 class="subtitulo-grupo">${esc(zona)} <span>${deLaZona.length}</span></h4>
                <div class="rejilla-mesas">
                    ${deLaZona.map((m) => `
                        <button type="button" class="mesa-tarjeta ${m.estado === MESA.OCUPADA ? "ocupada" : "libre"}" data-mesa="${esc(m.id)}"
                                aria-label="Mesa ${m.numero}, ${m.estado === MESA.OCUPADA ? "ocupada" : "libre"}. Ver opciones">
                            <span class="mesa-numero">${m.numero}</span>
                            <span class="mesa-capacidad">${icono("personal")}${m.capacidad}</span>
                            ${chipMesa(m.estado)}
                        </button>`).join("")}
                </div>`).join("");
        }

        $("nueva").addEventListener("submit", async (e) => {

            e.preventDefault();

            const formulario = e.target;
            const numero = Number(formulario.numero.value);
            const capacidad = Number(formulario.capacidad.value);
            const zona = formulario.zona.value.trim();

            if (!formulario.numero.value || !formulario.capacidad.value || !zona) {
                avisar("Complete los datos de la mesa", "error");
                return;
            }

            if (!Number.isInteger(numero) || !Number.isInteger(capacidad) || numero <= 0 || capacidad <= 0) {
                avisar("El número y la capacidad deben ser enteros mayores a cero", "error");
                return;
            }

            // Dos mesas con el mismo numero confundirian a las meseras
            if ((mesas || []).some((m) => m.numero === numero)) {
                avisar(`Ya existe la mesa ${numero}`, "error");
                return;
            }

            const boton = formulario.querySelector("button");
            boton.disabled = true;

            try {
                await addDoc(collection(db, "mesas"), { numero, capacidad, zona, estado: MESA.LIBRE });
                if (!activo) return;
                avisar(`Mesa ${numero} agregada`);
                formulario.numero.value = "";
                formulario.capacidad.value = "";
                formulario.numero.focus();
            } catch (error) {
                console.error(error);
                avisar("Error al guardar la mesa", "error");
            } finally {
                boton.disabled = false;
            }
        });

        $("lista").addEventListener("click", (e) => {

            const boton = e.target.closest("[data-mesa]");
            if (!boton) return;

            const mesa = mesas.find((m) => m.id === boton.dataset.mesa);
            if (!mesa) return;

            const ocupada = mesa.estado === MESA.OCUPADA;

            // La mesa se ocupa sola al enviar una comanda, pero el encargado
            // puede liberarla si quedo ocupada por equivocacion
            abrirModal({
                titulo: `Mesa ${mesa.numero}`,
                contenido: `
                    <dl class="datos">
                        <div><dt>Estado</dt><dd>${chipMesa(mesa.estado)}</dd></div>
                        <div><dt>Capacidad</dt><dd>${plural(mesa.capacidad, "persona", "personas")}</dd></div>
                        <div><dt>Zona</dt><dd>${esc(mesa.zona || "—")}</dd></div>
                    </dl>
                    ${ocupada ? `<p class="nota-aviso">${icono("aviso")}Una mesa ocupada no se puede eliminar. Si quedó ocupada por error, libérela primero.</p>` : ""}`,
                acciones: [
                    ...(ocupada ? [] : [{
                        texto: "Eliminar",
                        tipo: "peligro-suave",
                        alPulsar: async () => {
                            const seguro = await confirmar({
                                titulo: "Eliminar mesa",
                                mensaje: `¿Seguro que desea eliminar la mesa <strong>${mesa.numero}</strong>?`,
                                aceptar: "Eliminar",
                                peligro: true,
                            });
                            if (!seguro) return false;
                            await deleteDoc(doc(db, "mesas", mesa.id));
                            avisar(`Mesa ${mesa.numero} eliminada`);
                        },
                    }]),
                    {
                        texto: ocupada ? "Liberar mesa" : "Marcar ocupada",
                        tipo: "primario",
                        error: "Error al cambiar el estado",
                        alPulsar: async () => {
                            const estado = ocupada ? MESA.LIBRE : MESA.OCUPADA;
                            await updateDoc(doc(db, "mesas", mesa.id), { estado });
                            avisar(`La mesa ${mesa.numero} quedó ${ocupada ? "libre" : "ocupada"}`);
                        },
                    },
                ],
            });
        });

        const baja = suscribir("mesas", (lista, error) => {
            if (!activo) return;
            if (error && !lista) {
                $("lista").innerHTML = errorCarga("Error al cargar las mesas.");
                return;
            }
            mesas = lista;
            pintar();
        });

        return () => {
            activo = false;
            baja();
        };
    },
};
