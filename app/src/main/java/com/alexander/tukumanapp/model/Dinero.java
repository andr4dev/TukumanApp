package com.alexander.tukumanapp.model;

import java.util.Locale;

// Un solo lugar para escribir los montos. Antes cada pantalla juntaba a
// mano el simbolo con un String.format de dos decimales, y ese format sin
// Locale cambia el punto por coma segun el idioma del telefono: el mismo
// total salia "12.50" en un equipo y "12,50" en otro
public final class Dinero {

    public static final String MONEDA = "S/";

    // El sol peruano se escribe con punto decimal en cualquier telefono
    private static final Locale FORMATO = Locale.US;

    private Dinero() {
    }

    // 12.5 -> "S/ 12.50"
    public static String soles(double monto) {
        return MONEDA + " " + numero(monto);
    }

    // 12.5 -> "12.50". Para cantidades del almacen y campos de texto,
    // que no llevan moneda
    public static String numero(double monto) {
        return String.format(FORMATO, "%.2f", monto);
    }
}
