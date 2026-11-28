package com.alexander.tukumanapp.model;

// Un turno de trabajo: que dia entra y sale cada empleado
public class Turno {

    public static final String[] DIAS = {
            "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
    };

    private String id;
    private String empleadoId;
    private String nombre;
    private String rol;
    private String dia;
    private String horaInicio;
    private String horaFin;

    public Turno() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEmpleadoId() {
        return empleadoId;
    }

    public void setEmpleadoId(String empleadoId) {
        this.empleadoId = empleadoId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getDia() {
        return dia;
    }

    public void setDia(String dia) {
        this.dia = dia;
    }

    public String getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(String horaInicio) {
        this.horaInicio = horaInicio;
    }

    public String getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(String horaFin) {
        this.horaFin = horaFin;
    }

    // Sirve para ordenar los turnos como va la semana y no por orden alfabetico
    public int getNumeroDia() {

        for (int i = 0; i < DIAS.length; i++) {
            if (DIAS[i].equals(dia)) {
                return i;
            }
        }

        return DIAS.length;
    }

    @Override
    public String toString() {
        return dia + "   " + horaInicio + " a " + horaFin + "\n" + nombre + " - " + rol;
    }
}
