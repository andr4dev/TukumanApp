package com.alexander.tukumanapp;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;

public class CategoriaActivity extends Activity {

    private ListView listaCategorias;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categoria);

        listaCategorias = findViewById(R.id.listaCategorias);

        // Las categorias estan guardadas en strings.xml
        String[] categorias = getResources().getStringArray(R.array.categorias);

        ArrayAdapter<String> adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                categorias);

        listaCategorias.setAdapter(adaptador);
    }
}
