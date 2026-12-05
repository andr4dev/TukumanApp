// Personal (PersonalActivity y RegistrarEmpleadoActivity). El administrador
// da de alta las cuentas con su rol y puede desactivarlas

import { initializeApp, getApps } from "firebase/app";
import {
    initializeAuth, inMemoryPersistence, createUserWithEmailAndPassword, signOut,
} from "firebase/auth";

import { sesion, ROLES } from "../sesion.js";
import { configuracion, db, collection, doc, getDocs, setDoc, updateDoc, deleteDoc } from "../firebase.js";
import {
    esc, icono, iniciales, plural, avisar, abrirModal, confirmar, vacio, cargando, errorCarga,
} from "../ui.js";

const ROLES_EN_ORDEN = [ROLES.MESERA, ROLES.COCINA, ROLES.ENCARGADO, ROLES.ADMIN];

const TONO_ROL = {
    [ROLES.ADMIN]: "magenta",
    [ROLES.ENCARGADO]: "naranja",
    [ROLES.MESERA]: "verde",
    [ROLES.COCINA]: "ambar",
};

// Si la cuenta se crea con la conexion normal, Firebase deja conectado al
// empleado nuevo y saca al administrador. Por eso se usa una segunda
// conexion solo para registrar, igual que en la app Android. Vive en
// memoria: no queda guardada en el navegador
let authRegistro = null;

function conexionDeRegistro() {
    if (!authRegistro) {
        const app = getApps().find((a) => a.name === "registro") || initializeApp(configuracion, "registro");
        authRegistro = initializeAuth(app, { persistence: inMemoryPersistence });
    }
    return authRegistro;
}

const ERRORES_DE_REGISTRO = {
    "auth/email-already-in-use": "Ese correo ya tiene una cuenta",
    "auth/invalid-email": "El correo no es válido",
    "auth/weak-password": "La contraseña es muy débil",
    "auth/network-request-failed": "No hay conexión a internet",
};

