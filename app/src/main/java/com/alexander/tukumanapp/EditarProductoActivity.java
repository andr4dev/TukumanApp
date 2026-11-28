package com.alexander.tukumanapp;

import android.app.AlertDialog;
import android.content.DialogInterface;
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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Categoria;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class EditarProductoActivity extends PantallaBase {

    private FirebaseFirestore db;

    private EditText campoNombre;
    private Spinner campoCategoria;
    private EditText campoPrecio;
    private EditText campoDescripcion;
    private CheckBox campoDisponible;
    private Button botonActualizar;
    private Button botonEliminar;

    // El id del producto llega desde la lista de productos
    private String idProducto;

    // La categoria que tenia el producto, para dejarla marcada en el spinner
    private String categoriaActual;

    private Button botonVolver;

    private ArrayList<Categoria> categorias;
    private ArrayAdapter<Categoria> adaptadorCategorias;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar_producto);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.esAdmin(), "Solo el administrador puede editar la carta")) {
            return;
        }

        campoNombre = findViewById(R.id.campoNombre);
        campoCategoria = findViewById(R.id.campoCategoria);
        campoPrecio = findViewById(R.id.campoPrecio);
        campoDescripcion = findViewById(R.id.campoDescripcion);
        campoDisponible = findViewById(R.id.campoDisponible);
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

        categorias = new ArrayList<>();

        adaptadorCategorias = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                categorias);

        adaptadorCategorias.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        campoCategoria.setAdapter(adaptadorCategorias);

        // Mostramos los datos que ya tenia el producto
        campoNombre.setText(getIntent().getStringExtra("nombre"));
        campoPrecio.setText(Dinero.numero(getIntent().getDoubleExtra("precio", 0)));
        campoDescripcion.setText(getIntent().getStringExtra("descripcion"));
        campoDisponible.setChecked(getIntent().getBooleanExtra("disponible", true));

        categoriaActual = getIntent().getStringExtra("categoria");

        cargarCategorias();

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
                        marcarCategoriaActual();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(EditarProductoActivity.this,
                                "Error al cargar las categorías",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // Dejamos el spinner en la categoria que el producto ya tenia
    private void marcarCategoriaActual() {

        if (categoriaActual == null) {
            return;
        }

        for (int i = 0; i < categorias.size(); i++) {

            String nombre = categorias.get(i).getNombre();

            if (nombre != null && nombre.equals(categoriaActual)) {
                campoCategoria.setSelection(i);
                return;
            }
        }
    }

    private void actualizarProducto() {

        String nombre = campoNombre.getText().toString().trim();
        String textoPrecio = campoPrecio.getText().toString().trim();
        String descripcion = campoDescripcion.getText().toString().trim();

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
        datos.put("descripcion", descripcion);
        datos.put("disponible", campoDisponible.isChecked());

        // Si todavia no cargaron las categorias dejamos la que ya tenia
        if (campoCategoria.getSelectedItem() != null) {
            datos.put("categoria", campoCategoria.getSelectedItem().toString());
        } else if (categoriaActual != null) {
            datos.put("categoria", categoriaActual);
        }

        botonActualizar.setEnabled(false);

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

                        botonActualizar.setEnabled(true);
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
