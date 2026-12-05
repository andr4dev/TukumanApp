package com.alexander.tukumanapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;

public class HomeActivity extends PantallaBase {

    private TextView textoTitulo;
    private TextView textoSesion;

    private TextView tituloAtencion;
    private TextView tituloOperacion;
    private TextView tituloAdmin;

    private Button botonNuevaComanda;
    private Button botonTiquetera;
    private Button botonCaja;
    private Button botonComandas;

    private Button botonAlmacen;
    private Button botonMesas;
    private Button botonHorarios;
    private Button botonReportes;

    private Button botonVerProductos;
    private Button botonRegistrar;
    private Button botonCategorias;
    private Button botonCarta;
    private Button botonPersonal;

    private Button botonCerrarSesion;

    private Kpis kpis;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        buscarVistas();
        prepararBotones();

        // Android puede cerrar la aplicacion en segundo plano y reabrirla
        // justo en esta pantalla. Si el rol se perdio se vuelve a leer la
        // ficha, que es mas rapido que obligar a escribir la clave de nuevo
        if (Sesion.haySesion()) {
            mostrarMenu();
            return;
        }

        ocultarMenu();

        Sesion.recuperar(new Sesion.Oyente() {
            @Override
            public void listo(boolean hay, String error) {

                if (isFinishing()) {
                    return;
                }

                if (hay) {
                    mostrarMenu();
                    return;
                }

                if (error != null) {
                    Toast.makeText(HomeActivity.this, error, Toast.LENGTH_LONG).show();
                }

                volverAlLogin();
            }
        });
    }

    private void mostrarMenu() {
        mostrarSesion();
        acomodarSegunElRol();

        kpis.mostrar(true);
        kpis.escuchar();
    }

    // Mientras no se sepa el rol no se muestra ningun boton, para que nadie
    // alcance a tocar una pantalla que no le corresponde
    private void ocultarMenu() {

        textoTitulo.setText("Tukuman Resto-Bar");
        textoSesion.setText("Recuperando su sesión...");

        kpis.mostrar(false);

        mostrar(tituloAtencion, false);
        mostrar(tituloOperacion, false);
        mostrar(tituloAdmin, false);

        mostrar(botonNuevaComanda, false);
        mostrar(botonTiquetera, false);
        mostrar(botonCaja, false);
        mostrar(botonComandas, false);

        mostrar(botonAlmacen, false);
        mostrar(botonMesas, false);
        mostrar(botonHorarios, false);
        mostrar(botonReportes, false);

        mostrar(botonVerProductos, false);
        mostrar(botonRegistrar, false);
        mostrar(botonCategorias, false);
        mostrar(botonCarta, false);
        mostrar(botonPersonal, false);
    }

    private void volverAlLogin() {
        FirebaseAuth.getInstance().signOut();
        Sesion.limpiar();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void buscarVistas() {

        textoTitulo = findViewById(R.id.textoTitulo);
        textoSesion = findViewById(R.id.textoSesion);

        tituloAtencion = findViewById(R.id.tituloAtencion);
        tituloOperacion = findViewById(R.id.tituloOperacion);
        tituloAdmin = findViewById(R.id.tituloAdmin);

        botonNuevaComanda = findViewById(R.id.botonNuevaComanda);
        botonTiquetera = findViewById(R.id.botonTiquetera);
        botonCaja = findViewById(R.id.botonCaja);
        botonComandas = findViewById(R.id.botonComandas);

        botonAlmacen = findViewById(R.id.botonAlmacen);
        botonMesas = findViewById(R.id.botonMesas);
        botonHorarios = findViewById(R.id.botonHorarios);
        botonReportes = findViewById(R.id.botonReportes);

        botonVerProductos = findViewById(R.id.botonVerProductos);
        botonRegistrar = findViewById(R.id.botonRegistrar);
        botonCategorias = findViewById(R.id.botonCategorias);
        botonCarta = findViewById(R.id.botonCarta);
        botonPersonal = findViewById(R.id.botonPersonal);

        botonCerrarSesion = findViewById(R.id.botonCerrarSesion);

        kpis = new Kpis(this);
    }

    private void mostrarSesion() {

        if (Sesion.esAdmin()) {
            textoTitulo.setText("Panel Administrador");
        } else {
            textoTitulo.setText("Tukuman Resto-Bar");
        }

        textoSesion.setText(Sesion.getNombre() + "   ·   " + Sesion.getRol());
    }

    // Cada quien ve solo lo que le toca hacer. El encargado atiende mesas
    // y ademas cobra y lleva el almacen; la cocina solo ve la tiquetera
    private void acomodarSegunElRol() {

        mostrar(botonNuevaComanda, Sesion.atiendeMesas());
        mostrar(botonTiquetera, Sesion.trabajaEnCocina());
        mostrar(botonCaja, Sesion.manejaCaja());
        mostrar(botonComandas, Sesion.administra());

        mostrar(botonAlmacen, Sesion.administra());
        mostrar(botonMesas, Sesion.administra());
        mostrar(botonHorarios, Sesion.administra());
        mostrar(botonReportes, Sesion.administra());

        mostrar(botonVerProductos, Sesion.administra());
        mostrar(botonRegistrar, Sesion.esAdmin());
        mostrar(botonCategorias, Sesion.esAdmin());
        mostrar(botonCarta, Sesion.esAdmin());
        mostrar(botonPersonal, Sesion.esAdmin());

        // Si un bloque quedo sin botones tampoco se muestra su titulo
        mostrar(tituloAtencion, Sesion.atiendeMesas()
                || Sesion.trabajaEnCocina() || Sesion.manejaCaja());

        mostrar(tituloOperacion, Sesion.administra());
        mostrar(tituloAdmin, Sesion.esAdmin() || Sesion.administra());
    }

    private void mostrar(View vista, boolean puede) {
        vista.setVisibility(puede ? View.VISIBLE : View.GONE);
    }

    private void prepararBotones() {

        abrir(botonNuevaComanda, NuevaComandaActivity.class);
        abrir(botonTiquetera, TiqueteraActivity.class);
        abrir(botonCaja, CajaActivity.class);
        abrir(botonComandas, ComandasActivity.class);

        abrir(botonAlmacen, AlmacenActivity.class);
        abrir(botonMesas, MesasActivity.class);
        abrir(botonHorarios, HorariosActivity.class);
        abrir(botonReportes, ReportesActivity.class);

        abrir(botonVerProductos, ListaProductosActivity.class);
        abrir(botonRegistrar, ProductoActivity.class);
        abrir(botonCategorias, CategoriaActivity.class);
        abrir(botonCarta, CartaActivity.class);
        abrir(botonPersonal, PersonalActivity.class);

        botonCerrarSesion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cerrarSesion();
            }
        });
    }

    private void abrir(Button boton, final Class<?> pantalla) {

        boton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, pantalla));
            }
        });
    }

    private void cerrarSesion() {
        volverAlLogin();
    }

    // Sin esto los listeners siguen cobrando lecturas despues de cerrar
    @Override
    protected void onDestroy() {
        kpis.soltar();
        super.onDestroy();
    }
}
