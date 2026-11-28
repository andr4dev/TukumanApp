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

import com.alexander.tukumanapp.model.Mesa;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class MesasActivity extends PantallaBase {

    private FirebaseFirestore db;

    private EditText campoNumero;
    private EditText campoCapacidad;
    private EditText campoZona;
    private Button botonAgregar;
    private ListView listaMesas;
    private TextView textoVacio;
    private Button botonVolver;

    private ArrayList<Mesa> mesas;
    private ArrayAdapter<Mesa> adaptador;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mesas);

        db = FirebaseFirestore.getInstance();

        // Las mesas las numera el encargado, no cualquiera que atienda
        if (!exigir(Sesion.administra(), "No tiene permiso para administrar las mesas")) {
            return;
        }

        campoNumero = findViewById(R.id.campoNumero);
        campoCapacidad = findViewById(R.id.campoCapacidad);
        campoZona = findViewById(R.id.campoZona);
        botonAgregar = findViewById(R.id.botonAgregar);
        listaMesas = findViewById(R.id.listaMesas);
        textoVacio = findViewById(R.id.textoVacio);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        mesas = new ArrayList<>();

        adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                mesas);

        listaMesas.setAdapter(adaptador);

        botonAgregar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                agregarMesa();
            }
        });

        listaMesas.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                mostrarOpciones(mesas.get(posicion));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarMesas();
    }

    private void cargarMesas() {

        db.collection("mesas")
                .orderBy("numero")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        mesas.clear();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Mesa mesa = new Mesa();
                            mesa.setId(documento.getId());
                            mesa.setZona(documento.getString("zona"));

                            Long numero = documento.getLong("numero");
                            if (numero != null) {
                                mesa.setNumero(numero.intValue());
                            }

                            Long capacidad = documento.getLong("capacidad");
                            if (capacidad != null) {
                                mesa.setCapacidad(capacidad.intValue());
                            }

                            String estado = documento.getString("estado");
                            mesa.setEstado(estado == null ? Mesa.ESTADO_LIBRE : estado);

                            mesas.add(mesa);
                        }

                        adaptador.notifyDataSetChanged();
                        mostrarMensajeSiEstaVacia();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(MesasActivity.this,
                                "Error al cargar las mesas",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void agregarMesa() {

        String textoNumero = campoNumero.getText().toString().trim();
        String textoCapacidad = campoCapacidad.getText().toString().trim();
        String zona = campoZona.getText().toString().trim();

        if (textoNumero.isEmpty() || textoCapacidad.isEmpty() || zona.isEmpty()) {
            Toast.makeText(this, "Complete los datos de la mesa", Toast.LENGTH_SHORT).show();
            return;
        }

        int numero;
        int capacidad;

        try {
            numero = Integer.parseInt(textoNumero);
            capacidad = Integer.parseInt(textoCapacidad);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "El número y la capacidad deben ser números",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (numero <= 0 || capacidad <= 0) {
            Toast.makeText(this, "El número y la capacidad deben ser mayores a cero",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Dos mesas con el mismo numero confundirian a las meseras
        for (Mesa mesa : mesas) {
            if (mesa.getNumero() == numero) {
                Toast.makeText(this, "Ya existe la mesa " + numero, Toast.LENGTH_SHORT).show();
                return;
            }
        }

        botonAgregar.setEnabled(false);

        Map<String, Object> datos = new HashMap<>();
        datos.put("numero", numero);
        datos.put("capacidad", capacidad);
        datos.put("zona", zona);
        datos.put("estado", Mesa.ESTADO_LIBRE);

        db.collection("mesas")
                .add(datos)
                .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                    @Override
                    public void onSuccess(DocumentReference documentReference) {

                        Toast.makeText(MesasActivity.this,
                                "Mesa agregada",
                                Toast.LENGTH_SHORT).show();

                        limpiarCampos();
                        botonAgregar.setEnabled(true);
                        cargarMesas();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(MesasActivity.this,
                                "Error al guardar la mesa",
                                Toast.LENGTH_SHORT).show();

                        botonAgregar.setEnabled(true);
                    }
                });
    }

    private void mostrarOpciones(final Mesa mesa) {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Mesa " + mesa.getNumero());
        dialogo.setMessage(mesa.getCapacidad() + " personas  -  " + mesa.getZona()
                + "\nEstado: " + mesa.getEstado());

        // La mesa se ocupa sola cuando la mesera abre una comanda, pero el
        // administrador puede liberarla si quedo ocupada por equivocacion
        if (Mesa.ESTADO_OCUPADA.equals(mesa.getEstado())) {

            dialogo.setPositiveButton("Liberar mesa", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    cambiarEstado(mesa, Mesa.ESTADO_LIBRE);
                }
            });

        } else {

            dialogo.setPositiveButton("Marcar ocupada", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    cambiarEstado(mesa, Mesa.ESTADO_OCUPADA);
                }
            });
        }

        dialogo.setNeutralButton("Eliminar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                preguntarSiElimina(mesa);
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    private void cambiarEstado(Mesa mesa, final String estado) {

        db.collection("mesas")
                .document(mesa.getId())
                .update("estado", estado)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(MesasActivity.this,
                                "La mesa quedó " + estado,
                                Toast.LENGTH_SHORT).show();

                        cargarMesas();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(MesasActivity.this,
                                "Error al cambiar el estado",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void preguntarSiElimina(final Mesa mesa) {

        // No dejamos borrar una mesa ocupada porque tendria una comanda abierta
        if (Mesa.ESTADO_OCUPADA.equals(mesa.getEstado())) {

            Toast.makeText(this,
                    "No se puede eliminar una mesa ocupada",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Eliminar mesa");
        dialogo.setMessage("¿Seguro que desea eliminar la mesa " + mesa.getNumero() + "?");

        dialogo.setPositiveButton("Si", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                eliminarMesa(mesa);
            }
        });

        dialogo.setNegativeButton("No", null);
        dialogo.show();
    }

    private void eliminarMesa(Mesa mesa) {

        db.collection("mesas")
                .document(mesa.getId())
                .delete()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(MesasActivity.this,
                                "Mesa eliminada",
                                Toast.LENGTH_SHORT).show();

                        cargarMesas();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(MesasActivity.this,
                                "Error al eliminar",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void limpiarCampos() {
        campoNumero.setText("");
        campoCapacidad.setText("");
        campoZona.setText("");
    }

    private void mostrarMensajeSiEstaVacia() {

        if (mesas.isEmpty()) {
            textoVacio.setVisibility(View.VISIBLE);
        } else {
            textoVacio.setVisibility(View.GONE);
        }
    }
}