export default {

    montar(raiz) {

        let activo = true;
        let empleados = null;

        raiz.innerHTML = `
            <section class="panel">
                <div class="barra-filtros">
                    <p class="texto-suave" id="resumen"></p>
                    <button type="button" class="boton boton-primario" id="nuevo">${icono("mas")}Nuevo empleado</button>
                </div>
                <div id="lista">${cargando()}</div>
            </section>`;

        const $ = (id) => raiz.querySelector(`#${id}`);

        function pintar() {

            if (!empleados) return;

            const inactivos = empleados.filter((e) => !e.activo).length;
            $("resumen").textContent = `${plural(empleados.length, "empleado", "empleados")}${inactivos ? ` · ${inactivos} inactivos` : ""}`;

            if (!empleados.length) {
                $("lista").innerHTML = vacio("Todavía no hay empleados registrados.", "personal");
                return;
            }

            const yo = sesion.empleado.id;

            $("lista").innerHTML = `
                <div class="tabla-envoltura">
                    <table class="tabla">
                        <thead><tr><th>Empleado</th><th>Rol</th><th>Estado</th><th class="acciones-celda"><span class="sr-only">Acciones</span></th></tr></thead>
                        <tbody>
                            ${empleados.map((e) => `
                                <tr class="${e.activo ? "" : "atenuada"}">
                                    <td>
                                        <span class="persona">
                                            <span class="avatar pequeno tono-${TONO_ROL[e.rol] || "neutro"}">${esc(iniciales(e.nombre))}</span>
                                            <span><strong>${esc(e.nombre)}</strong>${e.id === yo ? ` <span class="marca-propia">Usted</span>` : ""}<small class="bajo">${esc(e.correo)}</small></span>
                                        </span>
                                    </td>
                                    <td><span class="chip chip-${TONO_ROL[e.rol] || "neutro"}"><i></i>${esc(e.rol || "Sin rol")}</span></td>
                                    <td>${e.activo ? `<span class="chip chip-verde"><i></i>Activo</span>` : `<span class="chip chip-neutro"><i></i>Inactivo</span>`}</td>
                                    <td class="acciones-celda">
                                        ${e.id === yo ? "" : `
                                        <button type="button" class="boton boton-pequeno boton-neutro" data-estado="${esc(e.id)}">${e.activo ? "Desactivar" : "Activar"}</button>
                                        <button type="button" class="boton-icono peligro" data-eliminar="${esc(e.id)}" aria-label="Eliminar a ${esc(e.nombre)}" title="Eliminar">${icono("basura")}</button>`}
                                    </td>
                                </tr>`).join("")}
                        </tbody>
                    </table>
                </div>
                <p class="texto-suave pie-lista">Para que alguien deje de trabajar, desactívelo: no podrá entrar ni en la web ni en el celular. Su propia cuenta no se puede desactivar desde aquí.</p>`;
        }

        async function cargar() {
            try {
                const resultado = await getDocs(collection(db, "empleados"));
                if (!activo) return;
                empleados = resultado.docs.map((d) => {
                    const datos = d.data();
                    return {
                        id: d.id,
                        nombre: datos.nombre || "",
                        correo: datos.correo || "",
                        rol: datos.rol || "",
                        activo: datos.activo !== false,
                    };
                }).sort((a, b) => Number(b.activo) - Number(a.activo)
                    || ROLES_EN_ORDEN.indexOf(b.rol) - ROLES_EN_ORDEN.indexOf(a.rol)
                    || a.nombre.localeCompare(b.nombre, "es"));
                pintar();
            } catch (e) {
                console.error(e);
                if (activo) $("lista").innerHTML = errorCarga("Error al cargar el personal.");
            }
        }

        $("nuevo").addEventListener("click", () => {

            abrirModal({
                titulo: "Nuevo empleado",
                contenido: `
                    <label class="campo"><span>Nombre completo</span><input name="nombre" type="text" maxlength="60" autocomplete="off" required></label>
                    <label class="campo"><span>Correo</span><input name="correo" type="email" autocomplete="off" required></label>
                    <div class="campos-dos">
                        <label class="campo"><span>Contraseña</span><input name="clave" type="password" autocomplete="new-password" minlength="6" required></label>
                        <label class="campo"><span>Rol</span>
                            <select name="rol">${ROLES_EN_ORDEN.map((r) => `<option>${r}</option>`).join("")}</select></label>
                    </div>
                    <p class="texto-suave">Con este correo y contraseña entrará a la web y a la app Android.</p>`,
                acciones: [
                    { texto: "Cancelar" },
                    {
                        texto: "Registrar",
                        tipo: "primario",
                        ocupado: "Registrando…",
                        alPulsar: async (formulario) => {

                            const nombre = formulario.nombre.value.trim();
                            const correo = formulario.correo.value.trim();
                            const clave = formulario.clave.value.trim();
                            const rol = formulario.rol.value;

                            if (!nombre || !correo || !clave) {
                                avisar("Complete los datos", "error");
                                return false;
                            }

                            if (!correo.includes("@")) {
                                avisar("El correo no es válido", "error");
                                return false;
                            }

                            // Firebase no acepta contrasenas de menos de 6 caracteres
                            if (clave.length < 6) {
                                avisar("La contraseña debe tener al menos 6 caracteres", "error");
                                return false;
                            }

                            const registro = conexionDeRegistro();
                            let uid;

                            try {
                                const resultado = await createUserWithEmailAndPassword(registro, correo, clave);
                                uid = resultado.user.uid;
                            } catch (e) {
                                avisar(ERRORES_DE_REGISTRO[e.code] || `No se pudo crear la cuenta (${e.code || e.message})`, "error");
                                return false;
                            } finally {
                                // Que no quede ninguna sesion abierta del empleado
                                signOut(registro).catch(() => {});
                            }

                            // El id de la ficha es el mismo de Authentication, asi
                            // cada empleado queda enlazado con su cuenta
                            try {
                                await setDoc(doc(db, "empleados", uid), { nombre, correo, rol, activo: true });
                            } catch (e) {
                                console.error(e);
                                avisar("La cuenta se creó pero no se guardaron los datos", "error");
                                return false;
                            }

                            avisar(`${nombre} quedó registrado como ${rol}`);
                            cargar();
                        },
                    },
                ],
            });
        });

        $("lista").addEventListener("click", async (e) => {

            const botonEstado = e.target.closest("[data-estado]");
            const botonEliminar = e.target.closest("[data-eliminar]");
            const id = botonEstado?.dataset.estado || botonEliminar?.dataset.eliminar;
            const empleado = id && empleados.find((x) => x.id === id);

            if (!empleado) return;

            if (botonEstado) {

                // Un empleado desactivado sigue registrado pero no puede
                // trabajar; por eso es mejor desactivarlo que borrarlo
                const nuevo = !empleado.activo;
                botonEstado.disabled = true;

                try {
                    await updateDoc(doc(db, "empleados", empleado.id), { activo: nuevo });
                    avisar(nuevo ? `${empleado.nombre} fue activado` : `${empleado.nombre} fue desactivado`);
                    cargar();
                } catch (error) {
                    console.error(error);
                    avisar("Error al cambiar el estado", "error");
                    botonEstado.disabled = false;
                }
                return;
            }

            // Desde la aplicacion no se puede borrar la cuenta de Firebase
            // Authentication; eso se hace desde la consola de Firebase
            const seguro = await confirmar({
                titulo: "Eliminar empleado",
                mensaje: `Se borran los datos de <strong>${esc(empleado.nombre)}</strong>, pero su cuenta de ingreso sigue existiendo. Si solo quiere que deje de trabajar, mejor desactívelo.`,
                aceptar: "Eliminar",
                peligro: true,
            });

            if (!seguro) return;

            try {
                await deleteDoc(doc(db, "empleados", empleado.id));
                avisar("Empleado eliminado");
                cargar();
            } catch (error) {
                console.error(error);
                avisar("Error al eliminar", "error");
            }
        });

        cargar();

        return () => {
            activo = false;
        };
    },
};
