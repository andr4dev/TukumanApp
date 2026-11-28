package com.alexander.tukumanapp;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.alexander.tukumanapp.model.Empleado;
import com.alexander.tukumanapp.model.Turno;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HorariosActivity extends PantallaBase {

    private FirebaseFirestore db;

    private Spinner empleadoSpinner;
    private Spinner diaSpinner;
    private EditText campoInicio;
    private EditText campoFin;
    private Button botonAgregar;
    private TextView textoResumen;
    private TextView textoVacio;
    private ListView listaTurnos;
    private Button botonVolver;

    private ArrayList<Empleado> empleados;
    private ArrayList<Turno> turnos;
    private TurnoAdapter adaptador;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_horarios);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.administra(), "No tiene permiso para ver los horarios")) {
            return;
        }

        empleadoSpinner = findViewById(R.id.empleadoSpinner);
        diaSpinner = findViewById(R.id.diaSpinner);
        campoInicio = findViewById(R.id.campoInicio);
        campoFin = findViewById(R.id.campoFin);
        botonAgregar = findViewById(R.id.botonAgregar);
        textoResumen = findViewById(R.id.textoResumen);
        textoVacio = findViewById(R.id.textoVacio);
        listaTurnos = findViewById(R.id.listaTurnos);
        botonVolver = findViewById(R.id.botonVolver);

        diaSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Turno.DIAS));

        empleados = new ArrayList<>();
        turnos = new ArrayList<>();

        adaptador = new TurnoAdapter(this, turnos);
        listaTurnos.setAdapter(adaptador);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        botonAgregar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                agregarTurno();
            }
        });

        listaTurnos.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int posicion, long id) {
                preguntarSiElimina(turnos.get(posicion));
            }
        });

        cargarEmpleados();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (cerrada()) {
            return;
        }

        cargarTurnos();
    }

    private void cargarEmpleados() {

        db.collection("empleados")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        empleados.clear();
                        ArrayList<String> etiquetas = new ArrayList<>();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Boolean activo = documento.getBoolean("activo");

                            // A los empleados inactivos no se les arma turno
                            if (activo != null && !activo) {
                                continue;
                            }

                            Empleado empleado = new Empleado();
                            empleado.setId(documento.getId());
                            empleado.setNombre(documento.getString("nombre"));
                            empleado.setRol(documento.getString("rol"));

                            empleados.add(empleado);

                            etiquetas.add(empleado.getNombre() + " - " + empleado.getRol());
                        }

                        empleadoSpinner.setAdapter(new ArrayAdapter<>(HorariosActivity.this,
                                android.R.layout.simple_spinner_dropdown_item, etiquetas));

                        if (empleados.isEmpty()) {
                            Toast.makeText(HorariosActivity.this,
                                    "Primero registre empleados en Personal",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(HorariosActivity.this,
                                "Error al cargar el personal",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void cargarTurnos() {

        db.collection("turnos")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot resultado) {

                        turnos.clear();

                        for (QueryDocumentSnapshot documento : resultado) {

                            Turno turno = new Turno();
                            turno.setId(documento.getId());
                            turno.setEmpleadoId(documento.getString("empleadoId"));
                            turno.setNombre(documento.getString("nombre"));
                            turno.setRol(documento.getString("rol"));
                            turno.setDia(documento.getString("dia"));
                            turno.setHoraInicio(documento.getString("horaInicio"));
                            turno.setHoraFin(documento.getString("horaFin"));

                            turnos.add(turno);
                        }

                        ordenarPorDia();
                        adaptador.notifyDataSetChanged();

                        textoResumen.setText(turnos.isEmpty()
                                ? "Toque un turno para eliminarlo"
                                : turnos.size() + " turnos asignados esta semana");

                        textoVacio.setVisibility(turnos.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(HorariosActivity.this,
                                "Error al cargar los horarios",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // Se ordenan como va la semana, no alfabeticamente
    private void ordenarPorDia() {

        for (int i = 0; i < turnos.size(); i++) {
            for (int j = i + 1; j < turnos.size(); j++) {

                if (turnos.get(i).getNumeroDia() > turnos.get(j).getNumeroDia()) {

                    Turno auxiliar = turnos.get(i);
                    turnos.set(i, turnos.get(j));
                    turnos.set(j, auxiliar);
                }
            }
        }
    }

    private void agregarTurno() {

        if (empleados.isEmpty()) {
            Toast.makeText(this, "No hay empleados registrados", Toast.LENGTH_SHORT).show();
            return;
        }

        String inicio = campoInicio.getText().toString().trim();
        String fin = campoFin.getText().toString().trim();

        if (inicio.isEmpty() || fin.isEmpty()) {
            Toast.makeText(this, "Escriba la hora de entrada y de salida",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Empleado empleado = empleados.get(empleadoSpinner.getSelectedItemPosition());
        String dia = Turno.DIAS[diaSpinner.getSelectedItemPosition()];

        // No tiene sentido asignar dos turnos el mismo dia a la misma persona
        for (Turno turno : turnos) {

            if (dia.equals(turno.getDia())
                    && empleado.getId().equals(turno.getEmpleadoId())) {

                Toast.makeText(this,
                        empleado.getNombre() + " ya tiene turno el " + dia,
                        Toast.LENGTH_LONG).show();
                return;
            }
        }

        botonAgregar.setEnabled(false);

        Map<String, Object> datos = new HashMap<>();
        datos.put("empleadoId", empleado.getId());
        datos.put("nombre", empleado.getNombre());
        datos.put("rol", empleado.getRol());
        datos.put("dia", dia);
        datos.put("horaInicio", inicio);
        datos.put("horaFin", fin);

        db.collection("turnos")
                .add(datos)
                .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                    @Override
                    public void onSuccess(DocumentReference referencia) {

                        Toast.makeText(HorariosActivity.this,
                                "Turno agregado", Toast.LENGTH_SHORT).show();

                        campoInicio.setText("");
                        campoFin.setText("");
                        botonAgregar.setEnabled(true);
                        cargarTurnos();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(HorariosActivity.this,
                                "Error al guardar el turno", Toast.LENGTH_SHORT).show();

                        botonAgregar.setEnabled(true);
                    }
                });
    }

    private void preguntarSiElimina(final Turno turno) {

        AlertDialog.Builder dialogo = new AlertDialog.Builder(this);
        dialogo.setTitle("Quitar turno");
        dialogo.setMessage(turno.getNombre() + "\n" + turno.getDia() + "   "
                + turno.getHoraInicio() + " a " + turno.getHoraFin());

        dialogo.setPositiveButton("Quitar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                eliminarTurno(turno);
            }
        });

        dialogo.setNegativeButton("Cancelar", null);
        dialogo.show();
    }

    private void eliminarTurno(Turno turno) {

        db.collection("turnos")
                .document(turno.getId())
                .delete()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(HorariosActivity.this,
                                "Turno quitado", Toast.LENGTH_SHORT).show();

                        cargarTurnos();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(HorariosActivity.this,
                                "Error al quitar el turno", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ---------- Adaptador de la lista ----------

    private static class TurnoAdapter extends ArrayAdapter<Turno> {

        TurnoAdapter(Context contexto, List<Turno> turnos) {
            super(contexto, 0, turnos);
        }

        @Override
        public View getView(int posicion, View vistaReciclada, ViewGroup padre) {

            View vista = vistaReciclada;

            if (vista == null) {
                vista = LayoutInflater.from(getContext())
                        .inflate(R.layout.item_turno, padre, false);
            }

            Turno turno = getItem(posicion);

            if (turno == null) {
                return vista;
            }

            TextView textoNombre = vista.findViewById(R.id.textoNombre);
            TextView textoRol = vista.findViewById(R.id.textoRol);
            TextView textoDia = vista.findViewById(R.id.textoDia);
            TextView textoHora = vista.findViewById(R.id.textoHora);

            textoNombre.setText(turno.getNombre());
            textoRol.setText(turno.getRol());
            textoDia.setText(turno.getDia());
            textoHora.setText(turno.getHoraInicio() + " - " + turno.getHoraFin());

            return vista;
        }
    }
}
