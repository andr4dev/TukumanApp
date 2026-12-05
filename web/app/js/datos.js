// Lectura de Firestore que comparten varias pantallas.
//
// El menu lateral, el inicio, la cocina y la caja necesitan los mismos
// datos en vivo: las comandas abiertas y las mesas. En vez de que cada
// uno abra su propia suscripcion, se abre una sola por coleccion y todos
// se cuelgan de ella. Asi una comanda nueva cuesta una lectura, no cuatro

import {
    db, collection, query, where, orderBy, onSnapshot, getDocs,
} from "./firebase.js";

import { fechaDe, inicioDelDia, esc } from "./ui.js";

// ---------- Estados (Comanda.java, Mesa.java, Insumo.java) ----------

export const COMANDA = {
    ENVIADA: "ENVIADA",
    EN_COCINA: "EN COCINA",
    LISTA: "LISTA",
    COBRADA: "COBRADA",
};

export const MESA = {
    LIBRE: "LIBRE",
    OCUPADA: "OCUPADA",
};

export const TIPOS_INSUMO = ["Bebida", "Gaseosa", "Insumo", "Descartable"];

export const DIAS = ["Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];

const ROTULOS_COMANDA = {
    [COMANDA.ENVIADA]: { texto: "Por empezar", clase: "ambar" },
    [COMANDA.EN_COCINA]: { texto: "En cocina", clase: "naranja" },
    [COMANDA.LISTA]: { texto: "Lista", clase: "verde" },
    [COMANDA.COBRADA]: { texto: "Cobrada", clase: "neutro" },
};

// El estado siempre lleva texto ademas del color, para quien no
// distingue los colores y para la impresion en blanco y negro
export function chipComanda(estado) {
    const rotulo = ROTULOS_COMANDA[estado] || { texto: estado || "—", clase: "neutro" };
    return `<span class="chip chip-${rotulo.clase}"><i></i>${esc(rotulo.texto)}</span>`;
}

export function chipMesa(estado) {
    return estado === MESA.OCUPADA
        ? `<span class="chip chip-naranja"><i></i>Ocupada</span>`
        : `<span class="chip chip-verde"><i></i>Libre</span>`;
}

// ---------- De documento a objeto ----------

export function comandaDe(documento) {
    const d = documento.data();
    return {
        id: documento.id,
        mesa: Number(d.mesa) || 0,
        mesaId: d.mesaId || "",
        mozo: d.mozo || "",
        mozoId: d.mozoId || "",
        estado: d.estado || COMANDA.ENVIADA,
        total: Number(d.total) || 0,
        cantidadItems: Number(d.cantidadItems) || 0,
        fecha: fechaDe(d.fecha),
        fechaCobro: fechaDe(d.fechaCobro),
        cobradoPor: d.cobradoPor || "",
    };
}

export function mesaDe(documento) {
    const d = documento.data();
    return {
        id: documento.id,
        numero: Number(d.numero) || 0,
        capacidad: Number(d.capacidad) || 0,
        zona: d.zona || "",
        estado: d.estado || MESA.LIBRE,
    };
}

export function insumoDe(documento) {
    const d = documento.data();
    const stock = Number(d.stock) || 0;
    const stockMinimo = Number(d.stockMinimo) || 0;
    return {
        id: documento.id,
        nombre: d.nombre || "",
        tipo: d.tipo || "",
        unidad: d.unidad || "",
        stock,
        stockMinimo,
        agotado: stock <= 0,
        porAcabarse: stock > 0 && stock <= stockMinimo,
    };
}

export function productoDe(documento) {
    const d = documento.data();
    return {
        id: documento.id,
        nombre: d.nombre || "",
        categoria: d.categoria || "",
        precio: Number(d.precio) || 0,
        descripcion: d.descripcion || "",
        // Los productos guardados antes no tienen este campo: se toman como disponibles
        disponible: d.disponible !== false,
    };
}

// Primero las mas antiguas, que son las que llevan mas tiempo esperando
export function porAntiguedad(una, otra) {
    if (!una.fecha && !otra.fecha) return 0;
    if (!una.fecha) return 1;
    if (!otra.fecha) return -1;
    return una.fecha - otra.fecha;
}

// ---------- Fuentes en vivo ----------

const fuentes = {

    // Lo que todavia no se cobra: cocina, caja, inicio y los contadores
    // del menu salen de aqui. El filtro lo hace Firestore, no el navegador
    abiertas: {
        consulta: () => query(collection(db, "comandas"),
            where("estado", "in", [COMANDA.ENVIADA, COMANDA.EN_COCINA, COMANDA.LISTA])),
        convertir: comandaDe,
    },

    mesas: {
        consulta: () => query(collection(db, "mesas"), orderBy("numero")),
        convertir: mesaDe,
    },

    // Las cobradas de la ultima semana, para la venta del dia y el grafico
    // del inicio. Solo las cobradas tienen fechaCobro, asi que el filtro
    // por fecha ya deja fuera a las abiertas
    cobradas: {
        consulta: () => query(collection(db, "comandas"),
            where("fechaCobro", ">=", inicioDelDia(-6))),
        convertir: comandaDe,
        caducaAMedianoche: true,
    },

    almacen: {
        consulta: () => collection(db, "almacen"),
        convertir: insumoDe,
    },
};

for (const fuente of Object.values(fuentes)) {
    fuente.datos = null;
    fuente.error = null;
    fuente.oyentes = new Set();
    fuente.baja = null;
    fuente.dia = null;
}

function abrir(fuente) {

    fuente.dia = inicioDelDia().getTime();

    fuente.baja = onSnapshot(fuente.consulta(), (resultado) => {
        fuente.error = null;
        fuente.datos = resultado.docs.map(fuente.convertir);
        fuente.oyentes.forEach((oyente) => oyente(fuente.datos, null));
    }, (error) => {
        console.error(error);
        fuente.error = error;
        fuente.oyentes.forEach((oyente) => oyente(fuente.datos, error));
    });
}

function cerrar(fuente) {
    if (fuente.baja) fuente.baja();
    fuente.baja = null;
    fuente.datos = null;
    fuente.error = null;
}

// Devuelve la funcion para dejar de escuchar. La suscripcion con Firestore
// sigue abierta mientras dure la sesion: volver a una pantalla ya visitada
// es instantaneo y no vuelve a cobrar las lecturas
export function suscribir(nombre, oyente) {

    const fuente = fuentes[nombre];

    // La ventana de "la ultima semana" se corre al cambiar de dia
    if (fuente.baja && fuente.caducaAMedianoche && fuente.dia !== inicioDelDia().getTime()) {
        cerrar(fuente);
    }

    fuente.oyentes.add(oyente);

    if (!fuente.baja) {
        abrir(fuente);
    } else if (fuente.datos || fuente.error) {
        oyente(fuente.datos, fuente.error);
    }

    return () => fuente.oyentes.delete(oyente);
}

// Reintenta una fuente que fallo (por ejemplo, tras perder el permiso)
export function reabrir(nombre) {
    const fuente = fuentes[nombre];
    cerrar(fuente);
    if (fuente.oyentes.size) abrir(fuente);
}

// Al cerrar sesion: sin esto las suscripciones seguirian abiertas con
// el permiso del empleado anterior
export function detenerTodo() {
    for (const fuente of Object.values(fuentes)) {
        cerrar(fuente);
        fuente.oyentes.clear();
    }
}

// ---------- Lineas de las comandas (DetalleComandas.java) ----------

// Firestore no acepta mas de 30 valores en un "in", asi que se pide
// por tandas. Devuelve un Map de comandaId -> lineas
export async function cargarLineas(ids) {

    const lineas = new Map();
    const tandas = [];

    for (let i = 0; i < ids.length; i += 30) {
        tandas.push(ids.slice(i, i + 30));
    }

    const resultados = await Promise.all(tandas.map((tanda) =>
        getDocs(query(collection(db, "detalle_comanda"), where("comandaId", "in", tanda)))
            .catch((e) => {
                console.error(e);
                return null;
            })));

    resultados.forEach((resultado, i) => {

        // Una tanda que fallo no se marca: asi se vuelve a pedir despues
        if (!resultado) return;

        // Las comandas sin lineas tambien se marcan, para no volver a pedirlas
        tandas[i].forEach((id) => lineas.set(id, []));

        resultado.forEach((documento) => {

            const d = documento.data();
            if (!d.comandaId) return;

            if (!lineas.has(d.comandaId)) lineas.set(d.comandaId, []);

            lineas.get(d.comandaId).push({
                id: documento.id,
                productoId: d.productoId || "",
                nombre: d.nombre || "",
                cantidad: Number(d.cantidad) || 0,
                precio: Number(d.precio) || 0,
            });
        });
    });

    return lineas;
}

// Cache de lineas para las pantallas en vivo. Las lineas de una comanda
// se escriben una vez, junto con ella, y no cambian: no hace falta volver
// a pedirlas cada vez que cocina mueve un ticket
export function crearCacheDeLineas(alLlegar) {

    const cache = new Map();
    const pedidas = new Set();

    // Si una tanda falla no se reintenta enseguida: alLlegar vuelve a pintar,
    // el pintado vuelve a pedir, y sin esta pausa seria un bucle de lecturas
    const reintentarDesde = new Map();

    return {
        de: (id) => cache.get(id),

        async asegurar(ids) {

            const ahora = Date.now();

            const faltan = ids.filter((id) => !cache.has(id)
                && !pedidas.has(id)
                && !((reintentarDesde.get(id) || 0) > ahora));

            if (!faltan.length) return;

            faltan.forEach((id) => pedidas.add(id));

            const nuevas = await cargarLineas(faltan);

            faltan.forEach((id) => {
                pedidas.delete(id);
                if (nuevas.has(id)) cache.set(id, nuevas.get(id));
                else reintentarDesde.set(id, ahora + 30000);
            });

            alLlegar();
        },
    };
}
