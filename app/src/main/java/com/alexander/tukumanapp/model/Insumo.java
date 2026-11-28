package com.alexander.tukumanapp.model;

// Lo que se guarda en el almacen: botellas, gaseosas, carnes, descartables.
// No es lo mismo que la carta: la carta es lo que se vende y esto es
// lo que hay en bodega para prepararlo
public class Insumo {

    public static final String TIPO_BEBIDA = "Bebida";
    public static final String TIPO_GASEOSA = "Gaseosa";
    public static final String TIPO_INSUMO = "Insumo";
    public static final String TIPO_DESCARTABLE = "Descartable";

    private String id;
    private String nombre;
    private String tipo;
    private String unidad;
    private double stock;
    private double stockMinimo;

    public Insumo() {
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

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public double getStock() {
        return stock;
    }

    public void setStock(double stock) {
        this.stock = stock;
    }

    public double getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(double stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public boolean estaAgotado() {
        return stock <= 0;
    }

    // Avisa cuando queda poco para que el encargado pueda reponer a tiempo
    public boolean estaPorAgotarse() {
        return stock > 0 && stock <= stockMinimo;
    }

    public String getStockTexto() {
        return Dinero.numero(stock) + " " + (unidad == null ? "" : unidad);
    }

    @Override
    public String toString() {
        return nombre + "\n" + tipo + " - " + getStockTexto();
    }
}
