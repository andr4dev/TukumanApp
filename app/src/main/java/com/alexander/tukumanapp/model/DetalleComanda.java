package com.alexander.tukumanapp.model;

// Cada linea de una comanda: que producto se pidio y cuantos.
// Se guarda el precio del momento para que la cuenta no cambie
// si despues se edita el precio en la carta
public class DetalleComanda {

    private String id;
    private String comandaId;
    private String productoId;
    private String nombre;
    private int cantidad;
    private double precio;

    public DetalleComanda() {
    }

    public DetalleComanda(String productoId, String nombre, int cantidad, double precio) {
        this.productoId = productoId;
        this.nombre = nombre;
        this.cantidad = cantidad;
        this.precio = precio;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getComandaId() {
        return comandaId;
    }

    public void setComandaId(String comandaId) {
        this.comandaId = comandaId;
    }

    public String getProductoId() {
        return productoId;
    }

    public void setProductoId(String productoId) {
        this.productoId = productoId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    public double getSubtotal() {
        return cantidad * precio;
    }

    @Override
    public String toString() {
        return cantidad + " x " + nombre + "   " + Dinero.soles(getSubtotal());
    }
}
