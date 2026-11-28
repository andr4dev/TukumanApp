package com.alexander.tukumanapp;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Comanda;

import java.util.ArrayList;
import java.util.Date;

public class ComandasActivity extends PantallaBase {

    private FirebaseFirestore db;

    private Spinner campoEstado;
    private TextView textoResumen;
    private ListView listaComandas;
    private TextView textoVacio;
    private Button botonActualizar;
    private Button botonVolver;

    // El administrador solo mira las comandas, no las crea ni las modifica.
    // Las envia el mozo y las trabaja cocina
    private ArrayList<Comanda> todas;
    private ArrayList<Comanda> comandas;
    private ArrayAdapter<Comanda> adaptador;

    private String[] estados;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_comandas);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.administra(), "No tiene permiso para ver las comandas")) {
            return;
        }

        campoEstado = findViewById(R.id.campoEstado);
        textoResumen = findViewById(R.id.textoResumen);
        listaComandas = findViewById(R.id.listaComandas);
        textoVacio = findViewById(R.id.textoVacio);
        botonActualizar = findViewById(R.id.botonActualizar);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        estados = new String[]{
                "Todas",
                Comanda.ESTADO_ENVIADA,
                Comanda.ESTADO_EN_COCINA,
                Comanda.ESTADO_LISTA,
                Comanda.ESTADO_COBRADA
        };

        ArrayAdapter<String> adaptadorEstados = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                estados);

        adaptadorEstados.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        campoEstado.setAdapter(adaptadorEstados);

        todas = new ArrayList<>();
        comandas = new ArrayList<>();

        adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                comandas);

        listaComandas.setAdapter(adaptador);

        campoEstado.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int posicion, long id) {
                filtrar();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        listaComandas.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                mostrarDetalle(comandas.get(posicion));
            }
        });

        botonActualizar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cargarComandas();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarComandas();
    }

    // Se traen las ultimas comandas, de la mas reciente a la mas antigua.
    // Antes se descargaba la coleccion entera cada vez que se abria la
    // pantalla, y en una lista plana nadie mira mas alla de las primeras
    private static final int CUANTAS = 200;

    private void cargarComandas() {

        db.collection("comandas")
                .orderBy("fecha", Query.Direction.DESCENDING)
                .limit(CUANTAS)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        if (cerrada()) {
                            return;
                        }

                        todas.clear();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Comanda comanda = new Comanda();
                            comanda.setId(documento.getId());
                            comanda.setMozo(documento.getString("mozo"));
                            comanda.setEstado(documento.getString("estado"));

                            Long mesa = documento.getLong("mesa");
                            if (mesa != null) {
                                comanda.setMesa(mesa.intValue());
                            }

                            Double total = documento.getDouble("total");
                            if (total != null) {
                                comanda.setTotal(total);
                            }

                            // La fecha la pone el mozo al enviar la comanda
                            Date fecha = documento.getDate("fecha");
                            comanda.setFecha(fecha);

                            todas.add(comanda);
                        }

                        filtrar();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(ComandasActivity.this,
                                "Error al cargar las comandas",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void filtrar() {

        String estado = estados[campoEstado.getSelectedItemPosition()];

        comandas.clear();

        for (Comanda comanda : todas) {

            if (estado.equals("Todas") || estado.equals(comanda.getEstado())) {
                comandas.add(comanda);
            }
        }

        adaptador.notifyDataSetChanged();
        mostrarResumen();
    }

    private void mostrarResumen() {

        double total = 0;

        for (Comanda comanda : comandas) {
            total = total + comanda.getTotal();
        }

        textoResumen.setText(comandas.size() + " comanda(s)   -   Total " + Dinero.soles(total));

        if (comandas.isEmpty()) {

            if (todas.isEmpty()) {
                textoVacio.setText("No hay comandas registradas");
            } else {
                textoVacio.setText("Ninguna comanda en ese estado");
            }

            textoVacio.setVisibility(View.VISIBLE);

        } else {
            textoVacio.setVisibility(View.GONE);
        }
    }

    private void mostrarDetalle(Comanda comanda) {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Mesa " + comanda.getMesa());
        dialogo.setMessage("Mozo: " + comanda.getMozo()
                + "\nEstado: " + comanda.getEstado()
                + "\nTotal: " + Dinero.soles(comanda.getTotal()));

        dialogo.setPositiveButton("Cerrar", null);
        dialogo.show();
    }
}
