package com.seekho.tutor;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.crypto.SecretKey;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class LoginController {

    private final SecretKey jwtKey;
    private final JdbcTemplate db;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public LoginController(SecretKey jwtKey, JdbcTemplate db) {
        this.jwtKey = jwtKey;
        this.db = db;

        db.execute("""
                CREATE TABLE IF NOT EXISTS students (
                    username VARCHAR(30) PRIMARY KEY,
                    password_hash VARCHAR(100) NOT NULL
                )
                """);

        createDemoAccount("student-a", "DemoMath-A");
        createDemoAccount("student-b", "DemoMath-B");
    }

    public record LoginRequest(String username, String password) {}
    public record LoginResponse(String token) {}
    public record StudentProfile(String username) {}

    private void createDemoAccount(String username, String password) {
        Integer count = db.queryForObject(
                "SELECT COUNT(*) FROM students WHERE username = ?",
                Integer.class, username
        );

        if (count != null && count == 0) {
            db.update(
                    "INSERT INTO students (username, password_hash) VALUES (?, ?)",
                    username, encoder.encode(password)
            );
        }
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse register(@RequestBody LoginRequest request) throws JOSEException {
        String username = normalizeUsername(request.username());
        String password = request.password();

        if (!username.matches("[a-z0-9_-]{3,30}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Use 3–30 letters, numbers, hyphens, or underscores for your username."
            );
        }

        if (password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Use a password of at least 8 characters and at most 72 UTF-8 bytes."
            );
        }

        try {
            db.update(
                    "INSERT INTO students (username, password_hash) VALUES (?, ?)",
                    username, encoder.encode(password)
            );
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "That username is already taken."
            );
        }

        return issueToken(username);
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) throws JOSEException {
        String username = normalizeUsername(request.username());
        String password = request.password();

        if (password == null || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        List<String> hashes = db.queryForList(
                "SELECT password_hash FROM students WHERE username = ?",
                String.class, username
        );

        if (hashes.isEmpty() || !encoder.matches(password, hashes.get(0))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        return issueToken(username);
    }

    private LoginResponse issueToken(String username) throws JOSEException {
        Instant now = Instant.now();

        var claims = new JWTClaimsSet.Builder()
                .subject(username)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(30 * 60)))
                .build();

        var token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        token.sign(new MACSigner(jwtKey.getEncoded()));

        return new LoginResponse(token.serialize());
    }

    @GetMapping("/me")
    public StudentProfile me(@AuthenticationPrincipal Jwt token) {
        return new StudentProfile(token.getSubject());
    }
}