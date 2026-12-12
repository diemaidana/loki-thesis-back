package com.loki.tesis.cart.entities;

public class CartIllegalException extends RuntimeException {
    public CartIllegalException(String message) {
        super(message);
    }
}
