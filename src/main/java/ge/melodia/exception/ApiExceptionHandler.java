/*
 * ApiExceptionHandler.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Turns exceptions into JSON error responses for the whole REST API.
 */
package ge.melodia.exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import ge.melodia.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation
        .MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support
        .MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Centralized exception handling: every exception thrown by a
 * controller or service ends up here and becomes a JSON
 * {@link ErrorResponse} with a fitting HTTP status. (Failed logins are
 * rejected earlier, by Spring Security's filters; the classes in the
 * security package write the same JSON format for those.)
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOG =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    /* ---------- 404 Not Found ---------- */

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            ResourceNotFoundException e, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, e.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleUnknownUrl(
            NoResourceFoundException e, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "No endpoint at this URL",
                request);
    }

    /* ---------- 400 Bad Request ---------- */

    /**
     * Validation errors of {@code @Valid @RequestBody} and
     * {@code @Valid @ModelAttribute} parameters.
     *
     * @param e       exception with the field errors
     * @param request current request
     * @return 400 response listing every invalid field
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleValidation(BindException e,
            HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : e.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(),
                    error.getDefaultMessage());
        }
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request,
                fieldErrors);
    }

    @ExceptionHandler({InvalidFileException.class,
            InvalidPasswordException.class})
    public ResponseEntity<ErrorResponse> handleInvalidInput(
            RuntimeException e, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage(), request);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> handleBadParameter(Exception e,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Invalid request: "
                + e.getMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException e, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST,
                "Request body is missing or is not valid JSON", request);
    }

    /**
     * Thrown when the "sort" parameter names a field that does not
     * exist, for example {@code ?sort=nonsense,asc}.
     *
     * @param e       the exception
     * @param request current request
     * @return 400 response
     */
    @ExceptionHandler({PropertyReferenceException.class,
            InvalidDataAccessApiUsageException.class})
    public ResponseEntity<ErrorResponse> handleBadSort(Exception e,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST,
                "Invalid sort or filter parameter", request);
    }

    /* ---------- 401 / 403 ---------- */

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleUnauthenticated(
            AuthenticationException e, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "Authentication required",
                request);
    }

    /* Thrown by services, e.g. when changing someone else's playlist. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(
            AccessDeniedException e, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, e.getMessage(), request);
    }

    /* ---------- 405, 409, 413, 415 ---------- */

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleWrongMethod(
            HttpRequestMethodNotSupportedException e,
            HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, e.getMessage(), request);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(
            DuplicateResourceException e, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, e.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(
            DataIntegrityViolationException e, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT,
                "The operation conflicts with existing data", request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleTooLarge(
            MaxUploadSizeExceededException e, HttpServletRequest request) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE,
                "File is too large (maximum 20 MB)", request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaType(
            HttpMediaTypeNotSupportedException e,
            HttpServletRequest request) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Content type not supported: send JSON "
                + "(or multipart/form-data for uploads)", request);
    }

    /* ---------- 500 ---------- */

    @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<ErrorResponse> handleStorage(
            FileStorageException e, HttpServletRequest request) {
        LOG.error("File storage error", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage(),
                request);
    }

    /**
     * Last resort for anything unexpected. The details are logged but
     * not sent to the client, so internal information does not leak.
     *
     * @param e       the exception
     * @param request current request
     * @return 500 response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception e,
            HttpServletRequest request) {
        LOG.error("Unexpected error on " + request.getRequestURI(), e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred", request);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status,
            String message, HttpServletRequest request) {
        return build(status, message, request, Map.of());
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status,
            String message, HttpServletRequest request,
            Map<String, String> fieldErrors) {
        ErrorResponse body = new ErrorResponse(LocalDateTime.now(),
                status.value(), status.getReasonPhrase(), message,
                request.getRequestURI(), fieldErrors);
        return ResponseEntity.status(status).body(body);
    }
}
