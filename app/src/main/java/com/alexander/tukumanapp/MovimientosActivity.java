package com.alexander.tukumanapp;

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
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Movimiento;

import java.util.ArrayList;
import java.util.Date;

public class MovimientosActivity extends PantallaBase {

    private FirebaseFirestore db;

    private TextView textoResumen;
    private Spinner filtroSpinner;
    private TextView textoVacio;
    private ListView listaMovimientos;
    private Button botonVolver;

    private ArrayList<Movimiento> todos;
    private ArrayList<Movimiento> movimientos;
    private MovimientoAdapter adaptador;

    private String[] filtros;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movimientos);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.administra(), "No tiene permiso para ver los movimientos")) {
            return;
        }

        textoResumen = findViewById(R.id.textoResumen);
        filtroSpinner = findViewById(R.id.filtroSpinner);
        textoVacio = findViewById(R.id.textoVacio);
        listaMovimientos = findViewById(R.id.listaMovimientos);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        filtros = new String[]{"Todos", Movimiento.TIPO_INGRESO, Movimiento.TIPO_SALIDA};

        filtroSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, filtros));

        todos = new ArrayList<>();
        movimientos = new ArrayList<>();

        adaptador = new MovimientoAdapter(this, movimientos);
        listaMovimientos.setAdapter(adaptador);

        filtroSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int posicion, long id) {
                filtrar();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarMovimientos();
    }

    private void cargarMovimientos() {

        db.collection("movimientos")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        todos.clear();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Movimiento movimiento = new Movimiento();
                            movimiento.setId(documento.getId());
                            movimiento.setInsumoId(documento.getString("insumoId"));
                            movimiento.setNombre(documento.getString("nombre"));
                            movimiento.setTipo(documento.getString("tipo"));
                            movimiento.setMotivo(documento.getString("motivo"));
                            movimiento.setUsuario(documento.getString("usuario"));
                            movimiento.setFecha(documento.getDate("fecha"));

                            Double cantidad = documento.getDouble("cantidad");
                            if (cantidad != null) {
                                movimiento.setCantidad(cantidad);
                            }

                            todos.add(movimiento);
                        }

                        ordenarDelMasNuevoAlMasViejo();
                        filtrar();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(MovimientosActivity.this,
                                "Error al cargar los movimientos",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void ordenarDelMasNuevoAlMasViejo() {

        for (int i = 0; i < todos.size(); i++) {
            for (int j = i + 1; j < todos.size(); j++) {

                Date una = todos.get(i).getFecha();
                Date otra = todos.get(j).getFecha();

                if (una != null && otra != null && una.before(otra)) {

                    Movimiento auxiliar = todos.get(i);
                    todos.set(i, todos.get(j));
                    todos.set(j, auxiliar);
                }
            }
        }
    }

    private void filtrar() {

        String filtro = filtros[filtroSpinner.getSelectedItemPosition()];

        movimientos.clear();

        int ingresos = 0;
        int salidas = 0;

        for (Movimiento movimiento : todos) {

            if (movimiento.esIngreso()) {
                ingresos++;
            } else {
                salidas++;
            }

            if (filtro.equals("Todos") || filtro.equals(movimiento.getTipo())) {
                movimientos.add(movimiento);
            }
        }

        adaptador.notifyDataSetChanged();

        textoResumen.setText(ingresos + " ingresos   ·   " + salidas + " salidas");
        textoVacio.setVisibility(movimientos.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
