package com.alexander.tukumanapp;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Movimiento;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class MovimientoAdapter extends ArrayAdapter<Movimiento> {

    public MovimientoAdapter(Context contexto, List<Movimiento> movimientos) {
        super(contexto, 0, movimientos);
    }

    @Override
    public View getView(int posicion, View vistaReciclada, ViewGroup padre) {

        View vista = vistaReciclada;

        if (vista == null) {
            vista = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_movimiento, padre, false);
        }

        Movimiento movimiento = getItem(posicion);

        if (movimiento == null) {
            return vista;
        }

        TextView textoCantidad = vista.findViewById(R.id.textoCantidad);
        TextView textoNombre = vista.findViewById(R.id.textoNombre);
        TextView textoDetalle = vista.findViewById(R.id.textoDetalle);

        // Verde lo que entra y rojo lo que sale, para leerlo de un vistazo
        if (movimiento.esIngreso()) {
            textoCantidad.setText("+" + Dinero.numero(movimiento.getCantidad()));
            textoCantidad.setTextColor(Color.parseColor("#FF2E7D32"));
        } else {
            textoCantidad.setText("-" + Dinero.numero(movimiento.getCantidad()));
            textoCantidad.setTextColor(Color.parseColor("#FFC62828"));
        }

        textoNombre.setText(movimiento.getNombre());

        String fecha = "";

        if (movimiento.getFecha() != null) {
            fecha = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                    .format(movimiento.getFecha());
        }

        String detalle = fecha + "   ·   " + movimiento.getUsuario();

        if (movimiento.getMotivo() != null && !movimiento.getMotivo().isEmpty()) {
            detalle = detalle + "   ·   " + movimiento.getMotivo();
        }

        textoDetalle.setText(detalle);

        return vista;
    }
}
