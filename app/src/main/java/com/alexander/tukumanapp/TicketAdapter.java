package com.alexander.tukumanapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Comanda;
import com.alexander.tukumanapp.model.DetalleComanda;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Pinta cada comanda como un ticket de cocina
public class TicketAdapter extends ArrayAdapter<Comanda> {

    // Las lineas de cada comanda, guardadas por el id de la comanda
    private final Map<String, List<DetalleComanda>> lineas;

    public TicketAdapter(Context contexto, List<Comanda> comandas,
                         Map<String, List<DetalleComanda>> lineas) {
        super(contexto, 0, comandas);
        this.lineas = lineas;
    }

    @Override
    public View getView(int posicion, View vistaReciclada, ViewGroup padre) {

        View vista = vistaReciclada;

        if (vista == null) {
            vista = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_ticket, padre, false);
        }

        Comanda comanda = getItem(posicion);

        if (comanda == null) {
            return vista;
        }

        TextView textoMesa = vista.findViewById(R.id.textoMesa);
        TextView textoEstado = vista.findViewById(R.id.textoEstado);
        TextView textoMozo = vista.findViewById(R.id.textoMozo);
        TextView textoProductos = vista.findViewById(R.id.textoProductos);
        TextView textoTotal = vista.findViewById(R.id.textoTotal);

        textoMesa.setText("Mesa " + comanda.getMesa());
        textoEstado.setText(comanda.getEstado());
        textoMozo.setText(comanda.getHora() + "   ·   " + comanda.getMozo());
        textoTotal.setText(Dinero.soles(comanda.getTotal()));

        List<DetalleComanda> productos = lineas.get(comanda.getId());

        if (productos == null) {
            productos = new ArrayList<>();
        }

        StringBuilder texto = new StringBuilder();

        for (DetalleComanda linea : productos) {

            if (texto.length() > 0) {
                texto.append("\n");
            }

            texto.append(linea.getCantidad()).append("   ").append(linea.getNombre());
        }

        if (texto.length() == 0) {
            texto.append("Cargando productos...");
        }

        textoProductos.setText(texto.toString());

        return vista;
    }
}
