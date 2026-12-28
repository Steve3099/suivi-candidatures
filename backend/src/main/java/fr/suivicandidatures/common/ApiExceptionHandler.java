package fr.suivicandidatures.common;

import java.util.LinkedHashMap;
import java.util.Map;

import fr.suivicandidatures.application.ApplicationNotFoundException;
import fr.suivicandidatures.application.InvalidPeriodException;
import fr.suivicandidatures.application.NothingToExportException;
import fr.suivicandidatures.auth.EmailAlreadyUsedException;
import fr.suivicandidatures.mailbox.MailboxException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Transforme les erreurs en réponses JSON au format standard « Problem Details » (RFC 9457). */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ApplicationNotFoundException.class)
    ProblemDetail handleNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Candidature introuvable");
    }

    @ExceptionHandler(InvalidPeriodException.class)
    ProblemDetail handleInvalidPeriod() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "La date de début doit précéder la date de fin");
    }

    @ExceptionHandler(NothingToExportException.class)
    ProblemDetail handleNothingToExport() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                "Aucune candidature envoyée entre ces deux dates");
    }

    @ExceptionHandler(EmailAlreadyUsedException.class)
    ProblemDetail handleEmailAlreadyUsed() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Un compte existe déjà avec cet e-mail");
    }

    /** Pas de statut 401 : il ferait croire à l'interface que la session de l'application a expiré. */
    @ExceptionHandler(MailboxException.class)
    ProblemDetail handleMailbox(MailboxException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
    }

    /** Même message si l'e-mail est inconnu ou si le mot de passe est faux. */
    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail handleBadCredentials() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "E-mail ou mot de passe incorrect");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Certains champs sont invalides");
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }
}
