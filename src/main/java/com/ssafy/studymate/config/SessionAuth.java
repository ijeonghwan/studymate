package com.ssafy.studymate.config;
import com.ssafy.studymate.common.ApiException;
import jakarta.servlet.http.*;
import java.util.UUID;

public final class SessionAuth {
    public static final String MEMBER="memberId", CSRF="csrfToken";
    private SessionAuth() {}
    public static long memberId(HttpServletRequest req) {
        HttpSession s=req.getSession(false);
        if(s==null || !(s.getAttribute(MEMBER) instanceof Long id)) throw ApiException.unauthorized();
        return id;
    }
    public static String csrf(HttpSession session) {
        if(session.getAttribute(CSRF)==null) session.setAttribute(CSRF,UUID.randomUUID().toString());
        return (String)session.getAttribute(CSRF);
    }
}
