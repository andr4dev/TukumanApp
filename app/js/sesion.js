// Quien esta trabajando y que puede hacer. Es la misma logica que
// Sesion.java y Empleado.java en la app Android, con los mismos mensajes

import {
    onAuthStateChanged,
    signInWithEmailAndPassword,
    signOut,
} from "firebase/auth";

import { auth, db, doc, getDoc } from "./firebase.js";

export const ROLES = {
    ADMIN: "ADMINISTRADOR",
    ENCARGADO: "ENCARGADO",
    MESERA: "MESERA",
    COCINA: "COCINA",
};

const ROLES_CONOCIDOS = Object.values(ROLES);

export const sesion = {
    empleado: null,
};

function rol() {
    return sesion.empleado ? sesion.empleado.rol : "";
}

// Si no hay nadie cargado se niegan todos los permisos
export const permisos = {
    esAdmin: () => rol() === ROLES.ADMIN,
    administra: () => rol() === ROLES.ADMIN || rol() === ROLES.ENCARGADO,
    manejaCaja: () => rol() === ROLES.ADMIN || rol() === ROLES.ENCARGADO,
    atiendeMesas: () => [ROLES.ADMIN, ROLES.ENCARGADO, ROLES.MESERA].includes(rol()),
    trabajaEnCocina: () => rol() === ROLES.ADMIN || rol() === ROLES.COCINA,
};

// Firebase solo dice que la contrasena es correcta. El rol con el que
// entra cada quien esta en la coleccion de empleados, y una cuenta sin
// ficha, desactivada o con un rol desconocido no entra
async function buscarFicha(usuario) {

    let documento;

    try {
        documento = await getDoc(doc(db, "empleados", usuario.uid));
    } catch (e) {
        return { error: "No se pudo leer su perfil. Revise la conexión e intente de nuevo." };
    }

    if (!documento.exists()) {
        return { error: "Su cuenta no tiene ficha de empleado. Pida al administrador que lo registre." };
    }

    const datos = documento.data();

    if (datos.activo === false) {
        return { error: "Su cuenta está desactivada. Hable con el administrador." };
    }

    if (!ROLES_CONOCIDOS.includes(datos.rol)) {
        return { error: "Su ficha no tiene un rol válido. Hable con el administrador." };
    }

    return {
        empleado: {
            id: usuario.uid,
            correo: usuario.email,
            nombre: datos.nombre || usuario.email,
            rol: datos.rol,
        },
    };
}

// Un solo punto de entrada: cada vez que Firebase confirma o cierra una
// sesion (al abrir la pagina, al ingresar, al salir) se avisa aqui con
// el empleado listo o con el motivo por el que no puede entrar
export function escucharSesion(alCambiar) {

    // Al rechazar una cuenta se cierra su sesion, y ese cierre vuelve a
    // avisar aqui con usuario vacio. El motivo se guarda para entregarlo
    // en ese segundo aviso; si no, el mensaje se borraria antes de verse
    let motivoDeSalida = null;

    return onAuthStateChanged(auth, async (usuario) => {

        if (!usuario) {
            sesion.empleado = null;
            const motivo = motivoDeSalida;
            motivoDeSalida = null;
            alCambiar(null, motivo);
            return;
        }

        const { empleado, error } = await buscarFicha(usuario);

        if (error) {
            sesion.empleado = null;
            motivoDeSalida = error;
            await signOut(auth);
            return;
        }

        sesion.empleado = empleado;
        alCambiar(empleado, null);
    });
}

const ERRORES_DE_INGRESO = {
    "auth/invalid-credential": "Correo o contraseña incorrectos",
    "auth/invalid-login-credentials": "Correo o contraseña incorrectos",
    "auth/wrong-password": "Correo o contraseña incorrectos",
    "auth/user-not-found": "Correo o contraseña incorrectos",
    "auth/invalid-email": "El correo no es válido",
    "auth/user-disabled": "Esta cuenta fue deshabilitada en Firebase",
    "auth/too-many-requests": "Demasiados intentos. Espere unos minutos y vuelva a probar",
    "auth/network-request-failed": "No hay conexión a internet",
};

// Devuelve el texto del error, o null si la contrasena fue aceptada
export async function ingresar(correo, clave) {
    try {
        await signInWithEmailAndPassword(auth, correo, clave);
        return null;
    } catch (e) {
        return ERRORES_DE_INGRESO[e.code] || "No se pudo iniciar sesión";
    }
}

export function salir() {
    sesion.empleado = null;
    return signOut(auth);
}
