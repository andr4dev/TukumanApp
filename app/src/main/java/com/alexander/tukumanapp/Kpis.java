package com.alexander.tukumanapp;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import com.alexander.tukumanapp.model.Comanda;
import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Mesa;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;

// Los cuatro indicadores del inicio, los mismos del dashboard de la version
// web: ventas de hoy, por cobrar, mesas ocupadas y comandas en cocina.
//
// Igual que la tiquetera y la caja, cada consulta la filtra Firestore: las
// comandas abiertas por estado y las de hoy por la hora del cobro. Bajar la
// coleccion entera costaria una lectura por cada comanda de la historia
// del local. Ninguna de las dos necesita un indice compuesto
class Kpis {

    private final TextView ventasValor;
    private final TextView ventasPie;
    private final TextView cobrarValor;
    private final TextView cobrarPie;
    private final TextView mesasValor;
    private final TextView mesasPie;
    private final TextView cocinaValor;
    private final TextView cocinaPie;

    private final View fila;
    private final View filaDinero;

    private ListenerRegistration suscripcionMesas;
    private ListenerRegistration suscripcionAbiertas;
    private ListenerRegistration suscripcionCobradas;

    Kpis(Activity pantalla) {

        fila = pantalla.findViewById(R.id.filaKpis);
        filaDinero = pantalla.findViewById(R.id.filaDinero);

        ventasValor = pantalla.findViewById(R.id.kpiVentasValor);
        ventasPie = pantalla.findViewById(R.id.kpiVentasPie);
        cobrarValor = pantalla.findViewById(R.id.kpiCobrarValor);
        cobrarPie = pantalla.findViewById(R.id.kpiCobrarPie);
        mesasValor = pantalla.findViewById(R.id.kpiMesasValor);
        mesasPie = pantalla.findViewById(R.id.kpiMesasPie);
        cocinaValor = pantalla.findViewById(R.id.kpiCocinaValor);
        cocinaPie = pantalla.findViewById(R.id.kpiCocinaPie);
    }

    // Como en la web, el dinero solo lo ven quienes manejan la caja
    void mostrar(boolean puede) {
        fila.setVisibility(puede ? View.VISIBLE : View.GONE);
        filaDinero.setVisibility(puede && Sesion.manejaCaja() ? View.VISIBLE : View.GONE);
    }

    void escuchar() {

        FirebaseFirestore base = FirebaseFirestore.getInstance();

        suscripcionMesas = base.collection("mesas").addSnapshotListener(
                new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(QuerySnapshot lote, FirebaseFirestoreException falla) {
                        if (falla != null || lote == null) {
                            sinDato(mesasValor, mesasPie);
                            return;
                        }
                        contarMesas(lote);
                    }
                });

        suscripcionAbiertas = base.collection("comandas")
                .whereIn("estado", Arrays.asList(
                        Comanda.ESTADO_ENVIADA,
                        Comanda.ESTADO_EN_COCINA,
                        Comanda.ESTADO_LISTA))
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(QuerySnapshot lote, FirebaseFirestoreException falla) {
                        if (falla != null || lote == null) {
                            sinDato(cocinaValor, cocinaPie);
                            sinDato(cobrarValor, cobrarPie);
                            return;
                        }
                        contarAbiertas(lote);
                    }
                });

        if (!Sesion.manejaCaja()) {
            return;
        }

        // Solo las cobradas tienen fechaCobro, asi que el filtro por fecha
        // ya deja fuera a las abiertas
        suscripcionCobradas = base.collection("comandas")
                .whereGreaterThanOrEqualTo("fechaCobro", inicioDeHoy())
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(QuerySnapshot lote, FirebaseFirestoreException falla) {
                        if (falla != null || lote == null) {
                            sinDato(ventasValor, ventasPie);
                            return;
                        }
                        contarVentas(lote);
                    }
                });
    }

    private void contarMesas(QuerySnapshot lote) {

        int total = 0;
        int ocupadas = 0;

        for (DocumentSnapshot documento : lote.getDocuments()) {
            total++;
            if (Mesa.ESTADO_OCUPADA.equals(documento.getString("estado"))) {
                ocupadas++;
            }
        }

        mesasValor.setText(ocupadas + "/" + total);
        mesasPie.setText(total == 0 ? "sin mesas" : (total - ocupadas) + " libres");
    }

    private void contarAbiertas(QuerySnapshot lote) {

        int porEmpezar = 0;
        int preparando = 0;
        int listas = 0;
        double porCobrar = 0;

        for (DocumentSnapshot documento : lote.getDocuments()) {

            String estado = documento.getString("estado");

            if (Comanda.ESTADO_ENVIADA.equals(estado)) {
                porEmpezar++;
            } else if (Comanda.ESTADO_EN_COCINA.equals(estado)) {
                preparando++;
            } else {
                listas++;
            }

            Double total = documento.getDouble("total");
            if (total != null) {
                porCobrar += total;
            }
        }

        int abiertas = porEmpezar + preparando + listas;

        cocinaValor.setText(String.valueOf(porEmpezar + preparando));
        cocinaPie.setText(porEmpezar + " por empezar · "
                + (listas == 1 ? "1 lista" : listas + " listas"));

        cobrarValor.setText(Dinero.soles(porCobrar));
        cobrarPie.setText(abiertas == 1 ? "1 cuenta abierta" : abiertas + " cuentas abiertas");
    }

    private void contarVentas(QuerySnapshot lote) {

        int cobradas = 0;
        double vendido = 0;

        for (DocumentSnapshot documento : lote.getDocuments()) {

            cobradas++;

            Double total = documento.getDouble("total");
            if (total != null) {
                vendido += total;
            }
        }

        ventasValor.setText(Dinero.soles(vendido));

        if (cobradas == 0) {
            ventasPie.setText("0 cobradas");
        } else {
            ventasPie.setText((cobradas == 1 ? "1 cobrada" : cobradas + " cobradas")
                    + " · prom. " + Dinero.soles(vendido / cobradas));
        }
    }

    private static Date inicioDeHoy() {

        Calendar hoy = Calendar.getInstance();
        hoy.set(Calendar.HOUR_OF_DAY, 0);
        hoy.set(Calendar.MINUTE, 0);
        hoy.set(Calendar.SECOND, 0);
        hoy.set(Calendar.MILLISECOND, 0);

        return hoy.getTime();
    }

    // Si la consulta falla el indicador se queda en guion. Mostrar un cero
    // seria peor: haria creer que no hay mesas ocupadas ni ventas
    private void sinDato(TextView valor, TextView pie) {
        valor.setText("--");
        pie.setText("sin conexion");
    }

    void soltar() {

        if (suscripcionMesas != null) {
            suscripcionMesas.remove();
            suscripcionMesas = null;
        }

        if (suscripcionAbiertas != null) {
            suscripcionAbiertas.remove();
            suscripcionAbiertas = null;
        }

        if (suscripcionCobradas != null) {
            suscripcionCobradas.remove();
            suscripcionCobradas = null;
        }
    }
}
