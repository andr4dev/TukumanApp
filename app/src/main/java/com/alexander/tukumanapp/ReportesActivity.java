package com.alexander.tukumanapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Dinero;
import com.alexander.tukumanapp.model.Comanda;
import com.alexander.tukumanapp.model.Empleado;
import com.alexander.tukumanapp.model.Insumo;
import com.alexander.tukumanapp.model.Mesa;

import java.util.ArrayList;

public class ReportesActivity extends PantallaBase {

    private FirebaseFirestore db;

    private TextView textoAlerta;
    private TextView textoMenu;
    private TextView textoPersonal;
    private TextView textoMesas;
    private TextView textoComandas;
    private TextView textoAlmacen;
    private TextView textoFaltantes;
    private Button botonActualizar;
    private Button botonVolver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reportes);

        db = FirebaseFirestore.getInstance();

        // Los reportes son del encargado hacia arriba, igual que el almacen
        if (!exigir(Sesion.administra(), "No tiene permiso para ver los reportes")) {
            return;
        }

        textoAlerta = findViewById(R.id.textoAlerta);
        textoMenu = findViewById(R.id.textoMenu);
        textoPersonal = findViewById(R.id.textoPersonal);
        textoMesas = findViewById(R.id.textoMesas);
        textoComandas = findViewById(R.id.textoComandas);
        textoAlmacen = findViewById(R.id.textoAlmacen);
        textoFaltantes = findViewById(R.id.textoFaltantes);
        botonActualizar = findViewById(R.id.botonActualizar);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        botonActualizar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cargarReportes();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarReportes();
    }

    // Cada coleccion se consulta por separado y va llenando su parte del
    // resumen apenas responde, para no esperar a que lleguen todas
    private void cargarReportes() {
        contarProductos();
        contarPersonal();
        contarMesas();
        contarComandas();
        revisarAlmacen();
    }

    private void contarProductos() {

        db.collection("productos")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        int total = 0;
                        int disponibles = 0;
                        double suma = 0;

                        for (QueryDocumentSnapshot documento : resultado) {

                            total++;

                            Boolean disponible = documento.getBoolean("disponible");
                            if (disponible == null || disponible) {
                                disponibles++;
                            }

                            Double precio = documento.getDouble("precio");
                            if (precio != null) {
                                suma = suma + precio;
                            }
                        }

                        // El precio promedio ayuda a ver como esta la carta
                        String promedio = Dinero.soles(total == 0 ? 0 : suma / total);

                        textoMenu.setText(total + " productos\n"
                                + disponibles + " disponibles\n"
                                + (total - disponibles) + " agotados\n"
                                + "Precio promedio " + promedio);

                        contarCategorias();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        textoMenu.setText("No se pudo cargar");
                        mostrarError();
                    }
                });
    }

    private void contarCategorias() {

        db.collection("categorias")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        textoMenu.setText(textoMenu.getText() + "\n"
                                + resultado.size() + " categorías");
                    }
                });
    }

    private void contarPersonal() {

        db.collection("empleados")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        int meseras = 0;
                        int encargados = 0;
                        int cocina = 0;
                        int administradores = 0;
                        int inactivos = 0;

                        for (QueryDocumentSnapshot documento : resultado) {

                            String rol = documento.getString("rol");

                            if (Empleado.ROL_MESERA.equals(rol)) {
                                meseras++;
                            } else if (Empleado.ROL_ENCARGADO.equals(rol)) {
                                encargados++;
                            } else if (Empleado.ROL_COCINA.equals(rol)) {
                                cocina++;
                            } else if (Empleado.ROL_ADMIN.equals(rol)) {
                                administradores++;
                            }

                            Boolean activo = documento.getBoolean("activo");
                            if (activo != null && !activo) {
                                inactivos++;
                            }
                        }

                        textoPersonal.setText(resultado.size() + " empleados\n"
                                + meseras + " meseras\n"
                                + encargados + " encargados\n"
                                + cocina + " en cocina\n"
                                + administradores + " administradores\n"
                                + inactivos + " inactivos");
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        textoPersonal.setText("No se pudo cargar");
                        mostrarError();
                    }
                });
    }

    private void contarMesas() {

        db.collection("mesas")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        int ocupadas = 0;
                        int puestos = 0;

                        for (QueryDocumentSnapshot documento : resultado) {

                            if (Mesa.ESTADO_OCUPADA.equals(documento.getString("estado"))) {
                                ocupadas++;
                            }

                            Long capacidad = documento.getLong("capacidad");
                            if (capacidad != null) {
                                puestos = puestos + capacidad.intValue();
                            }
                        }

                        textoMesas.setText(resultado.size() + " mesas\n"
                                + ocupadas + " ocupadas\n"
                                + (resultado.size() - ocupadas) + " libres\n"
                                + "Capacidad total " + puestos + " personas");
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        textoMesas.setText("No se pudo cargar");
                        mostrarError();
                    }
                });
    }

    private void contarComandas() {

        db.collection("comandas")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        int abiertas = 0;
                        int cobradas = 0;
                        double vendido = 0;

                        for (QueryDocumentSnapshot documento : resultado) {

                            String estado = documento.getString("estado");

                            if (Comanda.ESTADO_COBRADA.equals(estado)) {

                                cobradas++;

                                // Solo sumamos las cobradas, las demas
                                // todavia pueden cambiar de monto
                                Double total = documento.getDouble("total");
                                if (total != null) {
                                    vendido = vendido + total;
                                }

                            } else {
                                abiertas++;
                            }
                        }

                        textoComandas.setText(resultado.size() + " comandas\n"
                                + abiertas + " sin cobrar\n"
                                + cobradas + " cobradas\n"
                                + "Vendido " + Dinero.soles(vendido));
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        textoComandas.setText("No se pudo cargar");
                        mostrarError();
                    }
                });
    }

    // Lo que el encargado necesita saber del almacen: cuanto hay, que se
    // acabo y que esta por acabarse para reponerlo antes de que falte
    private void revisarAlmacen() {

        db.collection("almacen")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        int bebidas = 0;
                        int gaseosas = 0;

                        ArrayList<String> agotados = new ArrayList<>();
                        ArrayList<String> porAcabarse = new ArrayList<>();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Insumo insumo = new Insumo();
                            insumo.setNombre(documento.getString("nombre"));
                            insumo.setTipo(documento.getString("tipo"));
                            insumo.setUnidad(documento.getString("unidad"));

                            Double stock = documento.getDouble("stock");
                            if (stock != null) {
                                insumo.setStock(stock);
                            }

                            Double minimo = documento.getDouble("stockMinimo");
                            if (minimo != null) {
                                insumo.setStockMinimo(minimo);
                            }

                            if (Insumo.TIPO_BEBIDA.equals(insumo.getTipo())) {
                                bebidas++;
                            } else if (Insumo.TIPO_GASEOSA.equals(insumo.getTipo())) {
                                gaseosas++;
                            }

                            if (insumo.estaAgotado()) {
                                agotados.add(insumo.getNombre());
                            } else if (insumo.estaPorAgotarse()) {
                                porAcabarse.add(insumo.getNombre()
                                        + " (queda " + insumo.getStockTexto() + ")");
                            }
                        }

                        textoAlmacen.setText(resultado.size() + " artículos\n"
                                + bebidas + " bebidas\n"
                                + gaseosas + " gaseosas\n"
                                + agotados.size() + " agotados\n"
                                + porAcabarse.size() + " por acabarse");

                        mostrarFaltantes(agotados, porAcabarse);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        textoAlmacen.setText("No se pudo cargar");
                        mostrarError();
                    }
                });
    }

    private void mostrarFaltantes(ArrayList<String> agotados,
                                  ArrayList<String> porAcabarse) {

        // Si no falta nada no se muestra ninguna alerta
        if (agotados.isEmpty() && porAcabarse.isEmpty()) {

            textoAlerta.setVisibility(View.GONE);
            textoFaltantes.setVisibility(View.GONE);
            return;
        }

        if (agotados.isEmpty()) {
            textoAlerta.setText("Hay " + porAcabarse.size()
                    + " artículo(s) por acabarse en almacén");
        } else {
            textoAlerta.setText("¡Faltan " + agotados.size()
                    + " artículo(s) en almacén!");
        }

        textoAlerta.setVisibility(View.VISIBLE);

        StringBuilder detalle = new StringBuilder();

        for (String nombre : agotados) {
            detalle.append("AGOTADO   ").append(nombre).append("\n");
        }

        for (String nombre : porAcabarse) {
            detalle.append("POR ACABARSE   ").append(nombre).append("\n");
        }

        textoFaltantes.setText(detalle.toString().trim());
        textoFaltantes.setVisibility(View.VISIBLE);
    }

    private void mostrarError() {
        Toast.makeText(this, "Revise la conexión a internet", Toast.LENGTH_SHORT).show();
    }
}
