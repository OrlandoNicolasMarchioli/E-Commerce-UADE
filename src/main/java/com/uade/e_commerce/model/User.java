package com.uade.e_commerce.model;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users")
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    @ToString.Exclude
    @Column(nullable = false)
    private String password;

    private String regNumber;

    @Column(nullable = false)
    private LocalDateTime registrationDate = LocalDateTime.now();

    @Column(nullable = false)
    private boolean isEnabled = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(20) DEFAULT 'USER'")
    private Role role = Role.USER;

    // "Nombre de usuario" que pide la consigna en el registro. Es único, pero
    // el login sigue siendo con email. Admite null para no romper los usuarios
    // que ya existían antes de agregar el campo.
    //
    // Se llama userName (y no username) porque getUsername() ya existe: es el
    // método de UserDetails que devuelve el email.
    @Column(name = "user_name", unique = true, length = 30)
    private String userName;

    // Getter y setter escritos a mano: Lombok no los genera porque considera
    // que getUserName() choca con getUsername() (compara sin mayúsculas).
    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    // Constructor sin userName: el que se usaba antes de agregar el campo
    // (lo siguen usando los tests y otras partes del código).
    public User(Long id, String firstName, String lastName, String email, String password,
            String regNumber, LocalDateTime registrationDate, boolean isEnabled, Role role) {
        this(id, firstName, lastName, email, password, regNumber, registrationDate, isEnabled, role, null);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    // email is the login identifier
    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    // isEnabled() is satisfied by Lombok's getter for the isEnabled field
}
