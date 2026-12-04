package com.ssafy.studymate.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.List;

public final class AiDtos {
    private AiDtos() {}
    public record ReviewRequest(@NotNull @PastOrPresent LocalDate from,@NotNull @PastOrPresent LocalDate to) {}
    public record PlanRequest(@NotNull @FutureOrPresent LocalDate startDate,
        @NotNull @Min(1) @Max(7) Integer days,
        @NotNull @Min(15) @Max(480) Integer dailyMinutes,
        @NotNull @Size(min=1,max=3) List<@NotNull @Positive Long> subjectIds) {}

    public record ReviewContent(@NotBlank @Size(max=1200) String summary,
        @NotNull @Size(min=2,max=2) List<@NotBlank @Size(max=300) String> strengths,
        @NotNull @Size(min=2,max=2) List<@NotBlank @Size(max=300) String> improvements,
        @NotNull @Size(min=3,max=3) List<@NotBlank @Size(max=300) String> nextActions) {}
    public record Task(@NotNull @Positive Long subjectId,@NotNull @Min(1) @Max(480) Integer minutes,
                       @NotBlank @Size(max=200) String topic) {}
    public record PlanDay(@NotNull LocalDate date,@NotNull @Size(min=1,max=6) List<@NotNull @Valid Task> tasks) {}
    public record PlanContent(@NotBlank @Size(max=1200) String summary,
                              @NotNull @Size(min=1,max=7) List<@NotNull @Valid PlanDay> days) {}
    public record Status(boolean configured,String provider,String model,String message) {}
    public record ReviewResponse(String provider,String model,Instant generatedAt,
                                  Responses.Analysis statistics,ReviewContent review) {}
    public record PlanResponse(String provider,String model,Instant generatedAt,
                                int dailyMinutes,List<Responses.Subject> subjects,PlanContent plan) {}
}
