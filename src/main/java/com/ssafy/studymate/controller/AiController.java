package com.ssafy.studymate.controller;

import com.ssafy.studymate.config.SessionAuth;
import com.ssafy.studymate.dto.AiDtos.*;
import com.ssafy.studymate.service.AiCoachService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@Tag(name="04. GMS AI 학습 코치")
public class AiController {
    private final AiCoachService service;
    public AiController(AiCoachService service) { this.service=service; }
    @GetMapping("/status") @Operation(summary="AI 키 설정 여부 (로그인 필요, 키 값은 반환하지 않음)")
    public Status status() { return service.status(); }
    @PostMapping("/weekly-review") @Operation(summary="내 학습 기록 AI 분석 (1~31일, GMS 사용량 발생)")
    public ReviewResponse review(@Valid @RequestBody ReviewRequest body,HttpServletRequest req) { return service.review(SessionAuth.memberId(req),body); }
    @PostMapping("/study-plan") @Operation(summary="AI 학습 계획 생성 (1~7일, DB에 저장하지 않음)")
    public PlanResponse plan(@Valid @RequestBody PlanRequest body,HttpServletRequest req) { return service.plan(SessionAuth.memberId(req),body); }
}
