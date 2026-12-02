package com.uade.e_commerce.exception;

// Same idea as EmailAlreadyExistsException: answered with 409.
public class UsernameAlreadyExistsException extends RuntimeException {

    public UsernameAlreadyExistsException(String userName) {
        super("El nombre de usuario \"" + userName + "\" ya está en uso");
    }
}
