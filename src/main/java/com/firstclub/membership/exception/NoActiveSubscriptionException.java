package com.firstclub.membership.exception;

public class NoActiveSubscriptionException extends RuntimeException {

    public NoActiveSubscriptionException(String message) {
        super(message);
    }
}
