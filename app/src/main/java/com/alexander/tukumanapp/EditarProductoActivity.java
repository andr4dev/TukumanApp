package com.alexander.tukumanapp;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EditarProductoActivity extends Activity {

    private FirebaseFirestore db;

    private EditText campoNombre;
    private EditText campoPrecio;
    private Button botonActualizar;
    private Button botonEliminar;

    // El id del producto llega desde la lista de productos
    private String idProducto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar_producto);

        db = FirebaseFirestore.getInstance();

        campoNombre = findViewById(R.id.campoNombre);
        campoPrecio = findViewById(R.id.campoPrecio);
        botonActualizar = findViewById(R.id.botonActualizar);
        botonEliminar = findViewById(R.id.botonEliminar);

        idProducto = getIntent().getStringExtra("id");

        if (idProducto == null) {
            Toast.makeText(this, "No se encontró el producto", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Mostramos los datos que ya tenia el producto
        campoNombre.setText(getIntent().getStringExtra("nombre"));
        campoPrecio.setText(String.valueOf(getIntent().getDoubleExtra("precio", 0)));

        botonActualizar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                actualizarProducto();
            }
        });

        botonEliminar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                eliminarProducto();
            }
        });
    }

    private void actualizarProducto() {

        String nombre = campoNombre.getText().toString().trim();
        String textoPrecio = campoPrecio.getText().toString().trim();

        double precio = Double.parseDouble(textoPrecio);

        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("precio", precio);

        db.collection("productos")
                .document(idProducto)
                .update(datos)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(EditarProductoActivity.this,
                                "Producto actualizado",
                                Toast.LENGTH_SHORT).show();

                        finish();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(EditarProductoActivity.this,
                                "Error al actualizar",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void eliminarProducto() {

        db.collection("productos")
                .document(idProducto)
                .delete()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(EditarProductoActivity.this,
                                "Producto eliminado",
                                Toast.LENGTH_SHORT).show();

                        finish();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(EditarProductoActivity.this,
                                "Error al eliminar",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
