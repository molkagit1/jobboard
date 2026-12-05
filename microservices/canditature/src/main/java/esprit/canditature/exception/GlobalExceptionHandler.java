package esprit.canditature.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ===== Erreurs métier =====

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Ressource introuvable", ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        return problem(HttpStatus.CONFLICT, "Conflit", ex.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail handleBadRequest(BadRequestException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Requête invalide", ex.getMessage());
    }

    // Champs invalides (@NotNull, @NotBlank) -> 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " : " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return problem(HttpStatus.BAD_REQUEST, "Données invalides", details);
    }

    // Filet de sécurité de la contrainte d'unicité (candidateId, jobId) -> 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        return problem(HttpStatus.CONFLICT, "Conflit",
                "Ce candidat a déjà postulé à ce job");
    }

    // ===== Erreurs de communication distante (OpenFeign) =====

    // Candidat ou job introuvable dans le microservice distant -> 404
    @ExceptionHandler(FeignException.NotFound.class)
    public ProblemDetail handleFeignNotFound(FeignException.NotFound ex) {
        return problem(HttpStatus.NOT_FOUND, "Ressource distante introuvable",
                "Le microservice distant a répondu 404 : " + ex.request().url());
    }

    // Réponse JSON illisible pour le DTO -> 502
    @ExceptionHandler(DecodeException.class)
    public ProblemDetail handleDecode(DecodeException ex) {
        return problem(HttpStatus.BAD_GATEWAY, "Réponse distante illisible",
                "La réponse du microservice distant n'a pas pu être convertie : " + ex.getMessage());
    }

    // Service arrêté / injoignable (connexion refusée, timeout) -> 503
    @ExceptionHandler(RetryableException.class)
    public ProblemDetail handleRetryable(RetryableException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible",
                "Le microservice distant est injoignable : " + ex.getMessage());
    }

    // Autres erreurs Feign (ex. service absent d'Eureka -> 503 du load balancer) -> 503
    @ExceptionHandler(FeignException.class)
    public ProblemDetail handleFeign(FeignException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible",
                "Erreur lors de l'appel au microservice distant (statut " + ex.status() + ")");
    }

    // ===== Utilitaire =====
    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        return pd;
    }
}