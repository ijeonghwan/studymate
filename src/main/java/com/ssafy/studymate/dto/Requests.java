package com.ssafy.studymate.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public final class Requests {
    private Requests() {}
    public record Signup(
        @NotBlank @Pattern(regexp="[a-zA-Z0-9_]{4,30}") String username,
        @NotBlank @Size(min=8,max=64) String password,
        @NotBlank @Size(max=40) String nickname,
        @NotNull @Min(1) @Max(1440) Integer dailyGoalMinutes) {}
    public record Login(@NotBlank @Size(max=30) String username,
                        @NotBlank @Size(max=64) String password) {}
    public record Profile(@NotBlank @Size(max=40) String nickname,
                          @NotNull @Min(1) @Max(1440) Integer dailyGoalMinutes) {}
    public record Study(@NotNull @Positive Long subjectId,
                        @NotNull @PastOrPresent LocalDate studyDate,
                        @NotNull @Min(1) @Max(1440) Integer minutes,
                        @NotNull @Min(1) @Max(5) Integer focusLevel,
                        @NotNull @Size(max=1000) String memo) {}
    public record Post(@NotBlank @Size(max=120) String title,
                       @NotBlank @Size(max=5000) String content) {}
    public record Comment(@NotBlank @Size(max=1000) String content) {}
}
