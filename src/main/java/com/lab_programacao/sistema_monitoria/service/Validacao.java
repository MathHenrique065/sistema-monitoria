package com.lab_programacao.sistema_monitoria.service;

import com.lab_programacao.sistema_monitoria.exception.RegraNegocioException;

final class Validacao {
    private Validacao() {}
    static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank() || valor.strip().length() > 255) {
            throw new RegraNegocioException(campo + " é obrigatório e deve ter até 255 caracteres");
        }
        return valor.strip();
    }
    static String link(String valor) {
        String link = texto(valor, "Link");
        try {
            java.net.URI uri = java.net.URI.create(link);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getUserInfo() != null) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException("Link deve ser uma URL HTTP ou HTTPS válida, sem credenciais");
        }
        return link;
    }
    static Long id(Long valor) {
        if (valor == null || valor <= 0) throw new RegraNegocioException("Identificador deve ser positivo");
        return valor;
    }
}
