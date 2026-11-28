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
import android.widget.Spinner;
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
import com.alexander.tukumanapp.model.Comanda;
import com.alexander.tukumanapp.model.DetalleComanda;
import com.alexander.tukumanapp.model.Mesa;
import com.alexander.tukumanapp.model.Producto;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class NuevaComandaActivity extends PantallaBase {

    private FirebaseFirestore db;

    private Spinner mesaSpinner;
    private Spinner productoSpinner;
    private EditText campoCantidad;
    private Button botonAgregar;
    private ListView listaPedido;
    private TextView textoVacio;
    private TextView textoTotal;
    private Button botonEnviar;
    private Button botonVolver;

    private ArrayList<Mesa> mesas;
    private ArrayList<Producto> productos;

    // Lo que se va armando antes de mandarlo a cocina
    private ArrayList<DetalleComanda> pedido;
    private LineaAdapter adaptadorPedido;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nueva_comanda);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.atiendeMesas(), "No tiene permiso para tomar comandas")) {
            return;
        }

        mesaSpinner = findViewById(R.id.mesaSpinner);
        productoSpinner = findViewById(R.id.productoSpinner);
        campoCantidad = findViewById(R.id.campoCantidad);
        botonAgregar = findViewById(R.id.botonAgregar);
        listaPedido = findViewById(R.id.listaPedido);
        textoVacio = findViewById(R.id.textoVacio);
        textoTotal = findViewById(R.id.textoTotal);
        botonEnviar = findViewById(R.id.botonEnviar);
        botonVolver = findViewById(R.id.botonVolver);

        mesas = new ArrayList<>();
        productos = new ArrayList<>();
        pedido = new ArrayList<>();

        adaptadorPedido = new LineaAdapter(this, pedido);
        listaPedido.setAdapter(adaptadorPedido);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        botonAgregar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                agregarAlPedido();
            }
        });

        botonEnviar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmarEnvio();
            }
        });

        // Al tocar una linea se puede quitar del pedido
        listaPedido.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                preguntarSiQuita(posicion);
            }
        });

        cargarMesas();
        cargarProductos();
        actualizarTotal();
    }

    private void cargarMesas() {

        db.collection("mesas")
                .orderBy("numero")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        mesas.clear();
                        ArrayList<String> etiquetas = new ArrayList<>();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Mesa mesa = new Mesa();
                            mesa.setId(documento.getId());
                            mesa.setZona(documento.getString("zona"));

                            Long numero = documento.getLong("numero");
                            if (numero != null) {
                                mesa.setNumero(numero.intValue());
                            }

                            String estado = documento.getString("estado");
                            mesa.setEstado(estado == null ? Mesa.ESTADO_LIBRE : estado);

                            mesas.add(mesa);

                            etiquetas.add("Mesa " + mesa.getNumero()
                                    + "  -  " + mesa.getEstado());
                        }

                        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                                NuevaComandaActivity.this,
                                android.R.layout.simple_spinner_dropdown_item,
                                etiquetas);

                        mesaSpinner.setAdapter(adaptador);

                        if (mesas.isEmpty()) {
                            Toast.makeText(NuevaComandaActivity.this,
                                    "No hay mesas registradas",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(NuevaComandaActivity.this,
                                "Error al cargar las mesas",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // Solo se ofrecen los productos disponibles, para no pedir
    // a cocina algo que esta agotado
    private void cargarProductos() {

        db.collection("productos")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        productos.clear();
                        ArrayList<String> etiquetas = new ArrayList<>();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Boolean disponible = documento.getBoolean("disponible");

                            if (disponible != null && !disponible) {
                                continue;
                            }

                            Producto producto = new Producto();
                            producto.setId(documento.getId());
                            producto.setNombre(documento.getString("nombre"));
                            producto.setCategoria(documento.getString("categoria"));

                            Double precio = documento.getDouble("precio");
                            if (precio != null) {
                                producto.setPrecio(precio);
                            }

                            productos.add(producto);

                            etiquetas.add(producto.getNombre()
                                    + "   " + Dinero.soles(producto.getPrecio()));
                        }

                        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                                NuevaComandaActivity.this,
                                android.R.layout.simple_spinner_dropdown_item,
                                etiquetas);

                        productoSpinner.setAdapter(adaptador);

                        if (productos.isEmpty()) {
                            Toast.makeText(NuevaComandaActivity.this,
                                    "No hay productos disponibles en la carta",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(NuevaComandaActivity.this,
                                "Error al cargar la carta",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void agregarAlPedido() {

        if (productos.isEmpty()) {
            Toast.makeText(this, "No hay productos para agregar", Toast.LENGTH_SHORT).show();
            return;
        }

        int posicion = productoSpinner.getSelectedItemPosition();

        if (posicion < 0 || posicion >= productos.size()) {
            Toast.makeText(this, "Seleccione un producto", Toast.LENGTH_SHORT).show();
            return;
        }

        int cantidad;

        try {
            cantidad = Integer.parseInt(campoCantidad.getText().toString().trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "La cantidad no es válida", Toast.LENGTH_SHORT).show();
            return;
        }

        if (cantidad <= 0) {
            Toast.makeText(this, "La cantidad debe ser mayor a cero", Toast.LENGTH_SHORT).show();
            return;
        }

        Producto producto = productos.get(posicion);

        // Si el producto ya esta en el pedido se suma la cantidad
        // en vez de repetir la linea
        for (DetalleComanda linea : pedido) {

            if (linea.getProductoId().equals(producto.getId())) {

                linea.setCantidad(linea.getCantidad() + cantidad);
                terminarDeAgregar();
                return;
            }
        }

        pedido.add(new DetalleComanda(producto.getId(), producto.getNombre(),
                cantidad, producto.getPrecio()));

        terminarDeAgregar();
    }

    private void terminarDeAgregar() {
        adaptadorPedido.notifyDataSetChanged();
        campoCantidad.setText("1");
        actualizarTotal();
    }

    private void preguntarSiQuita(final int posicion) {

        final DetalleComanda linea = pedido.get(posicion);

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Quitar del pedido");
        dialogo.setMessage("¿Quitar " + linea.getCantidad() + " x " + linea.getNombre() + "?");

        dialogo.setPositiveButton("Quitar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {

                pedido.remove(posicion);
                adaptadorPedido.notifyDataSetChanged();
                actualizarTotal();
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    private double calcularTotal() {

        double total = 0;

        for (DetalleComanda linea : pedido) {
            total = total + linea.getSubtotal();
        }

        return total;
    }

    private void actualizarTotal() {

        textoTotal.setText("Total: " + Dinero.soles(calcularTotal()));

        textoVacio.setVisibility(pedido.isEmpty() ? View.VISIBLE : View.GONE);
        botonEnviar.setEnabled(!pedido.isEmpty());
    }

    private void confirmarEnvio() {

        if (pedido.isEmpty()) {
            Toast.makeText(this, "Agregue productos al pedido", Toast.LENGTH_SHORT).show();
            return;
        }

        if (mesas.isEmpty()) {
            Toast.makeText(this, "No hay mesas registradas", Toast.LENGTH_SHORT).show();
            return;
        }

        final Mesa mesa = mesas.get(mesaSpinner.getSelectedItemPosition());

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Enviar a cocina");
        dialogo.setMessage("Mesa " + mesa.getNumero() + "\n"
                + pedido.size() + " producto(s)\n"
                + "Total: " + Dinero.soles(calcularTotal()));

        dialogo.setPositiveButton("Enviar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                enviarComanda(mesa);
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    // Todo se escribe en un solo lote: la cabecera, sus lineas y la mesa
    // que queda ocupada. Firestore lo aplica entero o no aplica nada.
    //
    // Antes la cabecera se guardaba primero, para tener su id, y las lineas
    // iban en un segundo envio. Si ese segundo envio fallaba -y el aviso al
    // mozo lo decia tal cual- quedaba una comanda sin productos: cocina la
    // veia vacia y la caja la cobraba en cero. El id del documento se puede
    // pedir sin escribir nada, asi que no hacen falta dos pasos
    private void enviarComanda(final Mesa mesa) {

        botonEnviar.setEnabled(false);

        DocumentReference referencia = db.collection("comandas").document();

        Map<String, Object> datos = new HashMap<>();
        datos.put("mesa", mesa.getNumero());
        datos.put("mesaId", mesa.getId());
        datos.put("mozo", Sesion.getNombre());
        datos.put("mozoId", Sesion.getId());
        datos.put("estado", Comanda.ESTADO_ENVIADA);
        datos.put("total", calcularTotal());
        datos.put("cantidadItems", pedido.size());
        datos.put("fecha", new Date());

        WriteBatch lote = db.batch();
        lote.set(referencia, datos);

        for (DetalleComanda linea : pedido) {

            Map<String, Object> datosLinea = new HashMap<>();
            datosLinea.put("comandaId", referencia.getId());
            datosLinea.put("productoId", linea.getProductoId());
            datosLinea.put("nombre", linea.getNombre());
            datosLinea.put("cantidad", linea.getCantidad());
            datosLinea.put("precio", linea.getPrecio());
            datosLinea.put("subtotal", linea.getSubtotal());

            lote.set(db.collection("detalle_comanda").document(), datosLinea);
        }

        // La mesa queda ocupada hasta que se cobre la comanda
        lote.update(db.collection("mesas").document(mesa.getId()),
                "estado", Mesa.ESTADO_OCUPADA);

        lote.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        if (cerrada()) {
                            return;
                        }

                        Toast.makeText(NuevaComandaActivity.this,
                                "Comanda enviada a cocina",
                                Toast.LENGTH_LONG).show();

                        pedido.clear();
                        adaptadorPedido.notifyDataSetChanged();
                        cargarMesas();

                        // Deja el boton apagado mientras el pedido este vacio
                        actualizarTotal();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        if (cerrada()) {
                            return;
                        }

                        Toast.makeText(NuevaComandaActivity.this,
                                "No se pudo enviar la comanda: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();

                        botonEnviar.setEnabled(true);
                    }
                });
    }
}
