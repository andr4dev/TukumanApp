package com.alexander.tukumanapp;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.DetalleComanda;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Trae los productos de un grupo de comandas y los deja agrupados por
// comanda, listos para el TicketAdapter.
//
// La tiquetera y la caja hacian esto por separado, y las dos se bajaban la
// coleccion detalle_comanda completa para quedarse con unas pocas lineas
public final class DetalleComandas {

    // Firestore no acepta mas de 30 valores en un whereIn, asi que las
    // comandas se piden por tandas
    private static final int POR_TANDA = 30;

    public interface Oyente {
        void listo(Map<String, List<DetalleComanda>> lineas);
    }

    private DetalleComandas() {
    }

    public static void cargar(FirebaseFirestore db, List<String> comandaIds,
                              final Oyente oyente) {

        final Map<String, List<DetalleComanda>> lineas = new HashMap<>();

        if (comandaIds.isEmpty()) {
            oyente.listo(lineas);
            return;
        }

        List<List<String>> tandas = new ArrayList<>();

        for (int i = 0; i < comandaIds.size(); i = i + POR_TANDA) {
            tandas.add(comandaIds.subList(i,
                    Math.min(i + POR_TANDA, comandaIds.size())));
        }

        // Se avisa cuando contesta la ultima tanda. Firebase llama a estos
        // listeners en el hilo principal, de uno en uno, asi que la cuenta
        // no necesita sincronizacion
        final int[] pendientes = {tandas.size()};

        for (List<String> tanda : tandas) {

            db.collection("detalle_comanda")
                    .whereIn("comandaId", tanda)
                    .get()
                    .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                        @Override
                        public void onComplete(Task<QuerySnapshot> resultado) {

                            if (resultado.isSuccessful() && resultado.getResult() != null) {

                                for (QueryDocumentSnapshot documento : resultado.getResult()) {
                                    agregar(lineas, documento);
                                }
                            }

                            pendientes[0] = pendientes[0] - 1;

                            if (pendientes[0] == 0) {
                                oyente.listo(lineas);
                            }
                        }
                    });
        }
    }

    private static void agregar(Map<String, List<DetalleComanda>> lineas,
                                QueryDocumentSnapshot documento) {

        String comandaId = documento.getString("comandaId");

        if (comandaId == null) {
            return;
        }

        DetalleComanda linea = new DetalleComanda();
        linea.setId(documento.getId());
        linea.setComandaId(comandaId);
        linea.setNombre(documento.getString("nombre"));

        Long cantidad = documento.getLong("cantidad");
        if (cantidad != null) {
            linea.setCantidad(cantidad.intValue());
        }

        Double precio = documento.getDouble("precio");
        if (precio != null) {
            linea.setPrecio(precio);
        }

        List<DetalleComanda> deLaComanda = lineas.get(comandaId);

        if (deLaComanda == null) {
            deLaComanda = new ArrayList<>();
            lineas.put(comandaId, deLaComanda);
        }

        deLaComanda.add(linea);
    }
}
