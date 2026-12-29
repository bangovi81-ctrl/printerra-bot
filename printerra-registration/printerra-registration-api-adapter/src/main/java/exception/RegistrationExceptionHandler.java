package exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class RegistrationExceptionHandler {

    @ExceptionHandler(InvalidUserException.class)
    public ResponseEntity<ProblemDetail> handleInvalidUser(InvalidUserException ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_USER", ex.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(UserNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(UserNotAllowedException.class)
    public ResponseEntity<ProblemDetail> handleNotAllowed(UserNotAllowedException ex) {
        return problem(HttpStatus.FORBIDDEN, "USER_NOT_ALLOWED", ex.getMessage());
    }

    @ExceptionHandler(UserInactiveException.class)
    public ResponseEntity<ProblemDetail> handleInactive(UserInactiveException ex) {
        return problem(HttpStatus.FORBIDDEN, "USER_INACTIVE", ex.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> handleMalformedRequest(Exception ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Некорректные данные запроса");
    }

    @ExceptionHandler(AccessConflictException.class)
    public ResponseEntity<ProblemDetail> handleAccessConflict(AccessConflictException ex){
        return problem(HttpStatus.CONFLICT,"ACCESS_CONFLICT",ex.getMessage());
    }

    @ExceptionHandler(AccessStorageException.class)
    public ResponseEntity<ProblemDetail> handleAccessStorage(AccessStorageException ex){
        return problem(HttpStatus.SERVICE_UNAVAILABLE,"ACCESS_STORAGE_UNAVAILABLE","Хранилище прав доступа недоступно");
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String message) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setTitle(code);
        detail.setProperty("code", code);
        return ResponseEntity.status(status).body(detail);
    }
}
