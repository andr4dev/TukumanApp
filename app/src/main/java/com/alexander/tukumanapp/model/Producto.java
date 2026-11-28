package com.alexander.tukumanapp.model;

public class Producto {

    private String id;
    private String nombre;
    private String categoria;
    private double precio;
    private String descripcion;

    // Si esta en false el producto sigue en el menu pero esta agotado
    private boolean disponible;

    public Producto() {
        this.disponible = true;
    }

    public Producto(String id, String nombre, String categoria, double precio, String descripcion) {
        this.id = id;
        this.nombre = nombre;
        this.categoria = categoria;
        this.precio = precio;
        this.descripcion = descripcion;
        this.disponible = true;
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

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    // Esto es lo que se muestra en la lista de productos
    @Override
    public String toString() {

        String estado = disponible ? "" : "  (AGOTADO)";

        return nombre + estado + "\n" + categoria + " - " + Dinero.soles(precio)
                + "\n" + descripcion;
    }
}
