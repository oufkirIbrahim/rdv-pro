package app.slotly.shared;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import tools.jackson.core.JacksonException.Reference;
import tools.jackson.databind.DatabindException;

/**
 * Traduit les exceptions en réponses HTTP au format ProblemDetail, pour tous les contrôleurs.
 * La classe parente gère déjà les erreurs de Spring MVC (URL inconnue, méthode non permise...) ;
 * on redéfinit ses méthodes pour ajouter le nom des champs fautifs dans {@code errors}.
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

    // Une règle de validation (@NotNull, @Positive...) d'un objet @Valid n'est pas respectée.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        for (FieldError error : e.getBindingResult().getFieldErrors()) {
            // Deux règles peuvent échouer sur le même champ : on garde les deux messages.
            errors.merge(fieldName(error), error.getDefaultMessage(), (a, b) -> a + ", " + b);
        }
        return handleExceptionInternal(e, invalidFields(errors), headers, status, request);
    }

    // Le JSON n'a pas pu être converti en objet, ex. "durationMinutes": "abc".
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (e.getCause() instanceof DatabindException cause && !cause.getPath().isEmpty()) {
            Map<String, String> errors = Map.of(fieldName(cause), "valeur ou format invalide");
            return handleExceptionInternal(e, invalidFields(errors), headers, status, request);
        }
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Le corps de la requête est absent ou n'est pas un JSON valide");
        return handleExceptionInternal(e, body, headers, status, request);
    }

    private static ProblemDetail invalidFields(Map<String, String> errors) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Un ou plusieurs champs sont invalides");
        body.setProperty("errors", errors);
        return body;
    }

    // Convention : une méthode @AssertTrue isXxxValid() signale une erreur sur le champ xxx.
    private static String fieldName(FieldError error) {
        String field = error.getField();
        return field.endsWith("Valid") ? field.substring(0, field.length() - "Valid".length()) : field;
    }

    private static String fieldName(DatabindException e) {
        // Dans une liste, Jackson donne un numéro au lieu d'un nom : on garde le champ qui la contient.
        return e.getPath().stream()
                .map(Reference::getPropertyName)
                .filter(name -> name != null)
                .reduce((parent, child) -> parent + "." + child)
                .orElse("body");
    }
}
