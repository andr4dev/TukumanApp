package com.alexander.tukumanapp;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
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
import com.alexander.tukumanapp.model.Insumo;
import com.alexander.tukumanapp.model.Movimiento;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class AlmacenActivity extends PantallaBase {

    private FirebaseFirestore db;

    private EditText campoNombre;
    private EditText campoUnidad;
    private Spinner tipoSpinner;
    private EditText campoMinimo;
    private Button botonAgregar;
    private TextView textoResumen;
    private TextView textoVacio;
    private ListView listaAlmacen;
    private Button botonMovimientos;
    private Button botonVolver;

    private ArrayList<Insumo> insumos;
    private InsumoAdapter adaptador;

    private String[] tipos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_almacen);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.administra(), "No tiene permiso para ver el almacén")) {
            return;
        }

        campoNombre = findViewById(R.id.campoNombre);
        campoUnidad = findViewById(R.id.campoUnidad);
        tipoSpinner = findViewById(R.id.tipoSpinner);
        campoMinimo = findViewById(R.id.campoMinimo);
        botonAgregar = findViewById(R.id.botonAgregar);
        textoResumen = findViewById(R.id.textoResumen);
        textoVacio = findViewById(R.id.textoVacio);
        listaAlmacen = findViewById(R.id.listaAlmacen);
        botonMovimientos = findViewById(R.id.botonMovimientos);
        botonVolver = findViewById(R.id.botonVolver);

        tipos = new String[]{
                Insumo.TIPO_BEBIDA,
                Insumo.TIPO_GASEOSA,
                Insumo.TIPO_INSUMO,
                Insumo.TIPO_DESCARTABLE
        };

        ArrayAdapter<String> adaptadorTipos = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, tipos);

        tipoSpinner.setAdapter(adaptadorTipos);

        insumos = new ArrayList<>();
        adaptador = new InsumoAdapter(this, insumos);
        listaAlmacen.setAdapter(adaptador);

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
                agregarInsumo();
            }
        });

        botonMovimientos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AlmacenActivity.this, MovimientosActivity.class));
            }
        });

        listaAlmacen.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                elegirMovimiento(insumos.get(posicion));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarAlmacen();
    }

    private void cargarAlmacen() {

        db.collection("almacen")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        insumos.clear();

                        int agotados = 0;
                        int porAcabarse = 0;

                        for (QueryDocumentSnapshot documento : resultado) {

                            Insumo insumo = new Insumo();
                            insumo.setId(documento.getId());
                            insumo.setNombre(documento.getString("nombre"));
                            insumo.setTipo(documento.getString("tipo"));
                            insumo.setUnidad(documento.getString("unidad"));

                            Double stock = documento.getDouble("stock");
                            if (stock != null) {
                                insumo.setStock(stock);
                            }

                            Double minimo = documento.getDouble("stockMinimo");
                            if (minimo != null) {
                                insumo.setStockMinimo(minimo);
                            }

                            insumos.add(insumo);

                            if (insumo.estaAgotado()) {
                                agotados++;
                            } else if (insumo.estaPorAgotarse()) {
                                porAcabarse++;
                            }
                        }

                        adaptador.notifyDataSetChanged();

                        if (insumos.isEmpty()) {
                            textoResumen.setText("Toque un artículo para registrar ingreso o salida");
                        } else {
                            textoResumen.setText(insumos.size() + " artículos   ·   "
                                    + agotados + " agotados   ·   "
                                    + porAcabarse + " por acabarse");
                        }

                        textoVacio.setVisibility(insumos.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(AlmacenActivity.this,
                                "Error al cargar el almacén",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void agregarInsumo() {

        String nombre = campoNombre.getText().toString().trim();
        String unidad = campoUnidad.getText().toString().trim();
        String textoMinimo = campoMinimo.getText().toString().trim();

        if (nombre.isEmpty() || unidad.isEmpty()) {
            Toast.makeText(this, "Escriba el nombre y la unidad", Toast.LENGTH_SHORT).show();
            return;
        }

        double minimo = 0;

        if (!textoMinimo.isEmpty()) {
            try {
                minimo = Double.parseDouble(textoMinimo.replace(",", "."));
            } catch (NumberFormatException e) {
                Toast.makeText(this, "El stock mínimo no es válido", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // Dos articulos con el mismo nombre confunden al momento de reponer
        for (Insumo insumo : insumos) {
            if (insumo.getNombre() != null && insumo.getNombre().equalsIgnoreCase(nombre)) {
                Toast.makeText(this, "Ese artículo ya existe", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        botonAgregar.setEnabled(false);

        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("tipo", tipos[tipoSpinner.getSelectedItemPosition()]);
        datos.put("unidad", unidad);
        datos.put("stock", 0.0);
        datos.put("stockMinimo", minimo);

        db.collection("almacen")
                .add(datos)
                .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                    @Override
                    public void onSuccess(DocumentReference referencia) {

                        Toast.makeText(AlmacenActivity.this,
                                "Artículo agregado. Registre su ingreso para cargar el stock.",
                                Toast.LENGTH_LONG).show();

                        campoNombre.setText("");
                        campoUnidad.setText("");
                        campoMinimo.setText("");
                        botonAgregar.setEnabled(true);
                        cargarAlmacen();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(AlmacenActivity.this,
                                "Error al guardar el artículo",
                                Toast.LENGTH_SHORT).show();

                        botonAgregar.setEnabled(true);
                    }
                });
    }

    private void elegirMovimiento(final Insumo insumo) {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle(insumo.getNombre());
        dialogo.setMessage("Stock actual: " + insumo.getStockTexto()
                + "\nMínimo: " + Dinero.numero(insumo.getStockMinimo()));

        dialogo.setPositiveButton("Ingreso", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                pedirCantidad(insumo, Movimiento.TIPO_INGRESO);
            }
        });

        dialogo.setNeutralButton("Salida", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                pedirCantidad(insumo, Movimiento.TIPO_SALIDA);
            }
        });

        dialogo.setNegativeButton("Cerrar", null);
        dialogo.show();
    }

    // El cuadro se arma desde el codigo porque solo necesita dos campos
    private void pedirCantidad(final Insumo insumo, final String tipo) {

        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        caja.setPadding(50, 30, 50, 10);

        final EditText campoCantidad = new EditText(this);
        campoCantidad.setHint("Cantidad en " + insumo.getUnidad());
        campoCantidad.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        caja.addView(campoCantidad);

        final EditText campoMotivo = new EditText(this);
        campoMotivo.setHint(tipo.equals(Movimiento.TIPO_INGRESO)
                ? "Proveedor o motivo" : "Motivo (consumo, merma)");
        caja.addView(campoMotivo);

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle(tipo + " de " + insumo.getNombre());
        dialogo.setView(caja);

        dialogo.setPositiveButton("Registrar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {

                String texto = campoCantidad.getText().toString().trim();

                if (texto.isEmpty()) {
                    Toast.makeText(AlmacenActivity.this,
                            "Escriba la cantidad", Toast.LENGTH_SHORT).show();
                    return;
                }

                double cantidad;

                try {
                    cantidad = Double.parseDouble(texto.replace(",", "."));
                } catch (NumberFormatException e) {
                    Toast.makeText(AlmacenActivity.this,
                            "La cantidad no es válida", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (cantidad <= 0) {
                    Toast.makeText(AlmacenActivity.this,
                            "La cantidad debe ser mayor a cero", Toast.LENGTH_SHORT).show();
                    return;
                }

                // No se puede sacar mas de lo que hay guardado
                if (tipo.equals(Movimiento.TIPO_SALIDA) && cantidad > insumo.getStock()) {

                    Toast.makeText(AlmacenActivity.this,
                            "Solo hay " + insumo.getStockTexto() + " en almacén",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                registrarMovimiento(insumo, tipo, cantidad,
                        campoMotivo.getText().toString().trim());
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    // El stock nuevo y el registro del movimiento se guardan juntos,
    // para que el historial siempre cuadre con lo que hay en almacen
    private void registrarMovimiento(Insumo insumo, String tipo,
                                     double cantidad, String motivo) {

        double stockNuevo = tipo.equals(Movimiento.TIPO_INGRESO)
                ? insumo.getStock() + cantidad
                : insumo.getStock() - cantidad;

        WriteBatch lote = db.batch();

        lote.update(db.collection("almacen").document(insumo.getId()), "stock", stockNuevo);

        Map<String, Object> datos = new HashMap<>();
        datos.put("insumoId", insumo.getId());
        datos.put("nombre", insumo.getNombre());
        datos.put("tipo", tipo);
        datos.put("cantidad", cantidad);
        datos.put("motivo", motivo);
        datos.put("usuario", Sesion.getNombre());
        datos.put("fecha", new Date());

        lote.set(db.collection("movimientos").document(), datos);

        lote.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(AlmacenActivity.this,
                                "Movimiento registrado",
                                Toast.LENGTH_SHORT).show();

                        cargarAlmacen();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(AlmacenActivity.this,
                                "No se pudo registrar: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
