package com.example.prototipotfg;

public class Carta {
    private int id;
    private String titulo;
    private String pista;
    private String historia;

    public Carta(int id, String titulo, String pista, String historia) {
        this.id = id;
        this.titulo = titulo;
        this.pista = pista;
        this.historia = historia;
    }

    public int getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getPista() {
        return pista;
    }

    public String getHistoria() {
        return historia;
    }

    @Override
    public String toString() {
        return titulo;
    }
}