package app.slotly.shared;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduit les exceptions en réponses HTTP au format ProblemDetail, pour tous les contrôleurs.
 * La classe parente gère déjà les erreurs de Spring MVC (validation, JSON illisible...).
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail handleNotFound(NotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail handleConflict(ConflictException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    // Filet de sécurité : une contrainte SQL a refusé l'écriture (ex. deux créations
    // simultanées avec le même slug). On ne renvoie pas le message SQL au client.
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrity(DataIntegrityViolationException e) {
        logger.warn("Contrainte SQL violée", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "L'opération est en conflit avec les données existantes");
    }
}
