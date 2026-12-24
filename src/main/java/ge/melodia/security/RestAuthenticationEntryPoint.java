/*
 * RestAuthenticationEntryPoint.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Answers unauthenticated requests with a JSON 401 error.
 */
package ge.melodia.security;

import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Security errors happen in Spring Security's filters, before any
 * controller runs, so {@code @RestControllerAdvice} never sees them.
 * This class writes the same JSON error format instead. It sends no
 * WWW-Authenticate header, so browsers do not open a login pop-up.
 */
@Component
public class RestAuthenticationEntryPoint
        implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        String message = exception instanceof BadCredentialsException
                ? "Invalid username or password"
                : "Authentication required: log in with HTTP Basic";
        SecurityErrorWriter.write(objectMapper, request, response,
                HttpStatus.UNAUTHORIZED, message);
    }
}
