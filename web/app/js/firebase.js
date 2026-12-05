// Conexion con Firebase. Es el MISMO proyecto que usa la app Android
// (app/google-services.json): las comandas que se envian desde el celular
// aparecen aqui y al reves, porque las dos leen la misma base.
//
// Estos datos no son secretos. Firebase los publica en todo cliente web;
// lo que protege la informacion son las reglas de firestore.rules, que
// revisan el rol de cada empleado en el servidor

import { initializeApp } from "firebase/app";
import { getAuth } from "firebase/auth";
import {
    initializeFirestore,
    persistentLocalCache,
    persistentMultipleTabManager,
} from "firebase/firestore";

export const configuracion = {
    apiKey: "AIzaSyDh5GSH5nWZHK66smr0Zv8-f77jTD_T5BA",
    authDomain: "pmovil-aab36.firebaseapp.com",
    projectId: "pmovil-aab36",
    storageBucket: "pmovil-aab36.firebasestorage.app",
    messagingSenderId: "824274981749",
};

export const app = initializeApp(configuracion);

export const auth = getAuth(app);

// Igual que en Android, se guarda una copia local: si se cae el wifi del
// local la pantalla sigue mostrando lo ultimo y las escrituras se envian
// solas al volver la conexion. Funciona aunque haya varias pestanas abiertas
export const db = initializeFirestore(app, {
    localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() }),
});

// Las paginas importan todo lo de Firestore desde aqui, junto con db
export * from "firebase/firestore";
