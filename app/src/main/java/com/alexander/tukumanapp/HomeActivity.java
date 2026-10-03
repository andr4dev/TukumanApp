package com.alexander.tukumanapp;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import com.google.firebase.auth.FirebaseAuth;

public class HomeActivity extends Activity {

    private Button botonRegistrar;
    private Button botonVerProductos;
    private Button botonCategorias;
    private Button botonCerrarSesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        botonRegistrar = findViewById(R.id.botonRegistrar);
        botonVerProductos = findViewById(R.id.botonVerProductos);
        botonCategorias = findViewById(R.id.botonCategorias);
        botonCerrarSesion = findViewById(R.id.botonCerrarSesion);

        botonRegistrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, ProductoActivity.class));
            }
        });

        botonVerProductos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, ListaProductosActivity.class));
            }
        });

        botonCategorias.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, CategoriaActivity.class));
            }
        });

        botonCerrarSesion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cerrarSesion();
            }
        });
    }

    private void cerrarSesion() {

        FirebaseAuth.getInstance().signOut();

        Intent intent = new Intent(HomeActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
