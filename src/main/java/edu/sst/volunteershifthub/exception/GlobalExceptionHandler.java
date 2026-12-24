package edu.sst.volunteershifthub.exception;

import edu.sst.volunteershifthub.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(OrganizerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrganizerProfileNotFound(
            OrganizerProfileNotFoundException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request,
                Map.of());
    }

    @ExceptionHandler(VolunteerShiftNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVolunteerShiftNotFound(
            VolunteerShiftNotFoundException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request,
                Map.of());
    }

    @ExceptionHandler(DuplicateOrganizerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateOrganizerProfileEmail(
            DuplicateOrganizerProfileEmailException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                request,
                Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                request,
                Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();

        ex.getBindingResult().getAllErrors().forEach(error -> {

            String field = error instanceof FieldError fieldError
                    ? fieldError.getField()
                    : error.getObjectName();

            String message = error.getDefaultMessage() == null
                    ? "Invalid value"
                    : error.getDefaultMessage();

            errors.putIfAbsent(field, message);
        });

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                request,
                errors);
    }

    @ExceptionHandler({
            ConstraintViolationException.class,
            HandlerMethodValidationException.class
    })
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            Exception ex,
            HttpServletRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();

        if (ex instanceof ConstraintViolationException violationException) {

            violationException.getConstraintViolations()
                    .forEach(violation -> {

                        String propertyPath =
                                violation.getPropertyPath().toString();

                        String parameter = propertyPath.substring(
                                propertyPath.lastIndexOf('.') + 1);

                        errors.putIfAbsent(
                                parameter,
                                violation.getMessage());
                    });

        } else if (ex instanceof HandlerMethodValidationException validationException) {

            if (validationException.isForReturnValue()) {
                return catchAll(ex, request);
            }

            validationException.getParameterValidationResults()
                    .forEach(result -> {

                        String parameter = result.getMethodParameter()
                                .getParameterName();

                        if (parameter == null) {
                            parameter = "arg" + result.getMethodParameter()
                                    .getParameterIndex();
                        }

                        final String parameterName = parameter;

                        result.getResolvableErrors().forEach(error -> {

                            String message = error.getDefaultMessage() == null
                                    ? "Invalid value"
                                    : error.getDefaultMessage();

                            String field = error instanceof FieldError fieldError
                                    ? fieldError.getField()
                                    : parameterName;

                            errors.putIfAbsent(field, message);
                        });
                    });
        }

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Parameter validation failed",
                request,
                errors);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ErrorResponse> handleMalformedRequest(
            Exception ex,
            HttpServletRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();

        String message = "Malformed request";

        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {

            message = "Invalid parameter type";

            errors.put(
                    mismatch.getName(),
                    "Invalid value or type");

        } else if (ex instanceof MissingServletRequestParameterException missing) {

            message = "Required parameter is missing";

            errors.put(
                    missing.getParameterName(),
                    "Parameter is required");

        } else if (ex instanceof HttpMessageNotReadableException) {

            message = "Malformed or unreadable request body";
        }

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                message,
                request,
                errors);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {

        return buildFrameworkResponse(ex, request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request) {

        return buildFrameworkResponse(ex, request);
    }

    @ExceptionHandler(ErrorResponseException.class)
    public ResponseEntity<ErrorResponse> handleFrameworkError(
            ErrorResponseException ex,
            HttpServletRequest request) {

        return buildFrameworkResponse(ex, request);
    }

    private ResponseEntity<ErrorResponse> buildFrameworkResponse(
            org.springframework.web.ErrorResponse frameworkError,
            HttpServletRequest request) {

        int status = frameworkError.getStatusCode().value();

        HttpStatus httpStatus = HttpStatus.resolve(status);

        String message = httpStatus == null
                ? "Request failed"
                : httpStatus.getReasonPhrase();

        if (frameworkError.getStatusCode().is5xxServerError()) {
            message = "Internal server error";

            logger.error(
                    "Framework error while processing {} {}",
                    request.getMethod(),
                    request.getRequestURI(),
                    frameworkError);
        }

        ErrorResponse response = new ErrorResponse(
                status,
                message,
                request.getRequestURI(),
                Map.of());

        return ResponseEntity
                .status(frameworkError.getStatusCode())
                .headers(frameworkError.getHeaders())
                .body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(
            Exception ex,
            HttpServletRequest request) {

        logger.error(
                "Unexpected error while processing {} {}",
                request.getMethod(),
                request.getRequestURI(),
                ex);

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal server error",
                request,
                Map.of());
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            Map<String, String> errors) {

        ErrorResponse response = new ErrorResponse(
                status.value(),
                message,
                request.getRequestURI(),
                errors);

        return ResponseEntity.status(status).body(response);
    }
}
