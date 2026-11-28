package com.alexander.tukumanapp.model;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Comanda {

    // Recorrido de una comanda: el mozo la envia, cocina la prepara y
    // la marca lista, y al final el encargado la cobra
    public static final String ESTADO_ENVIADA = "ENVIADA";
    public static final String ESTADO_EN_COCINA = "EN COCINA";
    public static final String ESTADO_LISTA = "LISTA";
    public static final String ESTADO_COBRADA = "COBRADA";

    private String id;
    private int mesa;

    // Documento exacto de la mesa. Buscarla por su numero falla si dos
    // mesas comparten numero, y obliga a una consulta extra al cobrar
    private String mesaId;

    // Quien tomo el pedido. Puede ser una mesera o el encargado
    private String mozo;
    private String mozoId;

    private String estado;
    private double total;
    private int cantidadItems;
    private Date fecha;
    private Date fechaCobro;

    public Comanda() {
        this.estado = ESTADO_ENVIADA;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getMesa() {
        return mesa;
    }

    public void setMesa(int mesa) {
        this.mesa = mesa;
    }

    public String getMesaId() {
        return mesaId;
    }

    public void setMesaId(String mesaId) {
        this.mesaId = mesaId;
    }

    public String getMozo() {
        return mozo;
    }

    public void setMozo(String mozo) {
        this.mozo = mozo;
    }

    public String getMozoId() {
        return mozoId;
    }

    public void setMozoId(String mozoId) {
        this.mozoId = mozoId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public int getCantidadItems() {
        return cantidadItems;
    }

    public void setCantidadItems(int cantidadItems) {
        this.cantidadItems = cantidadItems;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    public Date getFechaCobro() {
        return fechaCobro;
    }

    public void setFechaCobro(Date fechaCobro) {
        this.fechaCobro = fechaCobro;
    }

    public String getHora() {

        // La fecha puede venir vacia si la comanda se acaba de crear
        if (fecha == null) {
            return "";
        }

        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(fecha);
    }

    public String getFechaTexto() {

        if (fecha == null) {
            return "";
        }

        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(fecha);
    }

    @Override
    public String toString() {
        return "Mesa " + mesa + "  -  " + estado + "\n"
                + "Mozo: " + mozo + "\n"
                + Dinero.soles(total) + "   " + getFechaTexto();
    }
}
