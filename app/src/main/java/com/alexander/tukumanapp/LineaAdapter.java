package com.alexander.tukumanapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.DetalleComanda;

import java.util.List;

// Muestra las lineas del pedido mientras se arma la comanda
public class LineaAdapter extends ArrayAdapter<DetalleComanda> {

    public LineaAdapter(Context contexto, List<DetalleComanda> lineas) {
        super(contexto, 0, lineas);
    }

    @Override
    public View getView(int posicion, View vistaReciclada, ViewGroup padre) {

        View vista = vistaReciclada;

        if (vista == null) {
            vista = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_linea, padre, false);
        }

        DetalleComanda linea = getItem(posicion);

        if (linea == null) {
            return vista;
        }

        TextView textoCantidad = vista.findViewById(R.id.textoCantidad);
        TextView textoNombre = vista.findViewById(R.id.textoNombre);
        TextView textoSubtotal = vista.findViewById(R.id.textoSubtotal);

        textoCantidad.setText(linea.getCantidad() + "x");
        textoNombre.setText(linea.getNombre());
        textoSubtotal.setText(Dinero.soles(linea.getSubtotal()));

        return vista;
    }
}
