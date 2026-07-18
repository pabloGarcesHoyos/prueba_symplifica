package com.symplifica.dashboard.benefit.exception;

public class BenefitNotFoundException extends RuntimeException {

    public BenefitNotFoundException(Long id) {
        super("Benefit not found with id: " + id);
    }
}
