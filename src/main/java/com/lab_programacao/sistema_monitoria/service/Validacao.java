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
    static Long id(Long valor) {
        if (valor == null || valor <= 0) throw new RegraNegocioException("Identificador deve ser positivo");
        return valor;
    }
}
