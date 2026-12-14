package com.workshop.repair.infrastructure.web;

import com.workshop.repair.domain.ErrorCode;
import com.workshop.repair.domain.WorkshopException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(WorkshopException.class)
    public ProblemDetail handleWorkshopException(
            WorkshopException exception
    ) {
        HttpStatus status = switch (exception.getCode()) {
            case INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case TICKET_NOT_FOUND,
                 TECHNICIAN_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_TRANSITION -> HttpStatus.CONFLICT;
            case REPORT_EXPORT_FAILED ->
                    HttpStatus.INTERNAL_SERVER_ERROR;
        };

        return createProblem(
                status,
                exception.getCode(),
                exception.getMessage()
        );
    }

    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ProblemDetail handleInvalidRequest(
            Exception exception
    ) {
        return createProblem(
                HttpStatus.BAD_REQUEST,
                ErrorCode.INVALID_REQUEST,
                "Invalid request data"
        );
    }

    private ProblemDetail createProblem(
            HttpStatus status,
            ErrorCode code,
            String message
    ) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        status,
                        message
                );

        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", code.name());

        return problem;
    }
}
