package com.formai.exception;

public class CorreoDuplicadoException extends RuntimeException {

    public CorreoDuplicadoException(String email) {
        super("Este correo electrónico ya se encuentra registrado: " + email);
    }
}
