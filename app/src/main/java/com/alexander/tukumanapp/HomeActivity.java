package com.alexander.tukumanapp;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;

public class HomeActivity extends Activity {

    private Button botonRegistrar;
    private Button botonVerProductos;
    private Button botonCerrarSesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        botonRegistrar = findViewById(R.id.botonRegistrar);
        botonVerProductos = findViewById(R.id.botonVerProductos);
        botonCerrarSesion = findViewById(R.id.botonCerrarSesion);

        // Estas dos pantallas todavia no estan hechas
        botonRegistrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(HomeActivity.this, "Pantalla en construcción", Toast.LENGTH_SHORT).show();
            }
        });

        botonVerProductos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(HomeActivity.this, "Pantalla en construcción", Toast.LENGTH_SHORT).show();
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
