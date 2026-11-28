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
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Comanda;
import com.alexander.tukumanapp.model.DetalleComanda;
import com.alexander.tukumanapp.model.Mesa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CajaActivity extends PantallaBase {

    private FirebaseFirestore db;

    private TextView textoResumen;
    private TextView textoVendido;
    private TextView textoDetalleCaja;
    private TextView textoVacio;
    private ListView listaCuentas;
    private Button botonActualizar;
    private Button botonVolver;

    // Las comandas que todavia no se cobran
    private ArrayList<Comanda> cuentas;
    private Map<String, List<DetalleComanda>> lineas;
    private TicketAdapter adaptador;

    // Suscripcion abierta con Firestore. Hay que cerrarla al salir
    private ListenerRegistration escucha;

    // Si la venta del dia ya se calculo en esta visita a la pantalla
    private boolean ventaContada;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_caja);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.manejaCaja(), "No tiene permiso para cobrar")) {
            return;
        }

        textoResumen = findViewById(R.id.textoResumen);
        textoVendido = findViewById(R.id.textoVendido);
        textoDetalleCaja = findViewById(R.id.textoDetalleCaja);
        textoVacio = findViewById(R.id.textoVacio);
        listaCuentas = findViewById(R.id.listaCuentas);
        botonActualizar = findViewById(R.id.botonActualizar);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        cuentas = new ArrayList<>();
        lineas = new HashMap<>();

        adaptador = new TicketAdapter(this, cuentas, lineas);
        listaCuentas.setAdapter(adaptador);

        // Las cuentas llegan solas; el boton queda para reintentar si se
        // cayo la conexion
        botonActualizar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                dejarDeEscuchar();
                escucharCuentas();
            }
        });

        listaCuentas.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                confirmarCobro(cuentas.get(posicion));
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (cerrada()) {
            return;
        }

        escucharCuentas();
    }

    @Override
    protected void onStop() {
        super.onStop();
        dejarDeEscuchar();
    }

    // La pantalla necesita dos cosas distintas y antes sacaba las dos
    // leyendo la coleccion completa de comandas: las cuentas abiertas y la
    // venta del dia. Ahora son dos consultas filtradas, que no se vuelven
    // mas lentas ni mas caras a medida que el local acumula historia
    private Query cuentasAbiertas() {

        return db.collection("comandas")
                .whereIn("estado", Arrays.asList(
                        Comanda.ESTADO_ENVIADA,
                        Comanda.ESTADO_EN_COCINA,
                        Comanda.ESTADO_LISTA));
    }

    // En vivo, para que el encargado vea la cuenta en cuanto el mozo manda
    // el pedido y para que dos cajas no se peleen por cobrar lo mismo: al
    // cobrar una, desaparece de la pantalla de la otra
    private void escucharCuentas() {

        if (escucha != null) {
            return;
        }

        escucha = cuentasAbiertas().addSnapshotListener(
                new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(QuerySnapshot resultado,
                                        FirebaseFirestoreException error) {

                        if (cerrada()) {
                            return;
                        }

                        // Sin cobertura no se llega aqui: Firestore sirve de
                        // su copia local y reintenta solo. Un error aqui es
                        // de permisos o de la consulta
                        if (error != null) {

                            textoResumen.setText("No se pudieron cargar las cuentas. "
                                    + "Toque Actualizar para reintentar.");
                            return;
                        }

                        if (resultado == null) {
                            return;
                        }

                        mostrarCuentas(resultado);
                    }
                });
    }

    private void dejarDeEscuchar() {

        if (escucha != null) {
            escucha.remove();
            escucha = null;
        }

        // Al volver a entrar se recalcula, que es lo que corresponde si la
        // pantalla estuvo cerrada o si entretanto cambio el dia
        ventaContada = false;
    }

    private void mostrarCuentas(QuerySnapshot resultado) {

        cuentas.clear();

        double porCobrar = 0;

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
            comanda.setMesaId(documento.getString("mesaId"));

            cuentas.add(comanda);
            porCobrar = porCobrar + comanda.getTotal();
        }

        adaptador.notifyDataSetChanged();

        textoResumen.setText(cuentas.size() + " cuenta(s) por cobrar   ·   "
                + Dinero.soles(porCobrar));

        textoVacio.setVisibility(cuentas.isEmpty() ? View.VISIBLE : View.GONE);

        cargarLineas();

        // Una cuenta cobrada sale de esta consulta, aqui o en otra tablet,
        // asi que su desaparicion es el momento exacto en que cambio la
        // venta del dia. No hace falta una segunda suscripcion.
        //
        // Se mira que haya salido alguna y no se recalcula siempre, porque
        // esta consulta tambien avisa cuando cocina mueve un ticket de
        // ENVIADA a EN COCINA, y eso no toca la venta del dia
        if (!ventaContada || salioAlguna(resultado)) {

            ventaContada = true;
            cargarVentaDelDia();
        }
    }

    private boolean salioAlguna(QuerySnapshot resultado) {

        for (DocumentChange cambio : resultado.getDocumentChanges()) {

            if (cambio.getType() == DocumentChange.Type.REMOVED) {
                return true;
            }
        }

        return false;
    }

    // Solo las comandas cobradas llevan fechaCobro, asi que pedir las de
    // hoy en adelante ya deja fuera a las que siguen abiertas
    private void cargarVentaDelDia() {

        db.collection("comandas")
                .whereGreaterThanOrEqualTo("fechaCobro", inicioDeHoy())
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        if (cerrada()) {
                            return;
                        }

                        double vendidoHoy = 0;
                        int cobradasHoy = 0;

                        for (QueryDocumentSnapshot documento : resultado) {

                            Double total = documento.getDouble("total");

                            vendidoHoy = vendidoHoy + (total == null ? 0 : total);
                            cobradasHoy++;
                        }

                        textoVendido.setText(Dinero.soles(vendidoHoy));
                        textoDetalleCaja.setText(cobradasHoy + " comanda(s) cobradas hoy");
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        if (cerrada()) {
                            return;
                        }

                        textoDetalleCaja.setText("No se pudo calcular la venta del día");
                    }
                });
    }

    private Date inicioDeHoy() {

        Calendar hoy = Calendar.getInstance();
        hoy.set(Calendar.HOUR_OF_DAY, 0);
        hoy.set(Calendar.MINUTE, 0);
        hoy.set(Calendar.SECOND, 0);
        hoy.set(Calendar.MILLISECOND, 0);

        return hoy.getTime();
    }

    // Se piden solo los productos de las cuentas nuevas. Los de una comanda
    // ya cargada no cambian, y con la pantalla en vivo esto se llama cada
    // vez que cocina mueve un ticket
    private void cargarLineas() {

        List<String> enPantalla = new ArrayList<>();
        List<String> faltan = new ArrayList<>();

        for (Comanda cuenta : cuentas) {

            enPantalla.add(cuenta.getId());

            if (!lineas.containsKey(cuenta.getId())) {
                faltan.add(cuenta.getId());
            }
        }

        // Las cuentas ya cobradas no siguen ocupando memoria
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

    private void confirmarCobro(final Comanda comanda) {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Cobrar mesa " + comanda.getMesa());
        dialogo.setMessage("Estado: " + comanda.getEstado()
                + "\nMozo: " + comanda.getMozo()
                + "\n\nTotal a cobrar: " + Dinero.soles(comanda.getTotal()));

        dialogo.setPositiveButton("Cobrar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                cobrar(comanda);
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    // Al cobrar se cierra la comanda y la mesa vuelve a quedar libre.
    //
    // Las comandas nuevas guardan el documento de su mesa, asi que se libera
    // esa y no "la que tenga ese numero": si por un descuido hay dos mesas
    // con el mismo numero, antes se liberaban las dos
    private void cobrar(final Comanda comanda) {

        if (comanda.getMesaId() != null && !comanda.getMesaId().isEmpty()) {
            cerrarCuenta(comanda, db.collection("mesas").document(comanda.getMesaId()));
            return;
        }

        // Las comandas de antes solo guardaban el numero de la mesa
        db.collection("mesas")
                .whereEqualTo("numero", comanda.getMesa())
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        if (cerrada()) {
                            return;
                        }

                        DocumentReference mesa = resultado.isEmpty()
                                ? null : resultado.getDocuments().get(0).getReference();

                        cerrarCuenta(comanda, mesa);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        if (cerrada()) {
                            return;
                        }

                        Toast.makeText(CajaActivity.this,
                                "No se pudo buscar la mesa",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void cerrarCuenta(final Comanda comanda, DocumentReference mesa) {

        WriteBatch lote = db.batch();

        Map<String, Object> cambios = new HashMap<>();
        cambios.put("estado", Comanda.ESTADO_COBRADA);
        cambios.put("fechaCobro", new Date());
        cambios.put("cobradoPor", Sesion.getNombre());
        cambios.put("cobradoPorId", Sesion.getId());

        lote.update(db.collection("comandas").document(comanda.getId()), cambios);

        if (mesa != null) {
            lote.update(mesa, "estado", Mesa.ESTADO_LIBRE);
        }

        lote.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void r) {

                        if (cerrada()) {
                            return;
                        }

                        // No se recarga la lista: la cuenta cobrada sale de
                        // la consulta y la suscripcion la quita sola
                        Toast.makeText(CajaActivity.this,
                                "Mesa " + comanda.getMesa() + " cobrada",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        if (cerrada()) {
                            return;
                        }

                        Toast.makeText(CajaActivity.this,
                                "No se pudo cobrar: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
