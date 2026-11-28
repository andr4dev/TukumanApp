package com.alexander.tukumanapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends PantallaBase {

    private FirebaseAuth auth;

    private EditText campoCorreo;
    private EditText campoPassword;
    private Button botonIngresar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        auth = FirebaseAuth.getInstance();

        campoCorreo = findViewById(R.id.campoCorreo);
        campoPassword = findViewById(R.id.campoPassword);
        botonIngresar = findViewById(R.id.botonIngresar);

        botonIngresar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                iniciarSesion();
            }
        });
    }

    // Si la sesion de Firebase sigue abierta de la ultima vez, se entra
    // directo sin volver a escribir la clave. En el turno de un mozo la
    // aplicacion entra y sale de segundo plano muchas veces
    @Override
    protected void onStart() {
        super.onStart();

        if (auth.getCurrentUser() == null) {
            return;
        }

        botonIngresar.setEnabled(false);
        botonIngresar.setText("Entrando...");

        Sesion.recuperar(new Sesion.Oyente() {
            @Override
            public void listo(boolean hay, String error) {

                if (isFinishing()) {
                    return;
                }

                if (hay) {
                    entrar();
                    return;
                }

                liberarFormulario();

                if (error != null) {
                    Toast.makeText(MainActivity.this, error, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void iniciarSesion() {

        String correo = campoCorreo.getText().toString().trim();
        String password = campoPassword.getText().toString();

        // Validamos antes de mandar los datos a Firebase
        if (correo.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Escriba el correo y la contraseña", Toast.LENGTH_SHORT).show();
            return;
        }

        botonIngresar.setEnabled(false);
        botonIngresar.setText("Entrando...");

        auth.signInWithEmailAndPassword(correo, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(Task<AuthResult> resultado) {

                        if (isFinishing()) {
                            return;
                        }

                        if (resultado.isSuccessful()) {

                            buscarDatosDelTrabajador();

                        } else {

                            liberarFormulario();

                            Toast.makeText(MainActivity.this,
                                    "Correo o contraseña incorrectos",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void buscarDatosDelTrabajador() {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            liberarFormulario();
            return;
        }

        Sesion.buscarFicha(usuario, new Sesion.Oyente() {
            @Override
            public void listo(boolean hay, String error) {

                if (isFinishing()) {
                    return;
                }

                if (hay) {
                    entrar();
                    return;
                }

                liberarFormulario();

                Toast.makeText(MainActivity.this,
                        error == null ? "No se pudo iniciar sesión" : error,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void entrar() {

        Toast.makeText(this,
                "Bienvenido " + Sesion.getNombre(),
                Toast.LENGTH_SHORT).show();

        campoPassword.setText("");
        liberarFormulario();

        startActivity(new Intent(MainActivity.this, HomeActivity.class));
        finish();
    }

    private void liberarFormulario() {
        botonIngresar.setEnabled(true);
        botonIngresar.setText("Ingresar");
    }
}
