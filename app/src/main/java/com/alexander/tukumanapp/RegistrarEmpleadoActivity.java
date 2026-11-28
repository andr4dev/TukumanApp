package com.alexander.tukumanapp;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import com.alexander.tukumanapp.model.Empleado;

import java.util.HashMap;
import java.util.Map;

public class RegistrarEmpleadoActivity extends PantallaBase {

    private FirebaseFirestore db;

    private EditText campoNombre;
    private EditText campoCorreo;
    private EditText campoPassword;
    private Spinner campoRol;
    private Button botonGuardar;
    private Button botonVolver;

    private String[] roles;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_empleado);

        db = FirebaseFirestore.getInstance();

        if (!exigir(Sesion.esAdmin(), "Solo el administrador puede registrar empleados")) {
            return;
        }

        campoNombre = findViewById(R.id.campoNombre);
        campoCorreo = findViewById(R.id.campoCorreo);
        campoPassword = findViewById(R.id.campoPassword);
        campoRol = findViewById(R.id.campoRol);
        botonGuardar = findViewById(R.id.botonGuardar);
        botonVolver = findViewById(R.id.botonVolver);

        roles = new String[]{
                Empleado.ROL_MESERA,
                Empleado.ROL_COCINA,
                Empleado.ROL_ENCARGADO,
                Empleado.ROL_ADMIN
        };

        ArrayAdapter<String> adaptadorRoles = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                roles);

        adaptadorRoles.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        campoRol.setAdapter(adaptadorRoles);

        // Con esto se cierra la pantalla y volvemos a la anterior
        botonVolver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        botonGuardar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registrarEmpleado();
            }
        });
    }

    private void registrarEmpleado() {

        final String nombre = campoNombre.getText().toString().trim();
        final String correo = campoCorreo.getText().toString().trim();
        String password = campoPassword.getText().toString().trim();
        final String rol = campoRol.getSelectedItem().toString();

        if (nombre.isEmpty() || correo.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Complete los datos", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!correo.contains("@")) {
            Toast.makeText(this, "El correo no es válido", Toast.LENGTH_SHORT).show();
            return;
        }

        // Firebase no acepta contrasenas de menos de 6 caracteres
        if (password.length() < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        botonGuardar.setEnabled(false);

        crearCuentaDelEmpleado(nombre, correo, password, rol);
    }

    // Si creamos la cuenta con la sesion normal, Firebase deja al empleado
    // como usuario conectado y saca al administrador. Por eso usamos una
    // segunda conexion aparte solo para registrar
    private void crearCuentaDelEmpleado(final String nombre, final String correo,
                                        String password, final String rol) {

        FirebaseApp appRegistro;

        try {
            appRegistro = FirebaseApp.getInstance("registro");
        } catch (IllegalStateException e) {

            FirebaseOptions opciones = FirebaseApp.getInstance().getOptions();
            appRegistro = FirebaseApp.initializeApp(this, opciones, "registro");
        }

        final FirebaseAuth authRegistro = FirebaseAuth.getInstance(appRegistro);

        authRegistro.createUserWithEmailAndPassword(correo, password)
                .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                    @Override
                    public void onSuccess(AuthResult resultado) {

                        String uid = "";
                        if (resultado.getUser() != null) {
                            uid = resultado.getUser().getUid();
                        }

                        // Cerramos la segunda conexion para que no quede
                        // ninguna sesion abierta del empleado
                        authRegistro.signOut();

                        guardarEnFirestore(uid, nombre, correo, rol);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(RegistrarEmpleadoActivity.this,
                                "No se pudo crear la cuenta: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();

                        botonGuardar.setEnabled(true);
                    }
                });
    }

    // El uid es el mismo de Firebase Authentication, asi cada empleado
    // queda enlazado con la cuenta con la que entra a la aplicacion
    private void guardarEnFirestore(String uid, String nombre, String correo, String rol) {

        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("correo", correo);
        datos.put("rol", rol);
        datos.put("activo", true);

        db.collection("empleados")
                .document(uid)
                .set(datos)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void resultado) {

                        Toast.makeText(RegistrarEmpleadoActivity.this,
                                "Empleado registrado",
                                Toast.LENGTH_SHORT).show();

                        finish();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {

                        Toast.makeText(RegistrarEmpleadoActivity.this,
                                "La cuenta se creó pero no se guardaron los datos",
                                Toast.LENGTH_LONG).show();

                        botonGuardar.setEnabled(true);
                    }
                });
    }
}
