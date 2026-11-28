package com.alexander.tukumanapp;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Empleado;

import java.util.ArrayList;

public class PersonalActivity extends PantallaBase {

    private FirebaseFirestore db;

    private Button botonNuevo;
    private ListView listaPersonal;
    private TextView textoVacio;
    private Button botonVolver;

    private ArrayList<Empleado> empleados;
    private ArrayAdapter<Empleado> adaptador;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personal);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.esAdmin(), "Solo el administrador puede ver el personal")) {
            return;
        }

        botonNuevo = findViewById(R.id.botonNuevo);
        listaPersonal = findViewById(R.id.listaPersonal);
        textoVacio = findViewById(R.id.textoVacio);
        botonVolver = findViewById(R.id.botonVolver);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        empleados = new ArrayList<>();

        adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                empleados);

        listaPersonal.setAdapter(adaptador);

        botonNuevo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PersonalActivity.this, RegistrarEmpleadoActivity.class));
            }
        });

        listaPersonal.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                mostrarOpciones(empleados.get(posicion));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarPersonal();
    }

    private void cargarPersonal() {

        db.collection("empleados")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        empleados.clear();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Empleado empleado = new Empleado();
                            empleado.setId(documento.getId());
                            empleado.setNombre(documento.getString("nombre"));
                            empleado.setCorreo(documento.getString("correo"));
                            empleado.setRol(documento.getString("rol"));

                            Boolean activo = documento.getBoolean("activo");
                            empleado.setActivo(activo == null || activo);

                            empleados.add(empleado);
                        }

                        adaptador.notifyDataSetChanged();
                        mostrarMensajeSiEstaVacia();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(PersonalActivity.this,
                                "Error al cargar el personal",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void mostrarOpciones(final Empleado empleado) {

        // Si esta activo la opcion es desactivarlo y al reves
        final String accion = empleado.isActivo() ? "Desactivar" : "Activar";

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle(empleado.getNombre());
        dialogo.setMessage("Rol: " + empleado.getRol() + "\n" + empleado.getCorreo());

        dialogo.setPositiveButton(accion, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                cambiarEstado(empleado);
            }
        });

        dialogo.setNeutralButton("Eliminar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                preguntarSiElimina(empleado);
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    // Un empleado desactivado sigue registrado pero no deberia poder
    // trabajar, por eso es mejor desactivarlo que borrarlo
    private void cambiarEstado(final Empleado empleado) {

        final boolean nuevoEstado = !empleado.isActivo();

        db.collection("empleados")
                .document(empleado.getId())
                .update("activo", nuevoEstado)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        String mensaje = nuevoEstado ? "Empleado activado" : "Empleado desactivado";

                        Toast.makeText(PersonalActivity.this, mensaje, Toast.LENGTH_SHORT).show();

                        cargarPersonal();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(PersonalActivity.this,
                                "Error al cambiar el estado",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void preguntarSiElimina(final Empleado empleado) {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Eliminar empleado");

        // Desde la aplicacion no se puede borrar la cuenta de Firebase
        // Authentication, eso se hace desde la consola de Firebase
        dialogo.setMessage("Se borran los datos de " + empleado.getNombre()
                + ", pero su cuenta de ingreso sigue existiendo. "
                + "Si solo quiere que deje de trabajar, mejor desactívelo.");

        dialogo.setPositiveButton("Eliminar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                eliminarEmpleado(empleado);
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    private void eliminarEmpleado(Empleado empleado) {

        db.collection("empleados")
                .document(empleado.getId())
                .delete()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(PersonalActivity.this,
                                "Empleado eliminado",
                                Toast.LENGTH_SHORT).show();

                        cargarPersonal();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(PersonalActivity.this,
                                "Error al eliminar",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void mostrarMensajeSiEstaVacia() {

        if (empleados.isEmpty()) {
            textoVacio.setVisibility(View.VISIBLE);
        } else {
            textoVacio.setVisibility(View.GONE);
        }
    }
}
