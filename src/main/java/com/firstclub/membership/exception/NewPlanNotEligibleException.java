package com.firstclub.membership.exception;

public class NewPlanNotEligibleException extends RuntimeException {
    public NewPlanNotEligibleException(String message) {
        super(message);
    }
}
