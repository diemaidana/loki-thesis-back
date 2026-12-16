package com.loki.tesis.products.exception;

// Se lanza cuando una operación dejaría al producto en un estado inválido
// (ej: publicar sin imágenes, o borrar la última imagen de un producto publicado).
public class InvalidProductStateException extends RuntimeException {
    public InvalidProductStateException(String message) {
        super(message);
    }
}
