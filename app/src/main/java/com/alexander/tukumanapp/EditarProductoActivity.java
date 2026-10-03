package com.alexander.tukumanapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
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

    private Button botonVolver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar_producto);

        db = FirebaseFirestore.getInstance();

        campoNombre = findViewById(R.id.campoNombre);
        campoPrecio = findViewById(R.id.campoPrecio);
        botonActualizar = findViewById(R.id.botonActualizar);
        botonEliminar = findViewById(R.id.botonEliminar);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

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
                preguntarSiElimina();
            }
        });
    }

    private void actualizarProducto() {

        String nombre = campoNombre.getText().toString().trim();
        String textoPrecio = campoPrecio.getText().toString().trim();

        if (nombre.isEmpty() || textoPrecio.isEmpty()) {
            Toast.makeText(this, "Complete los datos", Toast.LENGTH_SHORT).show();
            return;
        }

        double precio;
        try {
            precio = Double.parseDouble(textoPrecio.replace(",", "."));
        } catch (NumberFormatException e) {
            Toast.makeText(this, "El precio no es un número válido", Toast.LENGTH_SHORT).show();
            return;
        }

        if (precio <= 0) {
            Toast.makeText(this, "El precio debe ser mayor a cero", Toast.LENGTH_SHORT).show();
            return;
        }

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

    // Mostramos un mensaje para que no borren un producto sin querer
    private void preguntarSiElimina() {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Eliminar producto");
        dialogo.setMessage("¿Seguro que desea eliminar este producto?");

        dialogo.setPositiveButton("Si", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                eliminarProducto();
            }
        });

        dialogo.setNegativeButton("No", null);
        dialogo.show();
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
