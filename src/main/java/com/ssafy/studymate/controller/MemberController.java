package com.ssafy.studymate.controller;
import com.ssafy.studymate.config.SessionAuth;
import com.ssafy.studymate.dto.*;
import com.ssafy.studymate.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@RequestMapping("/api")
@Tag(name="01. 회원 및 인증")
public class MemberController {
    private final MemberService service;
    public MemberController(MemberService service) { this.service=service; }
    @GetMapping("/auth/csrf") @Operation(summary="CSRF 토큰 발급 (먼저 실행)")
    public Responses.Csrf csrf(HttpServletRequest req) { return new Responses.Csrf("X-CSRF-TOKEN",SessionAuth.csrf(req.getSession(true))); }
    @PostMapping("/members") @Operation(summary="회원가입")
    public ResponseEntity<Responses.Member> signup(@Valid @RequestBody Requests.Signup body) {
        return ResponseEntity.created(URI.create("/api/members/me")).body(service.signup(body));
    }
    @PostMapping("/auth/login") @Operation(summary="세션 로그인")
    public Responses.Member login(@Valid @RequestBody Requests.Login body,HttpServletRequest req) {
        Responses.Member member=service.login(body);
        req.changeSessionId(); // CSRF 단계에서 생성된 세션의 ID를 교체해 세션 고정을 방지합니다.
        req.getSession().setAttribute(SessionAuth.MEMBER,member.id()); return member;
    }
    @PostMapping("/auth/logout") @Operation(summary="로그아웃 및 세션 종료")
    public ResponseEntity<Void> logout(HttpServletRequest req) { req.getSession().invalidate(); return ResponseEntity.noContent().build(); }
    @GetMapping("/members/me") @Operation(summary="내 프로필 조회")
    public Responses.Member me(HttpServletRequest req) { return service.me(SessionAuth.memberId(req)); }
    @PutMapping("/members/me") @Operation(summary="닉네임 및 일일 목표 수정")
    public Responses.Member update(@Valid @RequestBody Requests.Profile body,HttpServletRequest req) { return service.update(SessionAuth.memberId(req),body); }
    @DeleteMapping("/members/me") @Operation(summary="회원 탈퇴 (본인 기록·글·댓글 삭제)")
    public ResponseEntity<Void> delete(HttpServletRequest req) { service.delete(SessionAuth.memberId(req)); req.getSession().invalidate(); return ResponseEntity.noContent().build(); }
}
