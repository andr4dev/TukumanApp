package com.alexander.tukumanapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Producto;

import java.util.List;

// Adaptador propio para que cada producto se vea como una tarjeta
// en lugar del renglon de texto que trae Android
public class ProductoAdapter extends ArrayAdapter<Producto> {

    public ProductoAdapter(Context contexto, List<Producto> productos) {
        super(contexto, 0, productos);
    }

    @Override
    public View getView(int posicion, View vistaReciclada, ViewGroup padre) {

        View vista = vistaReciclada;

        // Android reutiliza las filas que salen de la pantalla, por eso
        // solo se infla el diseño cuando todavia no existe
        if (vista == null) {
            vista = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_producto, padre, false);
        }

        Producto producto = getItem(posicion);

        if (producto == null) {
            return vista;
        }

        TextView textoNombre = vista.findViewById(R.id.textoNombre);
        TextView textoAgotado = vista.findViewById(R.id.textoAgotado);
        TextView textoCategoria = vista.findViewById(R.id.textoCategoria);
        TextView textoDescripcion = vista.findViewById(R.id.textoDescripcion);
        TextView textoPrecio = vista.findViewById(R.id.textoPrecio);

        textoNombre.setText(producto.getNombre());
        textoCategoria.setText(producto.getCategoria());
        textoPrecio.setText(Dinero.soles(producto.getPrecio()));

        textoAgotado.setVisibility(producto.isDisponible() ? View.GONE : View.VISIBLE);

        // Si el producto no tiene descripcion no dejamos el renglon vacio
        String descripcion = producto.getDescripcion();

        if (descripcion == null || descripcion.trim().isEmpty()) {
            textoDescripcion.setVisibility(View.GONE);
        } else {
            textoDescripcion.setVisibility(View.VISIBLE);
            textoDescripcion.setText(descripcion);
        }

        return vista;
    }
}
