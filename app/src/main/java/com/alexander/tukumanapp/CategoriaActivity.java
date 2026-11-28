package com.alexander.tukumanapp;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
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

public class CategoriaActivity extends PantallaBase {

    private FirebaseFirestore db;

    private EditText campoNombre;
    private Button botonAgregar;
    private ListView listaCategorias;
    private TextView textoVacio;
    private Button botonVolver;

    private ArrayList<Categoria> categorias;
    private ArrayAdapter<Categoria> adaptador;

    // Para sembrar las categorias de strings.xml una sola vez
    private boolean yaSembramos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categoria);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.esAdmin(), "Solo el administrador puede ver las categorías")) {
            return;
        }

        campoNombre = findViewById(R.id.campoNombre);
        botonAgregar = findViewById(R.id.botonAgregar);
        listaCategorias = findViewById(R.id.listaCategorias);
        textoVacio = findViewById(R.id.textoVacio);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        categorias = new ArrayList<>();

        adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                categorias);

        listaCategorias.setAdapter(adaptador);

        botonAgregar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                agregarCategoria();
            }
        });

        // Al tocar una categoria preguntamos si la quiere eliminar
        listaCategorias.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                preguntarSiElimina(categorias.get(posicion));
            }
        });
    }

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

                        adaptador.notifyDataSetChanged();
                        mostrarMensajeSiEstaVacia();

                        // La primera vez pasamos a Firestore las categorias
                        // que antes estaban fijas en strings.xml
                        if (categorias.isEmpty() && !yaSembramos) {
                            yaSembramos = true;
                            sembrarCategoriasIniciales();
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(CategoriaActivity.this,
                                "Error al cargar las categorías",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void sembrarCategoriasIniciales() {

        String[] iniciales = getResources().getStringArray(R.array.categorias);

        for (String nombre : iniciales) {

            Map<String, Object> datos = new HashMap<>();
            datos.put("nombre", nombre);

            db.collection("categorias").add(datos);
        }

        Toast.makeText(this, "Se cargaron las categorías del menú", Toast.LENGTH_SHORT).show();

        // Volvemos a consultar para mostrar las que se acaban de crear
        listaCategorias.postDelayed(new Runnable() {
            @Override
            public void run() {
                cargarCategorias();
            }
        }, 1200);
    }

    private void agregarCategoria() {

        final String nombre = campoNombre.getText().toString().trim();

        if (nombre.isEmpty()) {
            Toast.makeText(this, "Escriba el nombre de la categoría", Toast.LENGTH_SHORT).show();
            return;
        }

        // Revisamos en la lista que ya tenemos para no repetir categorias
        for (Categoria categoria : categorias) {
            if (categoria.getNombre() != null
                    && categoria.getNombre().equalsIgnoreCase(nombre)) {

                Toast.makeText(this, "Esa categoría ya existe", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        botonAgregar.setEnabled(false);

        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);

        db.collection("categorias")
                .add(datos)
                .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                    @Override
                    public void onSuccess(DocumentReference documentReference) {

                        Toast.makeText(CategoriaActivity.this,
                                "Categoría agregada",
                                Toast.LENGTH_SHORT).show();

                        campoNombre.setText("");
                        botonAgregar.setEnabled(true);
                        cargarCategorias();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(CategoriaActivity.this,
                                "Error al guardar la categoría",
                                Toast.LENGTH_SHORT).show();

                        botonAgregar.setEnabled(true);
                    }
                });
    }

    private void preguntarSiElimina(final Categoria categoria) {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Eliminar categoría");
        dialogo.setMessage("¿Seguro que desea eliminar " + categoria.getNombre() + "?");

        dialogo.setPositiveButton("Si", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                revisarSiTieneProductos(categoria);
            }
        });

        dialogo.setNegativeButton("No", null);
        dialogo.show();
    }

    // Si la categoria tiene productos no la borramos, porque esos productos
    // quedarian en el menu con una categoria que ya no existe
    private void revisarSiTieneProductos(final Categoria categoria) {

        db.collection("productos")
                .whereEqualTo("categoria", categoria.getNombre())
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        if (!resultado.isEmpty()) {

                            Toast.makeText(CategoriaActivity.this,
                                    "No se puede eliminar, hay " + resultado.size()
                                            + " producto(s) en esa categoría",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }

                        eliminarCategoria(categoria);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(CategoriaActivity.this,
                                "Error al revisar los productos",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void eliminarCategoria(Categoria categoria) {

        db.collection("categorias")
                .document(categoria.getId())
                .delete()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(CategoriaActivity.this,
                                "Categoría eliminada",
                                Toast.LENGTH_SHORT).show();

                        cargarCategorias();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(CategoriaActivity.this,
                                "Error al eliminar",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void mostrarMensajeSiEstaVacia() {

        if (categorias.isEmpty()) {
            textoVacio.setVisibility(View.VISIBLE);
        } else {
            textoVacio.setVisibility(View.GONE);
        }
    }
}
