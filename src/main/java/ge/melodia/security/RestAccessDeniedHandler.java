/*
 * RestAccessDeniedHandler.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Answers requests without the needed role with a JSON 403 error.
 */
package ge.melodia.security;

import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Used when a logged-in user calls an endpoint that needs a role they
 * do not have, for example a USER deleting a song.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request,
            HttpServletResponse response, AccessDeniedException exception)
            throws IOException {
        SecurityErrorWriter.write(objectMapper, request, response,
                HttpStatus.FORBIDDEN,
                "You do not have permission to do this");
    }
}
