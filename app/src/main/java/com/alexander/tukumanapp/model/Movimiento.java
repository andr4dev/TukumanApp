package com.alexander.tukumanapp.model;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// Cada entrada o salida del almacen queda registrada, para poder
// revisar despues en que se fue la mercaderia
public class Movimiento {

    public static final String TIPO_INGRESO = "INGRESO";
    public static final String TIPO_SALIDA = "SALIDA";

    private String id;
    private String insumoId;
    private String nombre;
    private String tipo;
    private double cantidad;
    private String motivo;
    private String usuario;
    private Date fecha;

    public Movimiento() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getInsumoId() {
        return insumoId;
    }

    public void setInsumoId(String insumoId) {
        this.insumoId = insumoId;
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

    public double getCantidad() {
        return cantidad;
    }

    public void setCantidad(double cantidad) {
        this.cantidad = cantidad;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    public boolean esIngreso() {
        return TIPO_INGRESO.equals(tipo);
    }

    @Override
    public String toString() {

        String fechaTexto = "";

        if (fecha != null) {
            fechaTexto = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(fecha);
        }

        String signo = esIngreso() ? "+" : "-";

        return signo + Dinero.numero(cantidad) + "   " + nombre + "\n"
                + fechaTexto + "   ·   " + usuario
                + (motivo == null || motivo.isEmpty() ? "" : "   ·   " + motivo);
    }
}
