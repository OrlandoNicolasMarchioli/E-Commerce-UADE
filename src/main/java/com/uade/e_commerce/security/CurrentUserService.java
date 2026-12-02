package com.uade.e_commerce.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.uade.e_commerce.exception.UserNotFoundException;
import com.uade.e_commerce.model.User;
import com.uade.e_commerce.repository.UserRepository;

// Returns the user that made the current request, taken from the JWT
// (JwtAuthenticationFilter puts it in the SecurityContext). This way the
// controllers don't trust an id sent by the client: the owner of a new
// product is always whoever is logged in.
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new InsufficientAuthenticationException("Se requiere autenticación");
        }

        // UserDetailsServiceImpl returns our own User entity, so normally it's
        // already here. Otherwise we look it up by email (the username).
        if (auth.getPrincipal() instanceof User user) {
            return user;
        }

        return userRepository
            .findByEmail(auth.getName())
            .orElseThrow(() ->
                new UserNotFoundException("Usuario no encontrado: " + auth.getName())
            );
    }
}
