package com.dtf.bot.printerra.orders.exception;

import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class OrdersExceptionHandler {
    @ExceptionHandler(InvalidOrderException.class)
    public ResponseEntity<ProblemDetail> invalid(InvalidOrderException ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_ORDER", ex.getMessage());
    }

    @ExceptionHandler({OrderAlreadyExistsException.class, OrderConflictException.class})
    public ResponseEntity<ProblemDetail> conflict(RuntimeException ex) {
        return problem(HttpStatus.CONFLICT, "ORDER_CONFLICT", ex.getMessage());
    }

    @ExceptionHandler({OrderNotFoundException.class, FileNotFoundException.class})
    public ResponseEntity<ProblemDetail> missing(RuntimeException ex) {
        return problem(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> denied(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "ACCESS_DENIED", ex.getMessage());
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ProblemDetail> invalidToken(InvalidTokenException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
        detail.setProperty("code", "INVALID_ACCESS_TOKEN");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .cacheControl(CacheControl.noStore()).body(detail);
    }

    @ExceptionHandler(RegistrationUnavailableException.class)
    public ResponseEntity<ProblemDetail> registration(RegistrationUnavailableException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "REGISTRATION_UNAVAILABLE", ex.getMessage());
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ProblemDetail> database(DataAccessException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE", "База заказов недоступна");
    }

    @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<ProblemDetail> storage(FileStorageException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "STORAGE_UNAVAILABLE", ex.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> large(MaxUploadSizeExceededException ex) {
        return problem(HttpStatus.valueOf(413), "UPLOAD_TOO_LARGE", "Превышен лимит загрузки");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class, MissingServletRequestPartException.class})
    public ResponseEntity<ProblemDetail> malformed(Exception ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Некорректные данные запроса");
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String message) {
        var detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setTitle(code);
        detail.setProperty("code", code);
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(detail);
    }
}
