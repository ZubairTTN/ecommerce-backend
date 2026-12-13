package com.zubair.ecommerce.exception;

import org.springframework.security.authentication.BadCredentialsException;

public class IncorrectPasswordException extends BadCredentialsException {

    public IncorrectPasswordException() {
        super("Incorrect password");
    }
}
