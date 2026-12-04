package com.ssafy.studymate;

import com.fasterxml.jackson.databind.*;
import com.ssafy.studymate.dto.AiDtos.*;
import com.ssafy.studymate.service.GmsResponsesClient;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"app.ai.api-key=test-only-placeholder","app.ai.requests-per-minute=60"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean GmsResponsesClient gms;
    record Client(MockHttpSession session,String token) {}
    @BeforeEach void clean() {
        jdbc.update("DELETE FROM comments");jdbc.update("DELETE FROM posts");jdbc.update("DELETE FROM study_records");jdbc.update("DELETE FROM members");
    }
    ResultActions call(Client c,MockHttpServletRequestBuilder req,Object body) throws Exception {
        req.session(c.session()).header("X-CSRF-TOKEN",c.token());
        if(body!=null) req.contentType("application/json").content(json.writeValueAsString(body));
        return mvc.perform(req);
    }
    Client user(String name) throws Exception {
        MvcResult r=mvc.perform(get("/api/auth/csrf")).andReturn();
        Client c=new Client((MockHttpSession)r.getRequest().getSession(),json.readTree(r.getResponse().getContentAsString()).get("token").asText());
        call(c,post("/api/members"),Map.of("username",name,"password","password123","nickname","private-nickname","dailyGoalMinutes",60)).andExpect(status().isCreated());
        call(c,post("/api/auth/login"),Map.of("username",name,"password","password123")).andExpect(status().isOk());return c;
    }
    void record(Client c,int minutes) throws Exception {
        call(c,post("/api/study-records"),Map.of("subjectId",1,"studyDate",LocalDate.now().toString(),"minutes",minutes,"focusLevel",4,"memo","private memo must never leave"))
            .andExpect(status().isCreated());
    }
    Map<String,Object> reviewRequest() { return Map.of("from",LocalDate.now().toString(),"to",LocalDate.now().toString()); }
    Map<String,Object> planRequest() { return Map.of("startDate",LocalDate.now().toString(),"days",2,"dailyMinutes",60,"subjectIds",List.of(1,2)); }
    ReviewContent review() { return new ReviewContent("회고",List.of("a","b"),List.of("c","d"),List.of("e","f","g")); }
    PlanContent plan(int minutes,long subjectId,LocalDate firstDate) {
        return new PlanContent("학습 계획",List.of(new PlanDay(firstDate,List.of(new Task(1L,30,"문법"),new Task(subjectId,minutes,"MVC"))),
            new PlanDay(LocalDate.now().plusDays(1),List.of(new Task(1L,60,"복습")))));
    }
    void planStub(PlanContent value) { when(gms.generate(anyString(),any(),eq("study_plan"),any(JsonNode.class),eq(PlanContent.class))).thenReturn(value); }
    @Test void authenticatedReviewUsesOnlyOwnersStatisticsAndNoPrivateData() throws Exception {
        Client a=user("alice"),b=user("bobby");record(a,60);record(b,999);
        when(gms.generate(anyString(),any(),eq("study_review"),any(JsonNode.class),eq(ReviewContent.class))).thenReturn(review());
        call(a,post("/api/ai/weekly-review"),reviewRequest()).andExpect(status().isOk())
            .andExpect(jsonPath("$.statistics.totalMinutes").value(60)).andExpect(jsonPath("$.review.summary").value("회고"))
            .andExpect(jsonPath("$.provider").value("GMS")).andExpect(jsonPath("$.model").value("gpt-6.1-sol"));
        ArgumentCaptor<Object> data=ArgumentCaptor.forClass(Object.class);
        verify(gms).generate(anyString(),data.capture(),eq("study_review"),any(JsonNode.class),eq(ReviewContent.class));
        String sent=json.writeValueAsString(data.getValue());
        for(String secret:List.of("alice","bobby","private-nickname","private memo","password","memberId","username")) assertFalse(sent.contains(secret));
    }
    @Test void planMatchesRequestedDaysSubjectsAndMinutesWithoutSaving() throws Exception {
        Client c=user("alice");planStub(plan(30,2,LocalDate.now()));
        call(c,post("/api/ai/study-plan"),planRequest()).andExpect(status().isOk()).andExpect(jsonPath("$.plan.days.length()").value(2));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM study_records",Integer.class));
    }
    @Test void rejectsWrongModelBudgetSubjectsAndDates() throws Exception {
        Client c=user("alice");
        for(PlanContent invalid:List.of(plan(31,2,LocalDate.now()),plan(30,999,LocalDate.now()),plan(30,2,LocalDate.now().plusDays(1)),plan(30,1,LocalDate.now()))) {
            planStub(invalid);
            call(c,post("/api/ai/study-plan"),planRequest()).andExpect(status().isBadGateway()).andExpect(jsonPath("$.code").value("AI_INVALID_RESPONSE"));
        }
    }
    @Test void validatesRequestBeforeCallingGms() throws Exception {
        Client c=user("alice");
        call(c,post("/api/ai/weekly-review"),reviewRequest()).andExpect(status().isBadRequest());
        call(c,post("/api/ai/weekly-review"),Map.of("from",LocalDate.now().minusDays(31).toString(),"to",LocalDate.now().toString())).andExpect(status().isBadRequest());
        call(c,post("/api/ai/study-plan"),Map.of("startDate",LocalDate.now().toString(),"days",8,"dailyMinutes",60,"subjectIds",List.of(1))).andExpect(status().isBadRequest());
        call(c,post("/api/ai/study-plan"),Map.of("startDate",LocalDate.now().toString(),"days",2,"dailyMinutes",60,"subjectIds",List.of(1,1))).andExpect(status().isBadRequest());
        call(c,post("/api/ai/study-plan"),Map.of("startDate",LocalDate.now().toString(),"days",2,"dailyMinutes",60,"subjectIds",List.of(999))).andExpect(status().isNotFound());
        verifyNoInteractions(gms);
    }
    @Test void loginAndCsrfAreRequiredAndKeyIsNeverReturned() throws Exception {
        mvc.perform(get("/api/ai/status")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ai/study-plan").contentType("application/json").content(json.writeValueAsString(planRequest()))).andExpect(status().isUnauthorized());
        Client c=user("alice");
        mvc.perform(post("/api/ai/study-plan").session(c.session()).contentType("application/json").content(json.writeValueAsString(planRequest())))
            .andExpect(status().isForbidden());
        MvcResult r=call(c,get("/api/ai/status"),null).andExpect(status().isOk()).andExpect(jsonPath("$.configured").value(true)).andReturn();
        assertFalse(r.getResponse().getContentAsString().contains("test-only-placeholder"));verifyNoInteractions(gms);
    }
}
