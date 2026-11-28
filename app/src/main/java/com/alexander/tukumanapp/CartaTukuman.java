package com.alexander.tukumanapp;

import com.alexander.tukumanapp.model.Producto;

import java.util.ArrayList;
import java.util.List;

// La carta impresa del Tukuman Resto-Bar. Se usa una sola vez para dejar
// los productos cargados en Firestore y no tener que escribirlos a mano
public class CartaTukuman {

    public static final String COCTELES = "Cócteles";
    public static final String HAMBURGUESAS = "Hamburguesas";
    public static final String SALCHI = "Salchi - Chicken";
    public static final String ALITAS = "Alitas";
    public static final String PIQUEOS = "Piqueos";

    public static String[] categorias() {
        return new String[]{HAMBURGUESAS, SALCHI, ALITAS, PIQUEOS, COCTELES};
    }

    public static List<Producto> productos() {

        List<Producto> carta = new ArrayList<>();

        // ---------- Cócteles. La descripcion dice con que licor se prepara ----------
        agregar(carta, "Chilcano clásico", COCTELES, 14, "Pisco");
        agregar(carta, "Chilcano de maracuyá", COCTELES, 14, "Pisco");
        agregar(carta, "Pisco sour", COCTELES, 15, "Pisco");
        agregar(carta, "Maracuyá sour", COCTELES, 15, "Pisco");
        agregar(carta, "Machu Picchu", COCTELES, 16, "Pisco");

        agregar(carta, "Cosmopolitan", COCTELES, 16, "Vodka");
        agregar(carta, "Ruso blanco", COCTELES, 16, "Vodka");
        agregar(carta, "Ruso negro", COCTELES, 16, "Vodka");
        agregar(carta, "Vodka Martini", COCTELES, 16, "Vodka");

        agregar(carta, "Mojito clásico", COCTELES, 14, "Ron");
        agregar(carta, "Piña colada", COCTELES, 16, "Ron");
        agregar(carta, "Daiquiri clásico", COCTELES, 14, "Ron");
        agregar(carta, "Daiquiri de fresa", COCTELES, 16, "Ron");
        agregar(carta, "Daiquiri de durazno", COCTELES, 16, "Ron");
        agregar(carta, "Mojito de canela", COCTELES, 14, "Ron");

        agregar(carta, "Shot de tequila", COCTELES, 12, "Tequila");
        agregar(carta, "Tequila Sunrise", COCTELES, 14, "Tequila");
        agregar(carta, "Corona Margarita", COCTELES, 28, "Tequila");
        agregar(carta, "Margarita Blue", COCTELES, 16, "Tequila");

        agregar(carta, "Gin Tonic", COCTELES, 16, "Gin");
        agregar(carta, "Tom Collins", COCTELES, 16, "Gin");
        agregar(carta, "Gin/Gin", COCTELES, 16, "Gin");
        agregar(carta, "Gin Fizz", COCTELES, 16, "Gin");

        agregar(carta, "Aperol Spritz", COCTELES, 20, "Especial");
        agregar(carta, "Amor en Llamas", COCTELES, 18, "Especial");
        agregar(carta, "Sex on the Beach", COCTELES, 18, "Especial");
        agregar(carta, "Whisky en las rocas", COCTELES, 16, "Especial");
        agregar(carta, "Caipirinha", COCTELES, 16, "Especial");
        agregar(carta, "Sangría (copa)", COCTELES, 15, "Especial");

        // ---------- Hamburguesas ----------
        agregar(carta, "A lo pobre", HAMBURGUESAS, 14,
                "Carne casera, plátano, huevo, ensalada fresca. Papas fritas.");
        agregar(carta, "Royal Burger", HAMBURGUESAS, 15,
                "Carne casera, jamón, queso, huevo, ensalada fresca. Papas fritas.");
        agregar(carta, "Burger Suizo", HAMBURGUESAS, 18,
                "Carne casera, hot dog suizo, queso, tomate, cebolla, lechuga morada. Papas fritas.");

        // ---------- Salchi - Chicken ----------
        agregar(carta, "Salchipapa clásica", SALCHI, 13,
                "Papas fritas, hot dog, ensalada fresca.");
        agregar(carta, "Salchi Royal", SALCHI, 14,
                "Papas fritas, hot dog, huevo frito, ensalada fresca.");
        agregar(carta, "Salchi Bravo", SALCHI, 18,
                "Papas fritas, chorizo parrillero, hot dog, huevo frito, ensalada fresca.");
        agregar(carta, "Pechuga a la plancha", SALCHI, 18,
                "Jugosa pechuga a la plancha, con papas fritas y ensalada fresca.");

        // ---------- Alitas ----------
        agregar(carta, "Alitas Honey Mustard 6 unidades", ALITAS, 18, "6 unidades");
        agregar(carta, "Alitas Honey Mustard 9 unidades", ALITAS, 24, "9 unidades");

        agregar(carta, "Festival de alitas 6 alitas", ALITAS, 20,
                "Acompañadas con papas. BBQ o picante.");
        agregar(carta, "Festival de alitas 9 alitas", ALITAS, 26,
                "Acompañadas con papas. BBQ, picante, búfalo, acevichada u honey mustard.");
        agregar(carta, "Festival de alitas 12 alitas", ALITAS, 34,
                "Acompañadas con papas. BBQ, picante, búfalo, acevichada u honey mustard.");

        // ---------- Piqueos ----------
        agregar(carta, "Tequeños de queso 8 unidades", PIQUEOS, 14,
                "Acompañados con guacamole.");
        agregar(carta, "Chicharrón de pollo", PIQUEOS, 16, "Con papas fritas.");
        agregar(carta, "Club Sandwich", PIQUEOS, 22, "Con papas fritas.");

        return carta;
    }

    private static void agregar(List<Producto> carta, String nombre, String categoria,
                                double precio, String descripcion) {

        Producto producto = new Producto();
        producto.setNombre(nombre);
        producto.setCategoria(categoria);
        producto.setPrecio(precio);
        producto.setDescripcion(descripcion);
        producto.setDisponible(true);

        carta.add(producto);
    }
}
