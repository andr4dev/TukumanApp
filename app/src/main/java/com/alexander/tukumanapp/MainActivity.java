package com.alexander.tukumanapp;

import android.app.Activity;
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

public class MainActivity extends Activity {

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

    private void iniciarSesion() {

        String correo = campoCorreo.getText().toString().trim();
        String password = campoPassword.getText().toString().trim();

        // Validamos antes de mandar los datos a Firebase
        if (correo.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Escriba el correo y la contraseña", Toast.LENGTH_SHORT).show();
            return;
        }

        botonIngresar.setEnabled(false);

        auth.signInWithEmailAndPassword(correo, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(Task<AuthResult> resultado) {

                        botonIngresar.setEnabled(true);

                        if (resultado.isSuccessful()) {

                            Toast.makeText(MainActivity.this,
                                    "Bienvenido Administrador",
                                    Toast.LENGTH_SHORT).show();

                            Intent intent = new Intent(MainActivity.this, HomeActivity.class);
                            startActivity(intent);
                            finish();

                        } else {

                            Toast.makeText(MainActivity.this,
                                    "Correo o contraseña incorrectos",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }
}
