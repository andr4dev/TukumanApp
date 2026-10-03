package com.alexander.tukumanapp;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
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

public class ListaProductosActivity extends Activity {

    private FirebaseFirestore db;

    private ListView listaProductos;
    private TextView textoVacio;

    private ArrayList<Producto> productos;
    private ArrayAdapter<Producto> adaptador;

    private Button botonVolver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_productos);

        db = FirebaseFirestore.getInstance();

        listaProductos = findViewById(R.id.listaProductos);
        textoVacio = findViewById(R.id.textoVacio);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        productos = new ArrayList<>();

        adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                productos);

        listaProductos.setAdapter(adaptador);

        // Al tocar un producto lo mandamos a la pantalla de editar
        listaProductos.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {

                Producto producto = productos.get(posicion);

                Intent intent = new Intent(ListaProductosActivity.this, EditarProductoActivity.class);
                intent.putExtra("id", producto.getId());
                intent.putExtra("nombre", producto.getNombre());
                intent.putExtra("precio", producto.getPrecio());
                startActivity(intent);
            }
        });
    }

    // Se usa onResume para que la lista se actualice cuando volvemos
    // de registrar o de editar un producto
    @Override
    protected void onResume() {
        super.onResume();
        cargarProductos();
    }

    private void cargarProductos() {

        db.collection("productos")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        productos.clear();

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

                            productos.add(producto);
                        }

                        adaptador.notifyDataSetChanged();
                        mostrarMensajeSiEstaVacia();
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

    private void mostrarMensajeSiEstaVacia() {

        if (productos.isEmpty()) {
            textoVacio.setVisibility(View.VISIBLE);
        } else {
            textoVacio.setVisibility(View.GONE);
        }
    }
}
