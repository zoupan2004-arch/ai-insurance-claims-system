package com.insurance.user.exception;

import com.insurance.repeat.exception.RepeatSubmitException;
import javax.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({IllegalArgumentException.class, ConstraintViolationException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleBadRequest(Exception exception) {
        return buildError(exception.getMessage());
    }

    @ExceptionHandler(RepeatSubmitException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public Map<String, Object> handleRepeatSubmit(RepeatSubmitException exception) {
        return buildError(exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleValidation(MethodArgumentNotValidException exception) {
        return buildError(exception.getBindingResult().getFieldError().getDefaultMessage());
    }

    private Map<String, Object> buildError(String message) {
        Map<String, Object> result = new java.util.HashMap<String, Object>();
        result.put("success", false);
        result.put("message", message);
        return result;
    }
}
