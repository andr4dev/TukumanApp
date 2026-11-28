package com.alexander.tukumanapp;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Comanda;
import com.alexander.tukumanapp.model.DetalleComanda;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TiqueteraActivity extends PantallaBase {

    private FirebaseFirestore db;

    private TextView textoResumen;
    private ListView listaTickets;
    private TextView textoVacio;
    private Button botonActualizar;
    private Button botonVolver;

    private ArrayList<Comanda> comandas;
    private Map<String, List<DetalleComanda>> lineas;
    private TicketAdapter adaptador;

    // Suscripcion abierta con Firestore. Hay que cerrarla al salir
    private ListenerRegistration escucha;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tiquetera);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.trabajaEnCocina(), "No tiene permiso para ver la tiquetera")) {
            return;
        }

        textoResumen = findViewById(R.id.textoResumen);
        listaTickets = findViewById(R.id.listaTickets);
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

        comandas = new ArrayList<>();
        lineas = new HashMap<>();

        adaptador = new TicketAdapter(this, comandas, lineas);
        listaTickets.setAdapter(adaptador);

        // La pantalla se actualiza sola, asi que este boton solo sirve para
        // reintentar cuando la conexion se cayo y el aviso quedo en pantalla
        botonActualizar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                dejarDeEscuchar();
                escucharComandas();
            }
        });

        listaTickets.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                mostrarOpciones(comandas.get(posicion));
            }
        });
    }

    // La suscripcion se abre al entrar y se cierra al salir. Dejarla abierta
    // gastaria datos con la pantalla en segundo plano y acabaria escribiendo
    // sobre vistas que ya no existen
    @Override
    protected void onStart() {
        super.onStart();

        if (cerrada()) {
            return;
        }

        escucharComandas();
    }

    @Override
    protected void onStop() {
        super.onStop();
        dejarDeEscuchar();
    }

    // En la tiquetera solo interesan las comandas que todavia se estan
    // trabajando. Las cobradas y las listas ya no se muestran.
    //
    // El filtro lo hace Firestore, no el telefono: antes se descargaba la
    // coleccion entera y se descartaba casi todo, asi que cada apertura de
    // la pantalla costaba una lectura por comanda de toda la historia del
    // local y se iba poniendo mas lenta cada dia
    private Query comandasEnCocina() {

        return db.collection("comandas")
                .whereIn("estado", Arrays.asList(
                        Comanda.ESTADO_ENVIADA,
                        Comanda.ESTADO_EN_COCINA));
    }

    // Firestore avisa en cuanto un mozo envia una comanda, en lugar de
    // esperar a que alguien pulse Actualizar. Antes la tablet de cocina
    // podia pasar media hora mostrando una lista vieja mientras los
    // pedidos se acumulaban sin que nadie se enterara
    private void escucharComandas() {

        if (escucha != null) {
            return;
        }

        escucha = comandasEnCocina().addSnapshotListener(
                new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(QuerySnapshot resultado,
                                        FirebaseFirestoreException error) {

                        if (cerrada()) {
                            return;
                        }

                        // Quedarse sin cobertura no cae por aqui: Firestore
                        // sigue sirviendo lo ultimo que guardo y reintenta
                        // solo. Un error aqui es de permisos o de la
                        // consulta, y la suscripcion queda muerta
                        if (error != null) {

                            textoResumen.setText("No se pudieron cargar las comandas. "
                                    + "Toque Actualizar para reintentar.");
                            return;
                        }

                        if (resultado == null) {
                            return;
                        }

                        mostrarTickets(resultado);
                    }
                });
    }

    private void dejarDeEscuchar() {

        if (escucha != null) {
            escucha.remove();
            escucha = null;
        }
    }

    private void mostrarTickets(QuerySnapshot resultado) {

        comandas.clear();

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

            comanda.setFecha(documento.getDate("fecha"));

            comandas.add(comanda);
        }

        ordenarPorHora();
        adaptador.notifyDataSetChanged();
        mostrarResumen();
        cargarLineas();
    }

    // Primero las mas antiguas, que son las que llevan mas tiempo esperando.
    // Las que todavia no tienen fecha van al final
    private void ordenarPorHora() {

        Collections.sort(comandas, new Comparator<Comanda>() {
            @Override
            public int compare(Comanda una, Comanda otra) {

                Date unaFecha = una.getFecha();
                Date otraFecha = otra.getFecha();

                if (unaFecha == null && otraFecha == null) {
                    return 0;
                }

                if (unaFecha == null) {
                    return 1;
                }

                if (otraFecha == null) {
                    return -1;
                }

                return unaFecha.compareTo(otraFecha);
            }
        });
    }

    // Se piden solo los productos de las comandas nuevas.
    //
    // Los productos de una comanda se escriben una sola vez, junto con ella,
    // y despues no cambian. Con la pantalla en vivo esto se llama cada vez
    // que cocina toca un ticket, asi que volver a bajarlos todos seria
    // pagar lecturas por algo que ya esta en memoria
    private void cargarLineas() {

        List<String> enPantalla = new ArrayList<>();
        List<String> faltan = new ArrayList<>();

        for (Comanda comanda : comandas) {

            enPantalla.add(comanda.getId());

            if (!lineas.containsKey(comanda.getId())) {
                faltan.add(comanda.getId());
            }
        }

        // Las comandas que ya salieron de cocina no tienen por que seguir
        // ocupando memoria durante todo el turno
        lineas.keySet().retainAll(enPantalla);

        if (faltan.isEmpty()) {
            adaptador.notifyDataSetChanged();
            return;
        }

        DetalleComandas.cargar(db, faltan, new DetalleComandas.Oyente() {
            @Override
            public void listo(Map<String, List<DetalleComanda>> encontradas) {

                if (cerrada()) {
                    return;
                }

                lineas.putAll(encontradas);

                adaptador.notifyDataSetChanged();
            }
        });
    }

    private void mostrarResumen() {

        int enviadas = 0;

        for (Comanda comanda : comandas) {
            if (Comanda.ESTADO_ENVIADA.equals(comanda.getEstado())) {
                enviadas++;
            }
        }

        textoResumen.setText(comandas.size() + " comanda(s) en cocina   ·   "
                + enviadas + " sin empezar");

        textoVacio.setVisibility(comandas.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void mostrarOpciones(final Comanda comanda) {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Mesa " + comanda.getMesa());
        dialogo.setMessage("Estado: " + comanda.getEstado()
                + "\nMozo: " + comanda.getMozo()
                + "\nHora: " + comanda.getHora());

        if (Comanda.ESTADO_ENVIADA.equals(comanda.getEstado())) {

            dialogo.setPositiveButton("Empezar a preparar",
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            cambiarEstado(comanda, Comanda.ESTADO_EN_COCINA);
                        }
                    });

        } else {

            dialogo.setPositiveButton("Marcar lista",
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            cambiarEstado(comanda, Comanda.ESTADO_LISTA);
                        }
                    });
        }

        dialogo.setNegativeButton("Cerrar", null);
        dialogo.show();
    }

    // La lista no se recarga a mano: Firestore aplica el cambio en la copia
    // local antes de llegar al servidor, asi que la suscripcion ya avisa y
    // el ticket se mueve al momento, incluso sin cobertura
    private void cambiarEstado(Comanda comanda, final String estado) {

        db.collection("comandas")
                .document(comanda.getId())
                .update("estado", estado)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        if (cerrada()) {
                            return;
                        }

                        Toast.makeText(TiqueteraActivity.this,
                                "Comanda " + estado,
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        if (cerrada()) {
                            return;
                        }

                        Toast.makeText(TiqueteraActivity.this,
                                "No se pudo cambiar el estado",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
