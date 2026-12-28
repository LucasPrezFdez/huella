package io.github.lucasprezfdez.huella.comun.web;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Todos los errores salen como application/problem+json. Los de validación llevan {@code errores: {campo: motivo}}. */
@RestControllerAdvice
class Errores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(Errores.class);

    @ExceptionHandler
    ProblemDetail datoNoValido(DatoNoValido e) {
        return conCampos(Map.of(e.campo(), e.getMessage()));
    }

    @ExceptionHandler
    ProblemDetail noEncontrado(NoEncontrado e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail noPermitida(OperacionNoPermitida e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    /** Dos peticiones a la vez han pasado la misma comprobación, y la base de datos ha parado la segunda. */
    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class})
    ProblemDetail conflicto(Exception e) {
        LOG.warn("Conflicto al guardar: {}", e.getClass().getSimpleName());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Otra persona acaba de cambiar estos datos. Vuelve a cargarlos.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders cabeceras,
            HttpStatusCode estado, WebRequest peticion) {
        var campos = new LinkedHashMap<String, String>();
        e.getBindingResult().getFieldErrors().forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return handleExceptionInternal(e, conCampos(campos), cabeceras, estado, peticion);
    }

    private static ProblemDetail conCampos(Map<String, String> campos) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Revisa los datos marcados.");
        problema.setProperty("errores", campos);
        return problema;
    }
}
