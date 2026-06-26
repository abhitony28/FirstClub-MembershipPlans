package com.firstclub.membership.exception;

public class ActiveSubscriptionExistsException extends RuntimeException {

    public ActiveSubscriptionExistsException(String message) {
        super(message);
    }
}
