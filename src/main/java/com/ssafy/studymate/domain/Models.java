package com.ssafy.studymate.domain;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** DB 매핑 전용 객체. API 응답에는 DTO만 사용합니다. */
public final class Models {
    private Models() {}
    public static class Member {
        public Long id; public String username; public String passwordHash;
        public String nickname; public Integer dailyGoalMinutes; public LocalDateTime createdAt;
    }
    public static class Subject {
        public Long id; public String name; public String description;
    }
    public static class StudyRecord {
        public Long id; public Long memberId; public Long subjectId; public String subjectName;
        public LocalDate studyDate; public Integer minutes; public Integer focusLevel;
        public String memo; public LocalDateTime createdAt;
    }
    public static class Post {
        public Long id; public Long memberId; public String nickname; public String title;
        public String content; public LocalDateTime createdAt;
    }
    public static class Comment {
        public Long id; public Long postId; public Long memberId; public String nickname;
        public String content; public LocalDateTime createdAt;
    }
}
