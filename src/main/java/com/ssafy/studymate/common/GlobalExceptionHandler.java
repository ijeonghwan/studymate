package com.ssafy.studymate.common;
import com.ssafy.studymate.dto.Responses.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.*;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import java.time.Instant;
import java.util.*;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log=LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private ResponseEntity<ApiError> error(int status,String code,String message,Map<String,String> fields,HttpServletRequest req) {
        return ResponseEntity.status(status).body(new ApiError(Instant.now(),status,code,message,req.getRequestURI(),fields));
    }
    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> api(ApiException e,HttpServletRequest r) { return error(e.status.value(),e.code,e.getMessage(),Map.of(),r); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException e,HttpServletRequest r) {
        Map<String,String> fields=new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f->fields.putIfAbsent(f.getField(),f.getDefaultMessage()));
        return error(400,"VALIDATION_ERROR","입력값을 확인해 주세요.",fields,r);
    }
    @ExceptionHandler({ConstraintViolationException.class,MethodArgumentTypeMismatchException.class,
        HttpMessageNotReadableException.class,MissingServletRequestParameterException.class})
    ResponseEntity<ApiError> bad(Exception e,HttpServletRequest r) { return error(400,"BAD_REQUEST","요청 값이나 날짜 형식을 확인해 주세요.",Map.of(),r); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> conflict(Exception e,HttpServletRequest r) { return error(409,"CONFLICT","이미 존재하거나 다른 데이터와 충돌하는 요청입니다.",Map.of(),r); }
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> missing(Exception e,HttpServletRequest r) { return error(404,"NOT_FOUND","요청한 경로가 없습니다.",Map.of(),r); }
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> method(Exception e,HttpServletRequest r) { return error(405,"METHOD_NOT_ALLOWED","지원하지 않는 HTTP 메서드입니다.",Map.of(),r); }
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> media(Exception e,HttpServletRequest r) { return error(415,"UNSUPPORTED_MEDIA_TYPE","Content-Type: application/json을 사용해 주세요.",Map.of(),r); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> other(Exception e,HttpServletRequest r) {
        log.error("Unhandled API error at {}",r.getRequestURI(),e);
        return error(500,"INTERNAL_ERROR","서버 처리 중 오류가 발생했습니다.",Map.of(),r);
    }
}
