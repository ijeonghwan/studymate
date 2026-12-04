package com.ssafy.studymate.config;
import com.ssafy.studymate.common.ApiException;
import com.ssafy.studymate.mapper.MemberMapper;
import jakarta.servlet.http.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final MemberMapper members;
    public AuthInterceptor(MemberMapper members) { this.members=members; }
    @Override public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler) {
        String method=req.getMethod(),path=req.getRequestURI().substring(req.getContextPath().length());
        res.setHeader("Cache-Control","no-store");
        if(method.equals("OPTIONS")) return true;
        boolean publicRequest=(method.equals("GET") && Set.of("/api/auth/csrf","/api/subjects").contains(path))
            || (method.equals("POST") && Set.of("/api/members","/api/auth/login").contains(path));
        if(!publicRequest) {
            long id=SessionAuth.memberId(req);
            if(members.findById(id)==null) { req.getSession().invalidate(); throw ApiException.unauthorized(); }
        }
        if(!Set.of("GET","HEAD","OPTIONS").contains(method)) {
            HttpSession session=req.getSession(false);
            String expected=session==null?null:(String)session.getAttribute(SessionAuth.CSRF);
            String actual=req.getHeader("X-CSRF-TOKEN");
            if(expected==null || actual==null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),actual.getBytes(StandardCharsets.UTF_8)))
                throw new ApiException(HttpStatus.FORBIDDEN,"CSRF_INVALID","GET /api/auth/csrf의 토큰을 X-CSRF-TOKEN 헤더로 보내 주세요.");
        }
        return true;
    }
}
