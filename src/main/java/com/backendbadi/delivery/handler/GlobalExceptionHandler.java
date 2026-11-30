package com.backendbadi.delivery.handler;

import java.net.URI;

import com.backendbadi.delivery.exception.DeliveryNotFoundException;
import com.backendbadi.delivery.exception.PartnerUnavailableException;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DeliveryNotFoundException.class)
    public ProblemDetail handleNotFound(DeliveryNotFoundException ex, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "Delivery not found", ex.getMessage(), request);
    }

    @ExceptionHandler(PartnerUnavailableException.class)
    public ProblemDetail handlePartnerDown(PartnerUnavailableException ex, HttpServletRequest request) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Delivery partner unavailable", ex.getMessage(), request);
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }
}
