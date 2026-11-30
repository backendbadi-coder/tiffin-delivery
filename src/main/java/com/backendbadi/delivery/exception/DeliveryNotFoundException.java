package com.backendbadi.delivery.exception;

public class DeliveryNotFoundException extends RuntimeException {

    public DeliveryNotFoundException(String path) {
        super("Delivery not found at partner: " + path);
    }
}
