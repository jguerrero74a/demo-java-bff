package com.demo.demo_java_bff;

import java.util.List;

// Este record define el JSON exacto y recortado que recibirá el cliente
public record DashboardResponse(
    Perfil perfil,
    List<TituloResumen> ultimosTitulos,
    int totalRegistros
) {
    public record Perfil(String nombre, String ciudad) {}
    public record TituloResumen(int id, String titulo) {}
}