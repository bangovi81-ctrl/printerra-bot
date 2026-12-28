package com.dtf.bot.printerra.notifications.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.dao.DataAccessException;

@RestControllerAdvice
public class NotificationsExceptionHandler {
    @ExceptionHandler(InvalidNotificationException.class)
    public ResponseEntity<ProblemDetail> invalid(InvalidNotificationException ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_EVENT", ex.getMessage());
    }
    @ExceptionHandler(NotificationConflictException.class)
    public ResponseEntity<ProblemDetail> conflict(NotificationConflictException ex) {
        return problem(HttpStatus.CONFLICT, "EVENT_ID_CONFLICT", ex.getMessage());
    }
    @ExceptionHandler(NotificationNotFoundException.class)
    public ResponseEntity<ProblemDetail> missing(NotificationNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", ex.getMessage());
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> malformed(Exception ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Некорректные данные запроса");
    }
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ProblemDetail> unavailable(DataAccessException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "QUEUE_UNAVAILABLE", "Очередь уведомлений недоступна");
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String message) {
        var detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setTitle(code);
        detail.setProperty("code", code);
        return ResponseEntity.status(status).body(detail);
    }
}
