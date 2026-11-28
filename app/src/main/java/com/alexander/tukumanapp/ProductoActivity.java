package com.alexander.tukumanapp;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Categoria;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ProductoActivity extends PantallaBase {

    private FirebaseFirestore db;

    private EditText campoNombre;
    private Spinner campoCategoria;
    private EditText campoPrecio;
    private EditText campoDescripcion;
    private CheckBox campoDisponible;
    private Button botonGuardar;

    private Button botonVolver;

    private ArrayList<Categoria> categorias;
    private ArrayAdapter<Categoria> adaptadorCategorias;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_producto);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.esAdmin(), "Solo el administrador puede registrar productos")) {
            return;
        }

        campoNombre = findViewById(R.id.campoNombre);
        campoCategoria = findViewById(R.id.campoCategoria);
        campoPrecio = findViewById(R.id.campoPrecio);
        campoDescripcion = findViewById(R.id.campoDescripcion);
        campoDisponible = findViewById(R.id.campoDisponible);
        botonGuardar = findViewById(R.id.botonGuardar);
        botonVolver = findViewById(R.id.botonVolver);

        categorias = new ArrayList<>();

        adaptadorCategorias = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                categorias);

        adaptadorCategorias.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        campoCategoria.setAdapter(adaptadorCategorias);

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

    // Se recargan en onResume para que aparezcan las categorias nuevas
    // que el administrador acaba de crear en la otra pantalla
    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarCategorias();
    }

    private void cargarCategorias() {

        db.collection("categorias")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        categorias.clear();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Categoria categoria = new Categoria();
                            categoria.setId(documento.getId());
                            categoria.setNombre(documento.getString("nombre"));

                            categorias.add(categoria);
                        }

                        adaptadorCategorias.notifyDataSetChanged();

                        // Sin categorias no se puede guardar porque el producto
                        // quedaria sin saber a que parte del menu pertenece
                        if (categorias.isEmpty()) {

                            botonGuardar.setEnabled(false);

                            Toast.makeText(ProductoActivity.this,
                                    "Primero registre las categorías del menú",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            botonGuardar.setEnabled(true);
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(ProductoActivity.this,
                                "Error al cargar las categorías",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void guardarProducto() {

        String nombre = campoNombre.getText().toString().trim();
        String textoPrecio = campoPrecio.getText().toString().trim();
        String descripcion = campoDescripcion.getText().toString().trim();

        if (categorias.isEmpty() || campoCategoria.getSelectedItem() == null) {
            Toast.makeText(this, "Primero registre las categorías del menú",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String categoria = campoCategoria.getSelectedItem().toString();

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
        datos.put("disponible", campoDisponible.isChecked());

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
        campoDisponible.setChecked(true);
    }
}
