package com.ssafy.studymate.common;
import org.springframework.http.HttpStatus;
public class ApiException extends RuntimeException {
    public final HttpStatus status;
    public final String code;
    public ApiException(HttpStatus status,String code,String message) { super(message); this.status=status; this.code=code; }
    public static ApiException notFound(String message) { return new ApiException(HttpStatus.NOT_FOUND,"NOT_FOUND",message); }
    public static ApiException badRequest(String message) { return new ApiException(HttpStatus.BAD_REQUEST,"BAD_REQUEST",message); }
    public static ApiException forbidden() { return new ApiException(HttpStatus.FORBIDDEN,"FORBIDDEN","본인의 데이터만 변경하거나 조회할 수 있습니다."); }
    public static ApiException unauthorized() { return new ApiException(HttpStatus.UNAUTHORIZED,"UNAUTHORIZED","로그인이 필요합니다."); }
}
