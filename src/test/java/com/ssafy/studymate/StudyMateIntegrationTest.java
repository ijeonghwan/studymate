package com.ssafy.studymate;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.time.LocalDate;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudyMateIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    record Client(MockHttpSession session,String token) {}
    @BeforeEach void clean() {
        jdbc.update("DELETE FROM comments"); jdbc.update("DELETE FROM posts");
        jdbc.update("DELETE FROM study_records"); jdbc.update("DELETE FROM members");
    }
    Client csrf() throws Exception {
        MvcResult r=mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        return new Client((MockHttpSession)r.getRequest().getSession(),tree(r).get("token").asText());
    }
    JsonNode tree(MvcResult r) throws Exception { return json.readTree(r.getResponse().getContentAsString()); }
    ResultActions call(Client c,MockHttpServletRequestBuilder request,Object body) throws Exception {
        request.session(c.session()).header("X-CSRF-TOKEN",c.token());
        if(body!=null) request.contentType("application/json").content(json.writeValueAsString(body));
        return mvc.perform(request);
    }
    Client user(String name) throws Exception {
        Client c=csrf();
        call(c,post("/api/members"),Map.of("username",name,"password","password123","nickname",name,"dailyGoalMinutes",60))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.passwordHash").doesNotExist());
        call(c,post("/api/auth/login"),Map.of("username",name,"password","password123")).andExpect(status().isOk());
        return c;
    }
    Map<String,Object> study(int minutes,int focus,LocalDate date) {
        return Map.of("subjectId",1,"studyDate",date.toString(),"minutes",minutes,"focusLevel",focus,"memo","Java 학습");
    }
    long record(Client c) throws Exception {
        return tree(call(c,post("/api/study-records"),study(60,4,LocalDate.now())).andExpect(status().isCreated()).andReturn()).get("id").asLong();
    }
    @Test void memberLifecycleAndSessionRotation() throws Exception {
        Client c=csrf(); String oldId=c.session().getId();
        call(c,post("/api/members"),Map.of("username","Alice","password","password123","nickname","앨리스","dailyGoalMinutes",60)).andExpect(status().isCreated());
        call(c,post("/api/auth/login"),Map.of("username","ALICE","password","password123")).andExpect(status().isOk());
        assertNotEquals(oldId,c.session().getId());
        String hash=jdbc.queryForObject("SELECT password_hash FROM members WHERE username='alice'",String.class);
        assertNotEquals("password123",hash); assertTrue(hash.startsWith("$2"));
        call(c,get("/api/members/me"),null).andExpect(jsonPath("$.username").value("alice")).andExpect(jsonPath("$.passwordHash").doesNotExist());
        call(c,put("/api/members/me"),Map.of("nickname","새닉네임","dailyGoalMinutes",90)).andExpect(status().isOk()).andExpect(jsonPath("$.dailyGoalMinutes").value(90));
        call(c,post("/api/auth/logout"),null).andExpect(status().isNoContent());
        assertTrue(c.session().isInvalid());
        mvc.perform(get("/api/members/me")).andExpect(status().isUnauthorized());
    }
    @Test void duplicateAndFailedLogin() throws Exception {
        user("alice"); Client c=csrf();
        call(c,post("/api/members"),Map.of("username","ALICE","password","password123","nickname","Alice","dailyGoalMinutes",60)).andExpect(status().isConflict());
        call(c,post("/api/auth/login"),Map.of("username","alice","password","wrong-pass")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("LOGIN_FAILED"));
        call(c,get("/api/members/me"),null).andExpect(status().isUnauthorized());
    }
    @Test void studyCrudAndPaging() throws Exception {
        Client c=user("alice"); long id=record(c);
        call(c,get("/api/study-records/"+id),null).andExpect(status().isOk()).andExpect(jsonPath("$.subjectName").value("Java"));
        call(c,put("/api/study-records/"+id),study(90,5,LocalDate.now())).andExpect(status().isOk()).andExpect(jsonPath("$.minutes").value(90));
        call(c,get("/api/study-records?page=0&size=1"),null).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items.length()").value(1));
        call(c,get("/api/study-records?page=1&size=1"),null).andExpect(jsonPath("$.items.length()").value(0));
        call(c,get("/api/study-records?from="+LocalDate.now().minusDays(3)+"&to="+LocalDate.now().minusDays(1)),null).andExpect(jsonPath("$.total").value(0));
        call(c,delete("/api/study-records/"+id),null).andExpect(status().isNoContent());
        call(c,get("/api/study-records/"+id),null).andExpect(status().isNotFound());
    }
    @Test void recordsArePrivate() throws Exception {
        Client a=user("alice"),b=user("bobby"); long id=record(a);
        call(b,get("/api/study-records/"+id),null).andExpect(status().isForbidden());
        call(b,put("/api/study-records/"+id),study(10,1,LocalDate.now())).andExpect(status().isForbidden());
        call(b,delete("/api/study-records/"+id),null).andExpect(status().isForbidden());
        call(b,get("/api/study-records"),null).andExpect(jsonPath("$.total").value(0));
        call(b,get("/api/study-analysis?from="+LocalDate.now()+"&to="+LocalDate.now()),null).andExpect(jsonPath("$.totalMinutes").value(0));
    }
    @Test void invalidInputAndUnknownSubject() throws Exception {
        Client c=user("alice");
        call(c,post("/api/study-records"),study(0,6,LocalDate.now())).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.minutes").exists());
        call(c,post("/api/study-records"),study(10,3,LocalDate.now().plusDays(1))).andExpect(status().isBadRequest());
        call(c,post("/api/study-records"),Map.of("subjectId",9999,"studyDate",LocalDate.now().toString(),"minutes",10,"focusLevel",3,"memo","")).andExpect(status().isNotFound());
        call(c,get("/api/study-records?size=101"),null).andExpect(status().isBadRequest());
        call(c,get("/api/study-records?from=invalid"),null).andExpect(status().isBadRequest());
        mvc.perform(post("/api/study-records").session(c.session()).header("X-CSRF-TOKEN",c.token()).contentType("application/json").content("{broken"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }
    @Test void analysisUsesInclusiveRangeAndWeightedFocus() throws Exception {
        Client c=user("alice"); LocalDate today=LocalDate.now();
        call(c,post("/api/study-records"),study(120,5,today.minusDays(1))).andExpect(status().isCreated());
        call(c,post("/api/study-records"),study(30,3,today)).andExpect(status().isCreated());
        call(c,post("/api/study-records"),study(999,1,today.minusDays(3))).andExpect(status().isCreated());
        call(c,get("/api/study-analysis?from="+today.minusDays(1)+"&to="+today),null)
            .andExpect(status().isOk()).andExpect(jsonPath("$.days").value(2)).andExpect(jsonPath("$.totalMinutes").value(150))
            .andExpect(jsonPath("$.goalMinutes").value(120)).andExpect(jsonPath("$.achievementRate").value(125.0))
            .andExpect(jsonPath("$.score").value(100)).andExpect(jsonPath("$.averageFocus").value(4.6))
            .andExpect(jsonPath("$.effectiveMinutes").value(138.0)).andExpect(jsonPath("$.activeDays").value(2));
    }
    @Test void emptyAnalysisAndInvalidRanges() throws Exception {
        Client c=user("alice"); LocalDate today=LocalDate.now();
        call(c,get("/api/study-analysis?from="+today+"&to="+today),null).andExpect(status().isOk())
            .andExpect(jsonPath("$.score").value(0)).andExpect(jsonPath("$.averageFocus").value(0)).andExpect(jsonPath("$.bySubject.length()").value(0));
        call(c,get("/api/study-analysis?from="+today+"&to="+today.minusDays(1)),null).andExpect(status().isBadRequest());
        call(c,get("/api/study-analysis?from="+today.minusDays(366)+"&to="+today),null).andExpect(status().isBadRequest());
        call(c,get("/api/study-analysis?from="+today+"&to="+today.plusDays(1)),null).andExpect(status().isBadRequest());
    }
    @Test void communityCrudOwnershipAndCascade() throws Exception {
        Client a=user("alice"),b=user("bobby");
        long postId=tree(call(a,post("/api/posts"),Map.of("title","학습 팁","content","꾸준히 공부해요")).andExpect(status().isCreated()).andReturn()).get("id").asLong();
        call(b,get("/api/posts/"+postId),null).andExpect(status().isOk());
        call(b,put("/api/posts/"+postId),Map.of("title","침입","content","no")).andExpect(status().isForbidden());
        call(b,delete("/api/posts/"+postId),null).andExpect(status().isForbidden());
        call(a,put("/api/posts/"+postId),Map.of("title","수정된 팁","content","복습해요")).andExpect(status().isOk());
        String base="/api/posts/"+postId+"/comments";
        long cid=tree(call(b,post(base),Map.of("content","감사합니다")).andExpect(status().isCreated()).andReturn()).get("id").asLong();
        call(a,put(base+"/"+cid),Map.of("content","남의 댓글")).andExpect(status().isForbidden());
        call(a,delete(base+"/"+cid),null).andExpect(status().isForbidden());
        call(b,put(base+"/"+cid),Map.of("content","도움이 됐어요")).andExpect(status().isOk()).andExpect(jsonPath("$.content").value("도움이 됐어요"));
        call(a,get(base),null).andExpect(jsonPath("$.total").value(1));
        call(b,get("/api/posts/999999/comments/"+cid),null).andExpect(status().isNotFound());
        call(b,delete(base+"/"+cid),null).andExpect(status().isNoContent());
        call(b,post(base),Map.of("content","새 댓글")).andExpect(status().isCreated());
        call(a,delete("/api/posts/"+postId),null).andExpect(status().isNoContent());
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM comments",Integer.class));
    }
    @Test void withdrawalRemovesOwnedDataAndRevokesOtherSessions() throws Exception {
        Client a=user("alice"),other=csrf();
        call(other,post("/api/auth/login"),Map.of("username","alice","password","password123")).andExpect(status().isOk());
        record(a); call(a,post("/api/posts"),Map.of("title","팁","content","test")).andExpect(status().isCreated());
        call(a,delete("/api/members/me"),null).andExpect(status().isNoContent());
        assertTrue(a.session().isInvalid());
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM study_records",Integer.class));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM posts",Integer.class));
        call(other,get("/api/members/me"),null).andExpect(status().isUnauthorized());
    }
    @Test void csrfRequiredEvenForLoginAndSignup() throws Exception {
        mvc.perform(post("/api/members").contentType("application/json").content("{}"))
            .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        Client c=user("alice");
        mvc.perform(post("/api/auth/logout").session(c.session()).header("X-CSRF-TOKEN","wrong"))
            .andExpect(status().isForbidden());
        call(c,get("/api/members/me"),null).andExpect(status().isOk());
    }
    @Test void corsPreflightIsRestricted() throws Exception {
        mvc.perform(options("/api/study-records").header("Origin","http://localhost:5173")
            .header("Access-Control-Request-Method","POST").header("Access-Control-Request-Headers","content-type,x-csrf-token"))
            .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin","http://localhost:5173"))
            .andExpect(header().string("Access-Control-Allow-Credentials","true"));
        mvc.perform(options("/api/study-records").header("Origin","https://untrusted.example")
            .header("Access-Control-Request-Method","POST")).andExpect(status().isForbidden());
    }
    @Test void apiDocsAndSeedDataWork() throws Exception {
        mvc.perform(get("/api/subjects")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(8));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andExpect(jsonPath("$.info.title").value("StudyMate API"))
            .andExpect(jsonPath("$.paths['/api/study-records']").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
    @Test void aiWithoutKeyReturns503AndBasicFeaturesStillWork() throws Exception {
        Client c=user("alice"); record(c);
        call(c,get("/api/ai/status"),null).andExpect(status().isOk()).andExpect(jsonPath("$.configured").value(false));
        call(c,post("/api/ai/weekly-review"),Map.of("from",LocalDate.now().toString(),"to",LocalDate.now().toString()))
            .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("AI_NOT_CONFIGURED"));
        call(c,post("/api/ai/study-plan"),Map.of("startDate",LocalDate.now().toString(),"days",1,"dailyMinutes",60,"subjectIds",java.util.List.of(1)))
            .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("AI_NOT_CONFIGURED"));
        call(c,get("/api/study-analysis?from="+LocalDate.now()+"&to="+LocalDate.now()),null).andExpect(status().isOk());
    }
}
