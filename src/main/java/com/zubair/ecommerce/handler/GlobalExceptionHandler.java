package com.zubair.ecommerce.handler;


import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import com.zubair.ecommerce.exception.IncorrectPasswordException;
import com.zubair.ecommerce.service.MessageService;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartHttpServletRequest;


import org.springframework.security.core.AuthenticationException;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@RestControllerAdvice /* Provides centralized exception handling with response-body serialization. Serialization: Java Object → JSON, Deserialization: JSON → Java Object*/
public class GlobalExceptionHandler {

    private final MessageService messageService;

    @ExceptionHandler(ApiException.class) /* @ExceptionHandler tells spring whenever this particular type of exception occurs during request processing, use the following method to handle it. */
    public ResponseEntity<ApiResponseDTO> handleApiException(ApiException exception)
    {
        return ResponseEntity
                .status(exception.getStatus())
                .body(new ApiResponseDTO(
                        exception.getMessage(),
                        exception.getStatus()
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class) /* This method handles validation failures that occur when the client provides invalid request data. eg. RegisterRequestDTO failure */
    public ResponseEntity<ApiResponseDTO> handleValidationException(
            MethodArgumentNotValidException exception )
    {
        String message = exception.getBindingResult() /* It contains details about the errors that occurred while binding or validating the object. */
                .getFieldErrors() /* A FieldError is a Spring class representing an error associated with a specific field. */
                .stream()
                .map(error ->
                        error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        return ResponseEntity
                .badRequest()
                .body(new ApiResponseDTO(message, 400));
    }

    @ExceptionHandler(DataIntegrityViolationException.class) /* This method handles exceptions related to database integrity. */
    public ResponseEntity<ApiResponseDTO> handleDataConflict(DataIntegrityViolationException exception)
    {
        return ResponseEntity
                .status(409)
                .body(new ApiResponseDTO(
                        messageService.get("common.data-conflict"),
                        409
                ));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponseDTO> handleAuthenticationException(
            AuthenticationException exception
    ) {
        String key = "auth.failed";

        if (exception instanceof IncorrectPasswordException) {
            key = "auth.password-incorrect";
        } else if (exception instanceof DisabledException) {
            key = "auth.account-disabled";
        } else if (exception instanceof LockedException) {
            key = "auth.account-locked";
        } else if (exception instanceof AccountExpiredException) {
            key = "auth.account-expired";
        } else if (exception instanceof CredentialsExpiredException) {
            key = "auth.credentials-expired";
        }

        return ResponseEntity.status(401)
                .body(new ApiResponseDTO(messageService.get(key), 401));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponseDTO> handleUnreadableRequest(
            HttpMessageNotReadableException exception
    ) {
        return ResponseEntity.badRequest()
                .body(new ApiResponseDTO(
                        messageService.get("validation.request.invalid"),
                        400
                ));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponseDTO> handleUploadSizeExceeded(
            MaxUploadSizeExceededException exception
    ) {
        return ResponseEntity.status(413)
                .body(new ApiResponseDTO(
                        "Upload exceeds the allowed size. "
                                + "Each image must not exceed 5 MB.",
                        413
                ));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponseDTO> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception,
            HttpServletRequest request
    ) {
        log.warn(
                "HTTP 415: method={}, path={}, requestContentType={}, "
                        + "rejectedContentType={}, supportedTypes={}, "
                        + "contentLength={}, dispatcherType={}",
                request.getMethod(),
                request.getRequestURI(),
                request.getContentType(),
                exception.getContentType(),
                exception.getSupportedMediaTypes(),
                request.getContentLengthLong(),
                request.getDispatcherType()
        );

        log.debug(
                "Request multipart wrapper detected: {}",
                request instanceof MultipartHttpServletRequest
        );

        if (request instanceof MultipartHttpServletRequest multipart) {
            try {
                log.debug(
                        "Variation JSON part content type: {}",
                        multipart.getMultipartContentType("data")
                );

                multipart.getMultiFileMap().forEach((partName, files) -> {
                    log.debug(
                            "Multipart file part: name={}, fileCount={}",
                            partName,
                            files.size()
                    );

                    files.forEach(file ->
                            log.debug(
                                    "Multipart file details: partName={}, "
                                            + "contentType={}, sizeBytes={}, empty={}",
                                    partName,
                                    file.getContentType(),
                                    file.getSize(),
                                    file.isEmpty()
                            )
                    );
                });

            } catch (RuntimeException inspectionFailure) {
                log.debug(
                        "Could not inspect multipart request metadata",
                        inspectionFailure
                );
            }
        }

        log.debug("Unsupported media type stack trace", exception);

        String contentType = exception.getContentType() == null
                ? "not specified"
                : exception.getContentType().toString();

        return ResponseEntity.status(415)
                .body(new ApiResponseDTO(
                        "Unsupported Content-Type: " + contentType
                                + ". Supported types: "
                                + exception.getSupportedMediaTypes(),
                        415
                ));
    }
}
