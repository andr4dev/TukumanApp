package com.alexander.tukumanapp.model;

public class Mesa {

    // La mesa esta ocupada cuando una mesera le abre una comanda
    public static final String ESTADO_LIBRE = "LIBRE";
    public static final String ESTADO_OCUPADA = "OCUPADA";

    private String id;
    private int numero;
    private int capacidad;
    private String zona;
    private String estado;

    public Mesa() {
        this.estado = ESTADO_LIBRE;
    }

    public Mesa(String id, int numero, int capacidad, String zona) {
        this.id = id;
        this.numero = numero;
        this.capacidad = capacidad;
        this.zona = zona;
        this.estado = ESTADO_LIBRE;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(int capacidad) {
        this.capacidad = capacidad;
    }

    public String getZona() {
        return zona;
    }

    public void setZona(String zona) {
        this.zona = zona;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return "Mesa " + numero + "  -  " + estado + "\n"
                + capacidad + " personas  -  " + zona;
    }
}
