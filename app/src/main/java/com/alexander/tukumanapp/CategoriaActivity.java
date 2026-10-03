package com.alexander.tukumanapp;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;

public class CategoriaActivity extends Activity {

    private ListView listaCategorias;

    private Button botonVolver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categoria);

        listaCategorias = findViewById(R.id.listaCategorias);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Las categorias estan guardadas en strings.xml
        String[] categorias = getResources().getStringArray(R.array.categorias);

        ArrayAdapter<String> adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                categorias);

        listaCategorias.setAdapter(adaptador);
    }
}
