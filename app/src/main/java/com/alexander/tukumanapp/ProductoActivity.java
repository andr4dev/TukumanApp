package com.alexander.tukumanapp;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class ProductoActivity extends Activity {

    private FirebaseFirestore db;

    private EditText campoNombre;
    private EditText campoCategoria;
    private EditText campoPrecio;
    private EditText campoDescripcion;
    private Button botonGuardar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_producto);

        db = FirebaseFirestore.getInstance();

        campoNombre = findViewById(R.id.campoNombre);
        campoCategoria = findViewById(R.id.campoCategoria);
        campoPrecio = findViewById(R.id.campoPrecio);
        campoDescripcion = findViewById(R.id.campoDescripcion);
        botonGuardar = findViewById(R.id.botonGuardar);

        botonGuardar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                guardarProducto();
            }
        });
    }

    private void guardarProducto() {

        String nombre = campoNombre.getText().toString().trim();
        String categoria = campoCategoria.getText().toString().trim();
        String textoPrecio = campoPrecio.getText().toString().trim();
        String descripcion = campoDescripcion.getText().toString().trim();

        double precio = Double.parseDouble(textoPrecio);

        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("categoria", categoria);
        datos.put("precio", precio);
        datos.put("descripcion", descripcion);

        db.collection("productos")
                .add(datos)
                .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                    @Override
                    public void onSuccess(DocumentReference documentReference) {

                        Toast.makeText(ProductoActivity.this,
                                "Producto guardado",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(ProductoActivity.this,
                                "Error al guardar",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
