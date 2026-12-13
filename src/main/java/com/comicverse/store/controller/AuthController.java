
package com.comicverse.store.controller;

import com.comicverse.store.model.CustomerAccount;
import com.comicverse.store.repository.CustomerAccountRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final CustomerAccountRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.admin.username}")
    private String adminUser;

    @Value("${app.admin.password}")
    private String adminPass;

    public AuthController(
            CustomerAccountRepository users,
            PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody Map<String, String> b) {

        String name = b.getOrDefault("name", "").trim();
        String email = b.getOrDefault("email", "")
                .trim().toLowerCase();
        String pass = b.getOrDefault("password", "");

        if (name.isBlank()
                || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
                || pass.length() < 8) {

            return ResponseEntity.badRequest().body(
                    Map.of("error",
                    "Name, valid email and password (8+ characters) required")
            );
        }

        if (users.findByEmailIgnoreCase(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error",
                    "Email already registered"));
        }

        CustomerAccount u = users.save(
                new CustomerAccount(
                        name,
                        email,
                        encoder.encode(pass)
                )
        );

        return ResponseEntity.ok(
                Map.of(
                        "id", u.getId(),
                        "name", u.getName(),
                        "email", u.getEmail()
                )
        );
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> b,
            HttpSession s) {

        String loginId = b.getOrDefault(
                "email",
                b.getOrDefault("username", "")
        ).trim();

        String pass = b.getOrDefault("password", "");
        
        // Admin Login
        if (loginId.equalsIgnoreCase(adminUser)
                && adminPass != null
                && !adminPass.equals("CHANGE_ME_NOW")
                && pass.equals(adminPass)) {

            s.setAttribute("admin", true);
            s.setAttribute("role", "ADMIN");

            return ResponseEntity.ok(
                    Map.of(
                            "role", "ADMIN",
                            "name", "Administrator"
                    )
            );
        }

        // Customer Login
        CustomerAccount u = users
                .findByEmailIgnoreCase(loginId.toLowerCase())
                .orElse(null);

        if (u == null ||
                !encoder.matches(pass, u.getPasswordHash())) {

            return ResponseEntity.status(401)
                    .body(Map.of(
                            "error", "Invalid email or password"
                    ));
        }

        s.setAttribute("customerId", u.getId());
        s.setAttribute("role", "CUSTOMER");

        return ResponseEntity.ok(
                Map.of(
                        "role", "CUSTOMER",
                        "id", u.getId(),
                        "name", u.getName(),
                        "email", u.getEmail()
                )
        );
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(HttpSession s) {

        if (Boolean.TRUE.equals(s.getAttribute("admin"))) {
            return ResponseEntity.ok(
                    Map.of(
                            "role", "ADMIN",
                            "name", "Administrator"
                    )
            );
        }

        Object id = s.getAttribute("customerId");

        if (id == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("authenticated", false));
        }

        CustomerAccount u = users
                .findById((Long) id)
                .orElse(null);

        if (u == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        return ResponseEntity.ok(
                Map.of(
                        "role", "CUSTOMER",
                        "id", u.getId(),
                        "name", u.getName(),
                        "email", u.getEmail()
                )
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession s) {

        s.invalidate();

        return ResponseEntity.ok(
                Map.of("ok", true)
        );
    }
}
