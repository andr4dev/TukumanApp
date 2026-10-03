package com.alexander.tukumanapp;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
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

    private ArrayList<Producto> productos;
    private ArrayAdapter<Producto> adaptador;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_productos);

        db = FirebaseFirestore.getInstance();

        listaProductos = findViewById(R.id.listaProductos);

        productos = new ArrayList<>();

        adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                productos);

        listaProductos.setAdapter(adaptador);
    }

    // Se usa onResume para que la lista se actualice cuando volvemos
    // de registrar un producto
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

                            Double precio = documento.getDouble("precio");
                            if (precio != null) {
                                producto.setPrecio(precio);
                            }

                            productos.add(producto);
                        }

                        adaptador.notifyDataSetChanged();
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
}
