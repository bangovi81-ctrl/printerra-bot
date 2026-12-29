package com.dtf.bot.printerra.authorization.exception;

import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AuthorizationExceptionHandler {
    @ExceptionHandler(InvalidInitDataException.class)
    public ResponseEntity<ProblemDetail> invalidInitData(InvalidInitDataException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "INVALID_INIT_DATA", ex.getMessage());
    }

    @ExceptionHandler(InvalidAccessTokenException.class)
    public ResponseEntity<ProblemDetail> invalidToken(InvalidAccessTokenException ex) {
        ProblemDetail detail = detail(HttpStatus.UNAUTHORIZED, "INVALID_ACCESS_TOKEN", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .cacheControl(CacheControl.noStore()).body(detail);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> denied(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "ACCESS_DENIED", ex.getMessage());
    }

    @ExceptionHandler(RegistrationUnavailableException.class)
    public ResponseEntity<ProblemDetail> unavailable(RegistrationUnavailableException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "REGISTRATION_UNAVAILABLE", ex.getMessage());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ProblemDetail> invalidRequest(InvalidRequestException ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> malformedJson(HttpMessageNotReadableException ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Некорректное тело запроса");
    }

    @ExceptionHandler(AccessConflictException.class)
    public ResponseEntity<ProblemDetail> conflict(AccessConflictException ex){
        return problem(HttpStatus.CONFLICT,"ACCESS_CONFLICT",ex.getMessage());
    }

    @ExceptionHandler(AdminUserNotFoundException.class)
    public ResponseEntity<ProblemDetail> missingAdminUser(AdminUserNotFoundException ex){
        return problem(HttpStatus.NOT_FOUND,"USER_NOT_FOUND",ex.getMessage());
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(detail(status, code, message));
    }

    private static ProblemDetail detail(HttpStatus status, String code, String message) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setTitle(code);
        detail.setProperty("code", code);
        return detail;
    }
}
