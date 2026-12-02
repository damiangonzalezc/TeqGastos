package cl.duoc.teqgastos.usuarios.controller;

import cl.duoc.teqgastos.usuarios.dto.Dtos.ErrorResponse;
import cl.duoc.teqgastos.usuarios.service.Excepciones;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Convierte las excepciones en respuestas JSON con un mensaje claro para la app. */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(Excepciones.NoEncontrado.class)
    public ResponseEntity<ErrorResponse> noEncontrado(Excepciones.NoEncontrado e) {
        return respuesta(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(Excepciones.Conflicto.class)
    public ResponseEntity<ErrorResponse> conflicto(Excepciones.Conflicto e) {
        return respuesta(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(Excepciones.NoAutorizado.class)
    public ResponseEntity<ErrorResponse> noAutorizado(Excepciones.NoAutorizado e) {
        return respuesta(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(Excepciones.DatoInvalido.class)
    public ResponseEntity<ErrorResponse> invalido(Excepciones.DatoInvalido e) {
        return respuesta(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validacion(MethodArgumentNotValidException e) {
        String mensaje = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getDefaultMessage())
                .findFirst().orElse("Datos inválidos");
        return respuesta(HttpStatus.BAD_REQUEST, mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> ilegible(HttpMessageNotReadableException e) {
        return respuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es válido");
    }

    private ResponseEntity<ErrorResponse> respuesta(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), mensaje));
    }
}
