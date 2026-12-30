package id.training.bni.sesi2;

import java.io.IOException;

import id.training.bni.sesi2.todo.TodoNotFoundException;
import id.training.bni.sesi2.upload.InvalidUploadException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiErrors extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiErrors.class);

    @ExceptionHandler(TodoNotFoundException.class)
    ProblemDetail notFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Todo tidak ditemukan.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ProblemDetail> unauthorized() {
        var error = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Kredensial tidak valid.");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).header(HttpHeaders.CACHE_CONTROL, "no-store").body(error);
    }

    @ExceptionHandler(InvalidUploadException.class)
    ProblemDetail invalidUpload() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "File PNG kosong, rusak, atau terlalu besar.");
    }

    @ExceptionHandler(IOException.class)
    ProblemDetail storageError() {
        LOG.error("event=upload_storage_failed");
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "File tidak dapat disimpan.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return response(ex, headers, status, request, "Input tidak valid.");
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return response(ex, headers, status, request, "JSON tidak valid atau memuat field yang tidak dikenal.");
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return response(ex, headers, status, request, "Ukuran upload melebihi batas.");
    }

    private ResponseEntity<Object> response(Exception ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request, String detail) {
        return handleExceptionInternal(ex, ProblemDetail.forStatusAndDetail(status, detail), headers, status, request);
    }
}
