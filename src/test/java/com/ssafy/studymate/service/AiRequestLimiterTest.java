package com.ssafy.studymate.service;

import com.ssafy.studymate.common.ApiException;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class AiRequestLimiterTest {
    static class MutableClock extends Clock {
        Instant now=Instant.parse("2026-01-01T00:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }
    @Test void countsPerMemberAndExpiresAfterMinute() {
        MutableClock clock=new MutableClock();
        AiRequestLimiter limiter=new AiRequestLimiter(GmsResponsesClientTest.properties("test",1,2),clock);
        assertEquals("ok",limiter.execute(1,()->"ok"));
        assertEquals("AI_RATE_LIMITED",assertThrows(ApiException.class,()->limiter.execute(1,()->"no")).code);
        assertEquals("ok",limiter.execute(2,()->"ok"));
        clock.now=clock.now.plusSeconds(60);
        assertEquals("again",limiter.execute(1,()->"again"));
    }
    @Test void releasesSlotsAfterFailureAndRejectsConcurrentRequests() {
        AiRequestLimiter limiter=new AiRequestLimiter(GmsResponsesClientTest.properties("test",5,1));
        assertThrows(IllegalStateException.class,()->limiter.execute(1,()->{throw new IllegalStateException();}));
        limiter.execute(1,()->{
            assertEquals("AI_BUSY",assertThrows(ApiException.class,()->limiter.execute(2,()->"no")).code);
            return "ok";
        });
        assertEquals("ok",limiter.execute(2,()->"ok"));
    }
}
