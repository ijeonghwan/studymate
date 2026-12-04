package com.ssafy.studymate.service;

import com.ssafy.studymate.common.ApiException;
import com.ssafy.studymate.config.AiProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.time.*;
import java.util.*;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;

/** 단일 서버용 회원별 rolling-minute 제한 및 전체 동시 요청 제한. */
@Component
public class AiRequestLimiter {
    private final Map<Long,Deque<Instant>> calls=new HashMap<>();
    private final int perMinute;
    private final Semaphore slots;
    private final Clock clock;
    @org.springframework.beans.factory.annotation.Autowired
    public AiRequestLimiter(AiProperties p) { this(p,Clock.systemUTC()); }
    AiRequestLimiter(AiProperties p,Clock clock) {
        this.perMinute=p.requestsPerMinute(); this.slots=new Semaphore(p.maxConcurrentRequests()); this.clock=clock;
    }
    public <T> T execute(long memberId,Supplier<T> operation) {
        if(!slots.tryAcquire()) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"AI_BUSY","AI 요청이 처리 중입니다. 잠시 후 다시 시도해 주세요.");
        try { reserve(memberId); return operation.get(); }
        finally { slots.release(); }
    }
    private synchronized void reserve(long memberId) {
        Instant now=clock.instant(),cutoff=now.minusSeconds(60);
        calls.entrySet().removeIf(e->{e.getValue().removeIf(t->!t.isAfter(cutoff));return e.getValue().isEmpty();});
        Deque<Instant> times=calls.computeIfAbsent(memberId,id->new ArrayDeque<>());
        if(times.size()>=perMinute) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"AI_RATE_LIMITED","회원별 AI 호출 제한에 도달했습니다. 1분 후 다시 시도해 주세요.");
        times.addLast(now);
    }
}
