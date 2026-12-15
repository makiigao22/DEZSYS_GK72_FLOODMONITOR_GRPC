
package com.example.floodmonitor.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class ApiExceptionHandler
        extends ResponseEntityExceptionHandler {

    // Einheitliches Datenmodell für Fehlermeldungen
    public record ApiError(
            Instant timestamp,
            int status,
            String error,
            String message,
            String path
    ) {
    }

    // Allgemeine Methode zum Erstellen einer Fehlerantwort
    private ResponseEntity<Object> result(
            HttpStatusCode code,
            String message,
            String path) {

        HttpStatus status = HttpStatus.valueOf(code.value());

        ApiError error = new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path
        );

        return ResponseEntity
                .status(code)
                .body(error);
    }

    // 404 - Ressource wurde nicht gefunden
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Object> missing(
            NoSuchElementException exception,
            HttpServletRequest request) {

        return result(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                request.getRequestURI()
        );
    }

    // 400 - Ungültige Eingabe
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> bad(
            IllegalArgumentException exception,
            HttpServletRequest request) {

        return result(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                request.getRequestURI()
        );
    }

    // 409 - Konflikt, beispielsweise doppelte Stations-ID
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Object> conflict(
            IllegalStateException exception,
            HttpServletRequest request) {

        return result(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                request.getRequestURI()
        );
    }

    // Ungültige Methodenargumente behandeln
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        return result(
                status,
                "Ungültige Eingabe",
                path(request)
        );
    }

    // Falsche Parametertypen behandeln
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        return result(
                status,
                "Ungültiger Parameter: "
                        + exception.getPropertyName(),
                path(request)
        );
    }

    // Ungültigen Request-Body behandeln
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        return result(
                status,
                "Ungültiger Request-Body",
                path(request)
        );
    }

    // 406 - Gewünschtes Antwortformat nicht unterstützt
    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotAcceptable(
            HttpMediaTypeNotAcceptableException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        return result(
                status,
                "Format nicht unterstützt",
                path(request)
        );
    }

    // 415 - Request-Medientyp nicht unterstützt
    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        return result(
                status,
                "Medientyp nicht unterstützt",
                path(request)
        );
    }

    // URL-Pfad aus der WebRequest-Beschreibung lesen
    private String path(WebRequest request) {

        return request
                .getDescription(false)
                .replace("uri=", "");
    }
}
