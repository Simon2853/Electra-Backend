package com.electra.protocolos.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Convierte las excepciones en respuestas JSON con el código HTTP correcto. */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ErrorNegocio.class)
    public ResponseEntity<RespuestaError> negocio(ErrorNegocio e) {
        String mensaje = e.getMessage() == null ? "" : e.getMessage();
        return ResponseEntity.status(e.getEstado()).body(new RespuestaError(e.getEstado().value(), mensaje));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespuestaError> validacion(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError error : e.getBindingResult().getFieldErrors()) {
            String mensaje = error.getDefaultMessage() == null ? "Valor inválido" : error.getDefaultMessage();
            campos.putIfAbsent(error.getField(), mensaje);
        }
        return ResponseEntity.badRequest()
                .body(new RespuestaError(HttpStatus.BAD_REQUEST.value(), "Datos inválidos", campos));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<RespuestaError> faltaParametro(MissingServletRequestParameterException e) {
        return ResponseEntity.badRequest()
                .body(new RespuestaError(HttpStatus.BAD_REQUEST.value(), "Falta el parámetro " + e.getParameterName()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespuestaError> cuerpoIlegible(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest()
                .body(new RespuestaError(HttpStatus.BAD_REQUEST.value(), "El cuerpo de la solicitud no es un JSON válido"));
    }
}
