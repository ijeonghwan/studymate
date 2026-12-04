package com.ssafy.studymate.dto;
import com.ssafy.studymate.domain.Models;
import java.time.*;
import java.util.*;

public final class Responses {
    private Responses() {}
    public record Member(Long id,String username,String nickname,int dailyGoalMinutes,LocalDateTime createdAt) {
        public static Member of(Models.Member m) { return new Member(m.id,m.username,m.nickname,m.dailyGoalMinutes,m.createdAt); }
    }
    public record Subject(Long id,String name,String description) {
        public static Subject of(Models.Subject s) { return new Subject(s.id,s.name,s.description); }
    }
    public record Study(Long id,Long subjectId,String subjectName,LocalDate studyDate,int minutes,int focusLevel,String memo,LocalDateTime createdAt) {
        public static Study of(Models.StudyRecord r) { return new Study(r.id,r.subjectId,r.subjectName,r.studyDate,r.minutes,r.focusLevel,r.memo,r.createdAt); }
    }
    public record Post(Long id,Long memberId,String nickname,String title,String content,LocalDateTime createdAt) {
        public static Post of(Models.Post p) { return new Post(p.id,p.memberId,p.nickname,p.title,p.content,p.createdAt); }
    }
    public record Comment(Long id,Long postId,Long memberId,String nickname,String content,LocalDateTime createdAt) {
        public static Comment of(Models.Comment c) { return new Comment(c.id,c.postId,c.memberId,c.nickname,c.content,c.createdAt); }
    }
    public record Page<T>(List<T> items,int page,int size,long total) {}
    public record SubjectMinutes(Long subjectId,String subjectName,int minutes) {}
    public record Analysis(LocalDate from,LocalDate to,int days,int totalMinutes,int goalMinutes,
                           double achievementRate,int score,double averageFocus,double effectiveMinutes,
                           long activeDays,List<SubjectMinutes> bySubject,List<String> coaching) {}
    public record Csrf(String headerName,String token) {}
    public record ApiError(Instant timestamp,int status,String code,String message,String path,Map<String,String> fields) {}
}
