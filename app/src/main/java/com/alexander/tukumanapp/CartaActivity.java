package com.alexander.tukumanapp;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Producto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CartaActivity extends PantallaBase {

    private FirebaseFirestore db;

    private TextView textoEstado;
    private TextView textoDetalle;
    private Button botonCargar;
    private Button botonVolver;

    // Los nombres que ya estan en Firestore, para no cargarlos dos veces
    private final ArrayList<String> nombresGuardados = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_carta);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.esAdmin(), "Solo el administrador puede cargar la carta")) {
            return;
        }

        textoEstado = findViewById(R.id.textoEstado);
        textoDetalle = findViewById(R.id.textoDetalle);
        botonCargar = findViewById(R.id.botonCargar);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        botonCargar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                preguntarSiCarga();
            }
        });

        mostrarCarta();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        revisarProductosGuardados();
    }

    // Muestra la carta que trae la aplicacion, agrupada por categoria
    private void mostrarCarta() {

        List<Producto> carta = CartaTukuman.productos();

        StringBuilder detalle = new StringBuilder();

        for (String categoria : CartaTukuman.categorias()) {

            // Con el Locale puesto, porque en turco la i minuscula no sube
            // a I y los nombres de las categorias saldrian mal escritos
            detalle.append("\n")
                    .append(categoria.toUpperCase(Locale.getDefault()))
                    .append("\n");

            for (Producto producto : carta) {

                if (categoria.equals(producto.getCategoria())) {

                    detalle.append("   ")
                            .append(producto.getNombre())
                            .append("   ")
                            .append(Dinero.soles(producto.getPrecio()))
                            .append("\n");
                }
            }
        }

        textoDetalle.setText(detalle.toString().trim());
    }

    private void revisarProductosGuardados() {

        botonCargar.setEnabled(false);

        db.collection("productos")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        nombresGuardados.clear();

                        for (QueryDocumentSnapshot documento : resultado) {

                            String nombre = documento.getString("nombre");
                            if (nombre != null) {
                                nombresGuardados.add(nombre);
                            }
                        }

                        int faltan = contarLosQueFaltan();

                        textoEstado.setText("La carta tiene " + CartaTukuman.productos().size()
                                + " platos.\nEn la base hay " + nombresGuardados.size()
                                + " productos.\nFaltan por cargar: " + faltan);

                        botonCargar.setEnabled(faltan > 0);

                        if (faltan == 0) {
                            botonCargar.setText("LA CARTA YA ESTÁ CARGADA");
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        textoEstado.setText("No se pudo revisar la base de datos");

                        Toast.makeText(CartaActivity.this,
                                "Revise la conexión a internet",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private int contarLosQueFaltan() {

        int faltan = 0;

        for (Producto producto : CartaTukuman.productos()) {
            if (!nombresGuardados.contains(producto.getNombre())) {
                faltan++;
            }
        }

        return faltan;
    }

    private void preguntarSiCarga() {

        final int faltan = contarLosQueFaltan();

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Cargar la carta");
        dialogo.setMessage("Se van a guardar " + faltan + " productos. "
                + "Los que ya existen no se vuelven a cargar.");

        dialogo.setPositiveButton("Cargar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                cargarCategorias();
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    // Primero las categorias, porque los productos tienen que caer
    // en una categoria que exista en el menu
    private void cargarCategorias() {

        botonCargar.setEnabled(false);
        textoEstado.setText("Cargando las categorías...");

        db.collection("categorias")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        ArrayList<String> existentes = new ArrayList<>();

                        for (QueryDocumentSnapshot documento : resultado) {

                            String nombre = documento.getString("nombre");
                            if (nombre != null) {
                                existentes.add(nombre);
                            }
                        }

                        for (String categoria : CartaTukuman.categorias()) {

                            if (!existentes.contains(categoria)) {

                                Map<String, Object> datos = new HashMap<>();
                                datos.put("nombre", categoria);

                                db.collection("categorias").add(datos);
                            }
                        }

                        cargarProductos();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        textoEstado.setText("No se pudieron cargar las categorías");
                        botonCargar.setEnabled(true);
                    }
                });
    }

    // Se usa un batch para que los platos se guarden todos juntos en una
    // sola operacion y no uno por uno
    private void cargarProductos() {

        textoEstado.setText("Cargando los platos...");

        WriteBatch lote = db.batch();

        int cargados = 0;

        for (Producto producto : CartaTukuman.productos()) {

            if (nombresGuardados.contains(producto.getNombre())) {
                continue;
            }

            Map<String, Object> datos = new HashMap<>();
            datos.put("nombre", producto.getNombre());
            datos.put("categoria", producto.getCategoria());
            datos.put("precio", producto.getPrecio());
            datos.put("descripcion", producto.getDescripcion());
            datos.put("disponible", true);

            DocumentReference referencia = db.collection("productos").document();
            lote.set(referencia, datos);

            cargados++;
        }

        final int total = cargados;

        lote.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(CartaActivity.this,
                                "Se cargaron " + total + " platos",
                                Toast.LENGTH_LONG).show();

                        revisarProductosGuardados();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        textoEstado.setText("No se pudo cargar la carta");

                        Toast.makeText(CartaActivity.this,
                                "Error al guardar: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();

                        botonCargar.setEnabled(true);
                    }
                });
    }
}
