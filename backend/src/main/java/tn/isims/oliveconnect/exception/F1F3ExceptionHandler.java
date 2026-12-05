package tn.isims.oliveconnect.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tn.isims.oliveconnect.controller.AlerteController;
import tn.isims.oliveconnect.controller.CollecteController;
import tn.isims.oliveconnect.controller.DemandeRecolteController;
import tn.isims.oliveconnect.controller.NotificationController;
import tn.isims.oliveconnect.controller.PressoirController;
import tn.isims.oliveconnect.controller.ReceptionPressoirController;
import tn.isims.oliveconnect.controller.RessourceController;
import tn.isims.oliveconnect.controller.TourneeController;
import tn.isims.oliveconnect.controller.VarieteController;
import tn.isims.oliveconnect.controller.VergerController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice(assignableTypes = {
        DemandeRecolteController.class,
        VergerController.class,
        VarieteController.class,
        CollecteController.class,
        PressoirController.class,
        ReceptionPressoirController.class,
        RessourceController.class,
        TourneeController.class,
        NotificationController.class,
        AlerteController.class
})
public class F1F3ExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), req, null);
    }

    @ExceptionHandler({ForbiddenOperationException.class, AccessDeniedException.class})
    public ResponseEntity<ApiErrorResponse> handleForbidden(RuntimeException ex, HttpServletRequest req) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage(), req, null);
    }

    @ExceptionHandler({ConflictException.class, DuplicateKeyException.class})
    public ResponseEntity<ApiErrorResponse> handleConflict(RuntimeException ex, HttpServletRequest req) {
        String message = ex.getMessage();
        if (ex instanceof DuplicateKeyException) {
            if (message != null && message.contains("parcelles.code")) {
                message = "Ce code de parcelle est deja utilise par un autre verger";
            } else {
                message = "Conflit d'unicite sur le code saisi";
            }
        }
        return build(HttpStatus.CONFLICT, message, req, null);
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessValidation(BusinessValidationException ex, HttpServletRequest req) {
        return build(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage(), req, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleBeanValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> details = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            details.putIfAbsent(err.getField(), err.getDefaultMessage());
        }
        return build(HttpStatus.UNPROCESSABLE_CONTENT, "Donnees invalides", req, details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST, "Format de requete JSON invalide", req, null);
    }

    private ResponseEntity<ApiErrorResponse> build(
            HttpStatus status, String message, HttpServletRequest req, Map<String, String> details) {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                req.getRequestURI(),
                details
        );
        return ResponseEntity.status(status).body(body);
    }
}
