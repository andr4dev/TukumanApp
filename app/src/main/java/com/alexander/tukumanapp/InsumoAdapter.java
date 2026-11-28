package com.alexander.tukumanapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.alexander.tukumanapp.model.Insumo;

import java.util.List;

public class InsumoAdapter extends ArrayAdapter<Insumo> {

    public InsumoAdapter(Context contexto, List<Insumo> insumos) {
        super(contexto, 0, insumos);
    }

    @Override
    public View getView(int posicion, View vistaReciclada, ViewGroup padre) {

        View vista = vistaReciclada;

        if (vista == null) {
            vista = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_insumo, padre, false);
        }

        Insumo insumo = getItem(posicion);

        if (insumo == null) {
            return vista;
        }

        TextView textoNombre = vista.findViewById(R.id.textoNombre);
        TextView textoAviso = vista.findViewById(R.id.textoAviso);
        TextView textoTipo = vista.findViewById(R.id.textoTipo);
        TextView textoStock = vista.findViewById(R.id.textoStock);

        textoNombre.setText(insumo.getNombre());
        textoTipo.setText(insumo.getTipo());
        textoStock.setText(insumo.getStockTexto());

        // El aviso solo sale cuando hay que reponer
        if (insumo.estaAgotado()) {

            textoAviso.setText("AGOTADO");
            textoAviso.setVisibility(View.VISIBLE);

        } else if (insumo.estaPorAgotarse()) {

            textoAviso.setText("POR ACABARSE");
            textoAviso.setVisibility(View.VISIBLE);

        } else {
            textoAviso.setVisibility(View.GONE);
        }

        return vista;
    }
}
