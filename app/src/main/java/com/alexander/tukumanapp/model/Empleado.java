package com.alexander.tukumanapp.model;

public class Empleado {

    // Los roles del sistema. El encargado atiende mesas igual que la mesera,
    // pero ademas cobra, maneja el almacen y ve los reportes
    public static final String ROL_ADMIN = "ADMINISTRADOR";
    public static final String ROL_ENCARGADO = "ENCARGADO";
    public static final String ROL_MESERA = "MESERA";
    public static final String ROL_COCINA = "COCINA";

    private String id;
    private String nombre;
    private String correo;
    private String rol;
    private boolean activo;

    public Empleado() {
        this.activo = true;
    }

    public Empleado(String id, String nombre, String correo, String rol) {
        this.id = id;
        this.nombre = nombre;
        this.correo = correo;
        this.rol = rol;
        this.activo = true;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    // ---------- Permisos ----------

    public boolean esAdmin() {
        return ROL_ADMIN.equals(rol);
    }

    // Una ficha con el rol mal escrito no abre ninguna pantalla. Se revisa
    // al entrar para avisarlo en vez de mostrar un menu vacio
    public boolean tieneRolConocido() {
        return ROL_ADMIN.equals(rol)
                || ROL_ENCARGADO.equals(rol)
                || ROL_MESERA.equals(rol)
                || ROL_COCINA.equals(rol);
    }

    // Quienes pueden abrir una comanda y llevarla a la mesa
    public boolean atiendeMesas() {
        return ROL_ADMIN.equals(rol) || ROL_ENCARGADO.equals(rol) || ROL_MESERA.equals(rol);
    }

    // Quienes pueden cobrar y cerrar la caja
    public boolean manejaCaja() {
        return ROL_ADMIN.equals(rol) || ROL_ENCARGADO.equals(rol);
    }

    // Quienes ven los tickets que llegan a la cocina
    public boolean trabajaEnCocina() {
        return ROL_ADMIN.equals(rol) || ROL_COCINA.equals(rol);
    }

    // El almacen, los horarios y los reportes los lleva el encargado
    public boolean administra() {
        return ROL_ADMIN.equals(rol) || ROL_ENCARGADO.equals(rol);
    }

    @Override
    public String toString() {

        String estado = activo ? "" : "  (INACTIVO)";

        return nombre + estado + "\n" + rol + "\n" + correo;
    }
}
