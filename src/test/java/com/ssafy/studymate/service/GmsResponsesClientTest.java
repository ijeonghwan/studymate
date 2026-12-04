package com.ssafy.studymate.service;

import com.fasterxml.jackson.databind.*;
import com.ssafy.studymate.common.ApiException;
import com.ssafy.studymate.config.AiProperties;
import com.ssafy.studymate.dto.AiDtos.*;
import jakarta.validation.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.*;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import java.net.SocketTimeoutException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GmsResponsesClientTest {
    private static final String BASE="https://gms.ssafy.io/gmsapi/api.openai.com/v1";
    private final ObjectMapper json=new ObjectMapper().findAndRegisterModules();
    private ValidatorFactory validation;
    private MockRestServiceServer server;
    private GmsResponsesClient client;
    static AiProperties properties(String key,int limit,int concurrency) {
        return new AiProperties(key,BASE,"gpt-6.1-sol",5,60,4096,limit,concurrency);
    }
    @BeforeEach void setup() {
        validation=Validation.buildDefaultValidatorFactory();
        RestClient.Builder builder=RestClient.builder().baseUrl(BASE);
        server=MockRestServiceServer.bindTo(builder).build();
        client=new GmsResponsesClient(builder.build(),properties("test-only-placeholder",5,2),json,validation.getValidator());
    }
    @AfterEach void cleanup() { server.verify(); validation.close(); }
    private ReviewContent generate() throws Exception {
        return client.generate("한국어 코치",Map.of("totalMinutes",60),"study_review",json.readTree("{\"type\":\"object\"}"),ReviewContent.class);
    }
    private String review() { return "{\"summary\":\"복습을 이어가세요\",\"strengths\":[\"꾸준함\",\"집중력\"],\"improvements\":[\"복습\",\"분배\"],\"nextActions\":[\"연습\",\"정리\",\"휴식\"]}"; }
    private String envelope(String content) throws Exception {
        return json.writeValueAsString(Map.of("status","completed","output",List.of(
            Map.of("type","reasoning","summary",List.of()),
            Map.of("type","message","role","assistant","content",List.of(Map.of("type","output_text","text",content))))));
    }
    @Test void usesResponsesApiBearerStructuredOutputAndNoStorage() throws Exception {
        server.expect(requestTo(BASE+"/responses")).andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization","Bearer test-only-placeholder"))
            .andExpect(jsonPath("$.model").value("gpt-6.1-sol"))
            .andExpect(jsonPath("$.input").value("{\"totalMinutes\":60}"))
            .andExpect(jsonPath("$.store").value(false))
            .andExpect(jsonPath("$.max_output_tokens").value(4096))
            .andExpect(jsonPath("$.text.format.type").value("json_schema"))
            .andExpect(jsonPath("$.text.format.strict").value(true))
            .andRespond(withSuccess(envelope(review()),MediaType.APPLICATION_JSON));
        assertEquals("복습을 이어가세요",generate().summary());
    }
    @ParameterizedTest
    @CsvSource({"400,502,AI_PROVIDER_REQUEST_ERROR","401,503,AI_AUTH_ERROR","403,503,AI_AUTH_ERROR",
        "404,502,AI_PROVIDER_REQUEST_ERROR","429,503,AI_QUOTA_EXCEEDED","500,502,AI_PROVIDER_ERROR","302,502,AI_PROVIDER_ERROR"})
    void sanitizesProviderFailures(int upstream,int downstream,String code) throws Exception {
        server.expect(requestTo(BASE+"/responses")).andRespond(withStatus(HttpStatus.valueOf(upstream))
            .body("sensitive upstream error test-only-placeholder"));
        ApiException e=assertThrows(ApiException.class,this::generate);
        assertEquals(downstream,e.status.value()); assertEquals(code,e.code);
        assertFalse(e.getMessage().contains("test-only-placeholder")); assertNull(e.getCause());
    }
    @Test void rejectsMalformedJson() {
        server.expect(requestTo(BASE+"/responses")).andRespond(withSuccess("{bad",MediaType.APPLICATION_JSON));
        assertEquals("AI_INVALID_RESPONSE",assertThrows(ApiException.class,this::generate).code);
    }
    @Test void rejectsInvalidStructuredContent() throws Exception {
        server.expect(requestTo(BASE+"/responses")).andRespond(withSuccess(envelope(review().replace("\"strengths\":[\"꾸준함\",\"집중력\"]","\"strengths\":[]")),MediaType.APPLICATION_JSON));
        assertEquals("AI_INVALID_RESPONSE",assertThrows(ApiException.class,this::generate).code);
    }
    @Test void rejectsExtraJsonAndUnexpectedFields() throws Exception {
        server.expect(requestTo(BASE+"/responses")).andRespond(withSuccess(envelope(review()+" {}"),MediaType.APPLICATION_JSON));
        assertEquals("AI_INVALID_RESPONSE",assertThrows(ApiException.class,this::generate).code);
    }
    @Test void rejectsRefusalAndTruncation() throws Exception {
        server.expect(requestTo(BASE+"/responses")).andRespond(withSuccess("{\"status\":\"completed\",\"output\":[{\"type\":\"message\",\"role\":\"assistant\",\"content\":[{\"type\":\"refusal\"}]}]}",MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE+"/responses")).andRespond(withSuccess("{\"status\":\"incomplete\"}",MediaType.APPLICATION_JSON));
        assertEquals("AI_REFUSED",assertThrows(ApiException.class,this::generate).code);
        assertEquals("AI_INCOMPLETE",assertThrows(ApiException.class,this::generate).code);
    }
    @Test void rejectsOversizeBody() {
        server.expect(requestTo(BASE+"/responses")).andRespond(withSuccess("x".repeat(262145),MediaType.APPLICATION_JSON));
        assertEquals("AI_INVALID_RESPONSE",assertThrows(ApiException.class,this::generate).code);
    }
    @Test void timeoutHasDedicatedStatus() {
        server.expect(requestTo(BASE+"/responses")).andRespond(withException(new SocketTimeoutException("upstream secret")));
        ApiException e=assertThrows(ApiException.class,this::generate);
        assertEquals(504,e.status.value()); assertEquals("AI_TIMEOUT",e.code);
    }
    @Test void missingKeyNeverMakesRequest() {
        GmsResponsesClient disabled=new GmsResponsesClient(RestClient.create(),properties("",5,2),json,validation.getValidator());
        assertEquals("AI_NOT_CONFIGURED",assertThrows(ApiException.class,()->disabled.generate("test",Map.of(),"x",json.createObjectNode(),ReviewContent.class)).code);
        assertFalse(properties("secret-value",5,2).toString().contains("secret-value"));
    }
}
