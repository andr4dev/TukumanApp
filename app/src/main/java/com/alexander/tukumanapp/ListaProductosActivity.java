package com.alexander.tukumanapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Producto;

import java.util.ArrayList;
import java.util.Locale;

public class ListaProductosActivity extends PantallaBase {

    private FirebaseFirestore db;

    private EditText campoBuscar;
    private ListView listaProductos;
    private TextView textoVacio;
    private TextView textoResumen;

    // todos guarda lo que vino de Firestore y productos lo que se ve en pantalla.
    // Asi el buscador filtra sin tener que volver a consultar la base
    private ArrayList<Producto> todos;
    private ArrayList<Producto> productos;
    private ProductoAdapter adaptador;

    private Button botonVolver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_productos);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.administra(), "No tiene permiso para ver los productos")) {
            return;
        }

        campoBuscar = findViewById(R.id.campoBuscar);
        listaProductos = findViewById(R.id.listaProductos);
        textoVacio = findViewById(R.id.textoVacio);
        textoResumen = findViewById(R.id.textoResumen);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        todos = new ArrayList<>();
        productos = new ArrayList<>();

        adaptador = new ProductoAdapter(this, productos);

        listaProductos.setAdapter(adaptador);

        // Filtramos mientras el administrador escribe
        campoBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrar(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Al tocar un producto lo mandamos a la pantalla de editar. El
        // encargado ve la carta para consultarla, pero cambiar precios es
        // cosa del administrador
        listaProductos.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {

                if (!Sesion.esAdmin()) {

                    Toast.makeText(ListaProductosActivity.this,
                            "Solo el administrador puede editar la carta",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                Producto producto = productos.get(posicion);

                Intent intent = new Intent(ListaProductosActivity.this, EditarProductoActivity.class);
                intent.putExtra("id", producto.getId());
                intent.putExtra("nombre", producto.getNombre());
                intent.putExtra("categoria", producto.getCategoria());
                intent.putExtra("precio", producto.getPrecio());
                intent.putExtra("descripcion", producto.getDescripcion());
                intent.putExtra("disponible", producto.isDisponible());
                startActivity(intent);
            }
        });
    }

    // Se usa onResume para que la lista se actualice cuando volvemos
    // de registrar o de editar un producto
    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarProductos();
    }

    private void cargarProductos() {

        db.collection("productos")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        todos.clear();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Producto producto = new Producto();
                            producto.setId(documento.getId());
                            producto.setNombre(documento.getString("nombre"));
                            producto.setCategoria(documento.getString("categoria"));
                            producto.setDescripcion(documento.getString("descripcion"));

                            // El precio puede venir vacio, por eso se revisa
                            Double precio = documento.getDouble("precio");
                            if (precio != null) {
                                producto.setPrecio(precio);
                            }

                            // Los productos guardados antes no tienen este campo,
                            // en ese caso los tomamos como disponibles
                            Boolean disponible = documento.getBoolean("disponible");
                            producto.setDisponible(disponible == null || disponible);

                            todos.add(producto);
                        }

                        // Respetamos lo que el administrador tenga escrito en el buscador
                        filtrar(campoBuscar.getText().toString());
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(ListaProductosActivity.this,
                                "Error al cargar los productos",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void filtrar(String texto) {

        String busqueda = texto.trim().toLowerCase(Locale.getDefault());

        productos.clear();

        for (Producto producto : todos) {

            if (busqueda.isEmpty()) {
                productos.add(producto);
                continue;
            }

            String nombre = producto.getNombre() == null
                    ? "" : producto.getNombre().toLowerCase(Locale.getDefault());

            String categoria = producto.getCategoria() == null
                    ? "" : producto.getCategoria().toLowerCase(Locale.getDefault());

            if (nombre.contains(busqueda) || categoria.contains(busqueda)) {
                productos.add(producto);
            }
        }

        adaptador.notifyDataSetChanged();
        mostrarResumen();
        mostrarMensajeSiEstaVacia();
    }

    // Avisa cuantos productos se estan viendo, porque con el buscador
    // la lista deja de mostrarlos todos
    private void mostrarResumen() {

        if (todos.isEmpty()) {
            textoResumen.setText(Sesion.esAdmin()
                    ? "Toque un producto para editarlo"
                    : "No hay productos registrados");
            return;
        }

        if (productos.size() == todos.size()) {
            textoResumen.setText(todos.size() + " productos en la carta");
        } else {
            textoResumen.setText(productos.size() + " de " + todos.size() + " productos");
        }
    }

    private void mostrarMensajeSiEstaVacia() {

        if (productos.isEmpty()) {

            // El mensaje cambia segun si no hay productos o si la busqueda no encontro nada
            if (todos.isEmpty()) {
                textoVacio.setText("No hay productos registrados");
            } else {
                textoVacio.setText("Ningún producto coincide con la búsqueda");
            }

            textoVacio.setVisibility(View.VISIBLE);

        } else {
            textoVacio.setVisibility(View.GONE);
        }
    }
}
