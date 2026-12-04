package com.ssafy.studymate.controller;
import com.ssafy.studymate.config.SessionAuth;
import com.ssafy.studymate.dto.*;
import com.ssafy.studymate.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name="02. 학습 기록 및 분석")
public class StudyController {
    private final StudyService service;
    private final AnalysisService analysis;
    public StudyController(StudyService service,AnalysisService analysis) { this.service=service; this.analysis=analysis; }
    @GetMapping("/subjects") @Operation(summary="학습 과목 목록 (공개)")
    public List<Responses.Subject> subjects() { return service.subjects(); }
    @GetMapping("/study-records") @Operation(summary="내 학습 기록 목록 (날짜 필터·페이지)")
    public Responses.Page<Responses.Study> list(@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,HttpServletRequest req) {
        return service.list(SessionAuth.memberId(req),from,to,page,size);
    }
    @GetMapping("/study-records/{id}") @Operation(summary="내 학습 기록 상세")
    public Responses.Study detail(@PathVariable long id,HttpServletRequest req) { return service.detail(id,SessionAuth.memberId(req)); }
    @PostMapping("/study-records") @Operation(summary="학습 기록 작성")
    public ResponseEntity<Responses.Study> create(@Valid @RequestBody Requests.Study body,HttpServletRequest req) {
        Responses.Study r=service.create(SessionAuth.memberId(req),body);
        return ResponseEntity.created(URI.create("/api/study-records/"+r.id())).body(r);
    }
    @PutMapping("/study-records/{id}") @Operation(summary="내 학습 기록 수정")
    public Responses.Study update(@PathVariable long id,@Valid @RequestBody Requests.Study body,HttpServletRequest req) { return service.update(id,SessionAuth.memberId(req),body); }
    @DeleteMapping("/study-records/{id}") @Operation(summary="내 학습 기록 삭제")
    public ResponseEntity<Void> delete(@PathVariable long id,HttpServletRequest req) { service.delete(id,SessionAuth.memberId(req)); return ResponseEntity.noContent().build(); }
    @GetMapping("/study-analysis") @Operation(summary="기간별 학습 분석 (최대 366일)")
    public Responses.Analysis analyze(@RequestParam LocalDate from,@RequestParam LocalDate to,HttpServletRequest req) { return analysis.analyze(SessionAuth.memberId(req),from,to); }
}
