package com.alexander.tukumanapp;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashMap;
import java.util.Map;

public class ProductoActivity extends Activity {

    private FirebaseFirestore db;

    private EditText campoNombre;
    private Spinner campoCategoria;
    private EditText campoPrecio;
    private EditText campoDescripcion;
    private Button botonGuardar;

    private Button botonVolver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_producto);

        db = FirebaseFirestore.getInstance();

        campoNombre = findViewById(R.id.campoNombre);
        campoCategoria = findViewById(R.id.campoCategoria);

        // Llenamos el spinner con las categorias de strings.xml
        ArrayAdapter<CharSequence> adaptadorCategorias = ArrayAdapter.createFromResource(this,
                R.array.categorias,
                android.R.layout.simple_spinner_item);

        adaptadorCategorias.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        campoCategoria.setAdapter(adaptadorCategorias);
        campoPrecio = findViewById(R.id.campoPrecio);
        campoDescripcion = findViewById(R.id.campoDescripcion);
        botonGuardar = findViewById(R.id.botonGuardar);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        botonGuardar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                guardarProducto();
            }
        });
    }

    private void guardarProducto() {

        String nombre = campoNombre.getText().toString().trim();
        String categoria = campoCategoria.getSelectedItem().toString();
        String textoPrecio = campoPrecio.getText().toString().trim();
        String descripcion = campoDescripcion.getText().toString().trim();

        if (nombre.isEmpty() || textoPrecio.isEmpty()) {
            Toast.makeText(this, "Complete los datos", Toast.LENGTH_SHORT).show();
            return;
        }

        // Si el usuario escribe letras o una coma, parseDouble lanza error
        // y la aplicacion se cierra, por eso usamos try catch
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

        final Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("categoria", categoria);
        datos.put("precio", precio);
        datos.put("descripcion", descripcion);

        // Apagamos el boton para que no lo puedan presionar dos veces
        // mientras se esta guardando el producto
        botonGuardar.setEnabled(false);

        // Antes de guardar buscamos si ya hay un producto con el mismo nombre
        db.collection("productos")
                .whereEqualTo("nombre", nombre)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        if (!resultado.isEmpty()) {

                            Toast.makeText(ProductoActivity.this,
                                    "Ya existe un producto con ese nombre",
                                    Toast.LENGTH_SHORT).show();

                            botonGuardar.setEnabled(true);
                            return;
                        }

                        guardarEnFirestore(datos);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(ProductoActivity.this,
                                "Error al revisar los productos",
                                Toast.LENGTH_SHORT).show();

                        botonGuardar.setEnabled(true);
                    }
                });
    }

    private void guardarEnFirestore(Map<String, Object> datos) {

        db.collection("productos")
                .add(datos)
                .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                    @Override
                    public void onSuccess(DocumentReference documentReference) {

                        Toast.makeText(ProductoActivity.this,
                                "Producto guardado",
                                Toast.LENGTH_SHORT).show();

                        limpiarCampos();
                        botonGuardar.setEnabled(true);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(ProductoActivity.this,
                                "Error al guardar",
                                Toast.LENGTH_SHORT).show();

                        botonGuardar.setEnabled(true);
                    }
                });
    }

    private void limpiarCampos() {
        campoNombre.setText("");
        campoPrecio.setText("");
        campoDescripcion.setText("");
    }
}
