// Turnos de la semana (HorariosActivity), en un tablero de lunes a domingo

import { db, collection, doc, getDocs, addDoc, deleteDoc } from "../firebase.js";
import { DIAS } from "../datos.js";
import {
    esc, icono, plural, avisar, confirmar, vacio, cargando, errorCarga,
} from "../ui.js";

// getDay() empieza en domingo; la semana del local empieza en lunes
function diaDeHoy() {
    return DIAS[(new Date().getDay() + 6) % 7];
}

export default {

    montar(raiz) {

        let activo = true;
        let empleados = null;
        let turnos = null;

        raiz.innerHTML = `
            <section class="panel">
                <header class="panel-cabecera">
                    <div><h3>Asignar turno</h3><p class="texto-suave">Un turno por persona y por día</p></div>
                </header>
                <form class="formulario-linea" id="nuevo" novalidate>
                    <label class="campo campo-ancho"><span>Empleado</span><select name="empleado" disabled><option>Cargando…</option></select></label>
                    <label class="campo"><span>Día</span>
                        <select name="dia">${DIAS.map((d) => `<option ${d === diaDeHoy() ? "selected" : ""}>${d}</option>`).join("")}</select>
                    </label>
                    <label class="campo"><span>Entrada</span><input name="inicio" type="time" required></label>
                    <label class="campo"><span>Salida</span><input name="fin" type="time" required></label>
                    <button type="submit" class="boton boton-primario">${icono("mas")}Agregar</button>
                </form>
            </section>

            <section class="panel">
                <header class="panel-cabecera">
                    <div><h3>Semana</h3><p class="texto-suave" id="resumen"></p></div>
                </header>
                <div id="semana">${cargando()}</div>
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);
        const formulario = $("nuevo");

        function pintarEmpleados() {

            const select = formulario.empleado;

            if (!empleados.length) {
                select.innerHTML = `<option>Primero registre empleados en Personal</option>`;
                select.disabled = true;
                return;
            }

            select.innerHTML = empleados.map((e) =>
                `<option value="${esc(e.id)}">${esc(e.nombre)} · ${esc(e.rol)}</option>`).join("");
            select.disabled = false;
        }

        function pintarSemana() {

            if (!turnos) return;

            const personas = new Set(turnos.map((t) => t.empleadoId)).size;
            $("resumen").textContent = turnos.length
                ? `${plural(turnos.length, "turno asignado", "turnos asignados")} · ${plural(personas, "persona", "personas")}`
                : "Todavía no hay turnos esta semana";

            const hoy = diaDeHoy();

            $("semana").innerHTML = `
                <div class="semana">
                    ${DIAS.map((dia) => {
                        const delDia = turnos
                            .filter((t) => t.dia === dia)
                            .sort((a, b) => a.horaInicio.localeCompare(b.horaInicio));
                        return `
                        <section class="dia ${dia === hoy ? "hoy" : ""}" aria-label="${dia}">
                            <h4>${dia}${dia === hoy ? ` <span class="marca-hoy">Hoy</span>` : ""}</h4>
                            ${delDia.length ? delDia.map((t) => `
                                <article class="turno">
                                    <span class="turno-hora">${esc(t.horaInicio)} – ${esc(t.horaFin)}</span>
                                    <strong>${esc(t.nombre)}</strong>
                                    <small>${esc(t.rol)}</small>
                                    <button type="button" class="boton-icono pequeno" data-quitar="${esc(t.id)}"
                                            aria-label="Quitar turno de ${esc(t.nombre)} el ${dia}">${icono("cerrar")}</button>
                                </article>`).join("") : `<p class="dia-vacio">Sin turnos</p>`}
                        </section>`;
                    }).join("")}
                </div>`;
        }

        async function cargarTurnos() {
            try {
                const resultado = await getDocs(collection(db, "turnos"));
                if (!activo) return;
                turnos = resultado.docs.map((documento) => {
                    const d = documento.data();
                    return {
                        id: documento.id,
                        empleadoId: d.empleadoId || "",
                        nombre: d.nombre || "",
                        rol: d.rol || "",
                        dia: d.dia || "",
                        horaInicio: d.horaInicio || "",
                        horaFin: d.horaFin || "",
                    };
                });
                pintarSemana();
            } catch (e) {
                console.error(e);
                if (activo) $("semana").innerHTML = errorCarga("Error al cargar los horarios.");
            }
        }

        formulario.addEventListener("submit", async (e) => {

            e.preventDefault();

            if (!empleados || !empleados.length) {
                avisar("No hay empleados registrados", "error");
                return;
            }

            const inicio = formulario.inicio.value;
            const fin = formulario.fin.value;

            if (!inicio || !fin) {
                avisar("Escriba la hora de entrada y de salida", "error");
                return;
            }

            const empleado = empleados.find((x) => x.id === formulario.empleado.value);
            const dia = formulario.dia.value;

            // No tiene sentido asignar dos turnos el mismo dia a la misma persona
            if ((turnos || []).some((t) => t.dia === dia && t.empleadoId === empleado.id)) {
                avisar(`${empleado.nombre} ya tiene turno el ${dia}`, "error");
                return;
            }

            const boton = formulario.querySelector("button[type=submit]");
            boton.disabled = true;

            try {
                await addDoc(collection(db, "turnos"), {
                    empleadoId: empleado.id,
                    nombre: empleado.nombre,
                    rol: empleado.rol,
                    dia,
                    horaInicio: inicio,
                    horaFin: fin,
                });
                if (!activo) return;
                avisar("Turno agregado");
                formulario.inicio.value = "";
                formulario.fin.value = "";
                cargarTurnos();
            } catch (error) {
                console.error(error);
                avisar("Error al guardar el turno", "error");
            } finally {
                boton.disabled = false;
            }
        });

        $("semana").addEventListener("click", async (e) => {

            const boton = e.target.closest("[data-quitar]");
            if (!boton) return;

            const turno = turnos.find((t) => t.id === boton.dataset.quitar);
            if (!turno) return;

            const seguro = await confirmar({
                titulo: "Quitar turno",
                mensaje: `${esc(turno.nombre)}<br>${esc(turno.dia)} · ${esc(turno.horaInicio)} a ${esc(turno.horaFin)}`,
                aceptar: "Quitar",
                peligro: true,
            });

            if (!seguro) return;

            try {
                await deleteDoc(doc(db, "turnos", turno.id));
                if (!activo) return;
                avisar("Turno quitado");
                cargarTurnos();
            } catch (error) {
                console.error(error);
                avisar("Error al quitar el turno", "error");
            }
        });

        // A los empleados inactivos no se les arma turno
        getDocs(collection(db, "empleados"))
            .then((resultado) => {
                if (!activo) return;
                empleados = resultado.docs
                    .map((documento) => ({ id: documento.id, ...documento.data() }))
                    .filter((e) => e.activo !== false)
                    .map((e) => ({ id: e.id, nombre: e.nombre || e.correo || "", rol: e.rol || "" }))
                    .sort((a, b) => a.nombre.localeCompare(b.nombre, "es"));
                pintarEmpleados();
            })
            .catch((e) => {
                console.error(e);
                if (activo) formulario.empleado.innerHTML = `<option>Error al cargar el personal</option>`;
            });

        cargarTurnos();

        return () => {
            activo = false;
        };
    },
};
