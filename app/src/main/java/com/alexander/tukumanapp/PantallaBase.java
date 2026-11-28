package com.alexander.tukumanapp;

import android.app.Activity;
import android.widget.Toast;

// Base de todas las pantallas. Reune dos cosas que antes se repetian en
// cada actividad y que en algunos casos faltaban
public abstract class PantallaBase extends Activity {

    // Cierra la pantalla con un aviso cuando el rol no alcanza.
    //
    // Esconder el boton en el menu no es suficiente: la pantalla se puede
    // abrir igual desde otra actividad o quedar en la pila despues de un
    // cambio de rol. El permiso se revisa aqui, al entrar
    protected boolean exigir(boolean permitido, String aviso) {

        if (permitido) {
            return true;
        }

        Toast.makeText(this, aviso, Toast.LENGTH_LONG).show();
        finish();

        return false;
    }

    // finish() dentro de onCreate no corta el ciclo de vida: onResume se
    // ejecuta igual. Si la pantalla se cerro por falta de permiso, sus
    // vistas y sus listas nunca se crearon, y recargar los datos cerraba
    // la aplicacion. Lo mismo pasa cuando Firestore responde tarde, ya
    // con la pantalla cerrada
    protected boolean cerrada() {
        return isFinishing() || isDestroyed();
    }
}
