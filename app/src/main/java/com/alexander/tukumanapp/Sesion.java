package com.alexander.tukumanapp;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import com.alexander.tukumanapp.model.Empleado;

// Guarda quien esta trabajando en este momento para que las demas
// pantallas sepan su rol y puedan poner su nombre en las comandas
public class Sesion {

    private static Empleado empleado;

    // Avisa si se pudo recuperar la ficha del empleado
    public interface Oyente {
        void listo(boolean hay, String error);
    }

    public static void guardar(Empleado trabajador) {
        empleado = trabajador;
    }

    public static void limpiar() {
        empleado = null;
    }

    public static boolean haySesion() {
        return empleado != null;
    }

    public static Empleado getEmpleado() {
        return empleado;
    }

    public static String getId() {
        return empleado == null ? "" : empleado.getId();
    }

    public static String getNombre() {
        return empleado == null ? "" : empleado.getNombre();
    }

    public static String getRol() {
        return empleado == null ? "" : empleado.getRol();
    }

    // Android puede cerrar la aplicacion cuando queda en segundo plano y
    // volver a abrirla en la misma pantalla. Firebase recuerda la sesion,
    // pero el rol vive solo en memoria y se pierde. Con esto se vuelve a
    // leer la ficha del empleado en vez de pedir la clave otra vez
    public static void recuperar(final Oyente oyente) {

        if (empleado != null) {
            oyente.listo(true, null);
            return;
        }

        final FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();

        if (usuario == null) {
            oyente.listo(false, null);
            return;
        }

        buscarFicha(usuario, oyente);
    }

    // Firebase solo dice que la contrasena es correcta. El rol con el que
    // entra cada quien esta en la coleccion de empleados
    public static void buscarFicha(final FirebaseUser usuario, final Oyente oyente) {

        FirebaseFirestore.getInstance()
                .collection("empleados")
                .document(usuario.getUid())
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documento) {

                        // Sin ficha no se sabe que puede hacer esta cuenta.
                        // Antes se la dejaba entrar como administrador, asi
                        // que cualquier correo registrado en la consola de
                        // Firebase se volvia dueno del local
                        if (!documento.exists()) {

                            FirebaseAuth.getInstance().signOut();

                            oyente.listo(false, "Su cuenta no tiene ficha de empleado. "
                                    + "Pida al administrador que lo registre.");
                            return;
                        }

                        Boolean activo = documento.getBoolean("activo");

                        if (activo != null && !activo) {

                            FirebaseAuth.getInstance().signOut();

                            oyente.listo(false, "Su cuenta está desactivada. "
                                    + "Hable con el administrador.");
                            return;
                        }

                        Empleado trabajador = new Empleado();
                        trabajador.setId(usuario.getUid());
                        trabajador.setCorreo(usuario.getEmail());
                        trabajador.setNombre(documento.getString("nombre"));
                        trabajador.setRol(documento.getString("rol"));
                        trabajador.setActivo(true);

                        // Un rol que no existe tampoco abre ninguna pantalla,
                        // mejor avisarlo que dejar un menu vacio
                        if (!trabajador.tieneRolConocido()) {

                            FirebaseAuth.getInstance().signOut();

                            oyente.listo(false, "Su ficha no tiene un rol válido. "
                                    + "Hable con el administrador.");
                            return;
                        }

                        guardar(trabajador);
                        oyente.listo(true, null);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        oyente.listo(false, "No se pudo leer su perfil: " + e.getMessage());
                    }
                });
    }

    // Si no hay nadie cargado se niegan los permisos, para que ninguna
    // pantalla quede abierta por descuido
    public static boolean atiendeMesas() {
        return empleado != null && empleado.atiendeMesas();
    }

    public static boolean manejaCaja() {
        return empleado != null && empleado.manejaCaja();
    }

    public static boolean trabajaEnCocina() {
        return empleado != null && empleado.trabajaEnCocina();
    }

    public static boolean administra() {
        return empleado != null && empleado.administra();
    }

    public static boolean esAdmin() {
        return empleado != null && empleado.esAdmin();
    }
}
