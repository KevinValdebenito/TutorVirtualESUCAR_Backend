package cl.duoc.tutorvirtual.usuarios.exception;

import cl.duoc.tutorvirtual.usuarios.dto.ApiErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ApiErrorResponse> manejarNoEncontrado(RecursoNoEncontradoException ex) {
        return responder(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage(), Map.of());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ApiErrorResponse> manejarReglaNegocio(ReglaNegocioException ex) {
        return responder(HttpStatus.BAD_REQUEST, "Error de validación de negocio", ex.getMessage(), Map.of());
    }

    @ExceptionHandler(AutenticacionException.class)
    public ResponseEntity<ApiErrorResponse> manejarAutenticacion(AutenticacionException ex) {
        return responder(HttpStatus.UNAUTHORIZED, "Credenciales inválidas", ex.getMessage(), Map.of());
    }

    @ExceptionHandler(LimiteSolicitudesException.class)
    public ResponseEntity<ApiErrorResponse> manejarLimiteSolicitudes(LimiteSolicitudesException ex) {
        return responder(HttpStatus.TOO_MANY_REQUESTS, "Demasiadas solicitudes", ex.getMessage(), Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> manejarValidaciones(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.put(error.getField(), error.getDefaultMessage());
        }
        return responder(HttpStatus.BAD_REQUEST, "Datos de entrada inválidos",
                "Revise los campos marcados en la solicitud.", errores);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> manejarJsonInvalido(HttpMessageNotReadableException ex) {
        return responder(HttpStatus.BAD_REQUEST, "Formato JSON inválido",
                "El cuerpo de la solicitud no tiene un formato válido o contiene valores fuera de catálogo.", Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> manejarErrorGeneral(Exception ex) {
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                "Ocurrió un error inesperado al procesar la solicitud.", Map.of());
    }

    private ResponseEntity<ApiErrorResponse> responder(
            HttpStatus status, String error, String mensaje, Map<String, String> detalles) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(
                Instant.now(),
                status.value(),
                error,
                mensaje,
                detalles
        ));
    }
}
