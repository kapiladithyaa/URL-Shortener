package com.kapiladithyaa;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.DataIntegrityViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(CodeNotFoundException.class)
        public ResponseEntity<Map<String, String>> notFound(
                        CodeNotFoundException e) {

                return ResponseEntity
                                .status(HttpStatus.NOT_FOUND)
                                .body(Map.of("error", e.getMessage()));
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<Map<String, String>> badRequest(
                        IllegalArgumentException e) {

                return ResponseEntity
                                .status(HttpStatus.BAD_REQUEST)
                                .body(Map.of("error", e.getMessage()));
        }

        @ExceptionHandler(AliasTakenException.class)
        public ResponseEntity<Map<String, String>> conflict(
                        AliasTakenException e) {

                return ResponseEntity
                                .status(HttpStatus.CONFLICT)
                                .body(Map.of("error", e.getMessage()));
        }

        @ExceptionHandler(LinkExpiredException.class)
        public ResponseEntity<Map<String, String>> gone(
                        LinkExpiredException e) {

                return ResponseEntity
                                .status(HttpStatus.GONE)
                                .body(Map.of("error", e.getMessage()));
        }

        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<Map<String, String>> dataIntegrityViolation(
                        DataIntegrityViolationException e) {

                return ResponseEntity
                                .status(HttpStatus.CONFLICT)
                                .body(Map.of("error", "Alias already taken"));
        }
}