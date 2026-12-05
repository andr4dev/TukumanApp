// La carta impresa del Tukuman Resto-Bar, igual que CartaTukuman.java.
// Sirve para cargar los platos en Firestore de una sola vez y para ordenar
// las categorias como aparecen en la carta

const COCTELES = "Cócteles";
const HAMBURGUESAS = "Hamburguesas";
const SALCHI = "Salchi - Chicken";
const ALITAS = "Alitas";
const PIQUEOS = "Piqueos";

export const CATEGORIAS_CARTA = [HAMBURGUESAS, SALCHI, ALITAS, PIQUEOS, COCTELES];

const plato = (nombre, categoria, precio, descripcion) => ({ nombre, categoria, precio, descripcion });

export const PRODUCTOS_CARTA = [

    // Cocteles. La descripcion dice con que licor se prepara
    plato("Chilcano clásico", COCTELES, 14, "Pisco"),
    plato("Chilcano de maracuyá", COCTELES, 14, "Pisco"),
    plato("Pisco sour", COCTELES, 15, "Pisco"),
    plato("Maracuyá sour", COCTELES, 15, "Pisco"),
    plato("Machu Picchu", COCTELES, 16, "Pisco"),
    plato("Cosmopolitan", COCTELES, 16, "Vodka"),
    plato("Ruso blanco", COCTELES, 16, "Vodka"),
    plato("Ruso negro", COCTELES, 16, "Vodka"),
    plato("Vodka Martini", COCTELES, 16, "Vodka"),
    plato("Mojito clásico", COCTELES, 14, "Ron"),
    plato("Piña colada", COCTELES, 16, "Ron"),
    plato("Daiquiri clásico", COCTELES, 14, "Ron"),
    plato("Daiquiri de fresa", COCTELES, 16, "Ron"),
    plato("Daiquiri de durazno", COCTELES, 16, "Ron"),
    plato("Mojito de canela", COCTELES, 14, "Ron"),
    plato("Shot de tequila", COCTELES, 12, "Tequila"),
    plato("Tequila Sunrise", COCTELES, 14, "Tequila"),
    plato("Corona Margarita", COCTELES, 28, "Tequila"),
    plato("Margarita Blue", COCTELES, 16, "Tequila"),
    plato("Gin Tonic", COCTELES, 16, "Gin"),
    plato("Tom Collins", COCTELES, 16, "Gin"),
    plato("Gin/Gin", COCTELES, 16, "Gin"),
    plato("Gin Fizz", COCTELES, 16, "Gin"),
    plato("Aperol Spritz", COCTELES, 20, "Especial"),
    plato("Amor en Llamas", COCTELES, 18, "Especial"),
    plato("Sex on the Beach", COCTELES, 18, "Especial"),
    plato("Whisky en las rocas", COCTELES, 16, "Especial"),
    plato("Caipirinha", COCTELES, 16, "Especial"),
    plato("Sangría (copa)", COCTELES, 15, "Especial"),

    plato("A lo pobre", HAMBURGUESAS, 14,
        "Carne casera, plátano, huevo, ensalada fresca. Papas fritas."),
    plato("Royal Burger", HAMBURGUESAS, 15,
        "Carne casera, jamón, queso, huevo, ensalada fresca. Papas fritas."),
    plato("Burger Suizo", HAMBURGUESAS, 18,
        "Carne casera, hot dog suizo, queso, tomate, cebolla, lechuga morada. Papas fritas."),

    plato("Salchipapa clásica", SALCHI, 13, "Papas fritas, hot dog, ensalada fresca."),
    plato("Salchi Royal", SALCHI, 14, "Papas fritas, hot dog, huevo frito, ensalada fresca."),
    plato("Salchi Bravo", SALCHI, 18,
        "Papas fritas, chorizo parrillero, hot dog, huevo frito, ensalada fresca."),
    plato("Pechuga a la plancha", SALCHI, 18,
        "Jugosa pechuga a la plancha, con papas fritas y ensalada fresca."),

    plato("Alitas Honey Mustard 6 unidades", ALITAS, 18, "6 unidades"),
    plato("Alitas Honey Mustard 9 unidades", ALITAS, 24, "9 unidades"),
    plato("Festival de alitas 6 alitas", ALITAS, 20, "Acompañadas con papas. BBQ o picante."),
    plato("Festival de alitas 9 alitas", ALITAS, 26,
        "Acompañadas con papas. BBQ, picante, búfalo, acevichada u honey mustard."),
    plato("Festival de alitas 12 alitas", ALITAS, 34,
        "Acompañadas con papas. BBQ, picante, búfalo, acevichada u honey mustard."),

    plato("Tequeños de queso 8 unidades", PIQUEOS, 14, "Acompañados con guacamole."),
    plato("Chicharrón de pollo", PIQUEOS, 16, "Con papas fritas."),
    plato("Club Sandwich", PIQUEOS, 22, "Con papas fritas."),
];
