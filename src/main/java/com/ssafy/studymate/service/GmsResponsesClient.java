package com.ssafy.studymate.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.*;
import com.ssafy.studymate.common.ApiException;
import com.ssafy.studymate.config.AiProperties;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.Map;

/** GMS Responses API 어댑터. 키·외부 오류 본문·프롬프트를 로그에 남기지 않습니다. */
@Component
public class GmsResponsesClient {
    private static final int MAX_RESPONSE_BYTES=262144;
    private final RestClient client;
    private final AiProperties properties;
    private final ObjectMapper json;
    private final Validator validator;

    public GmsResponsesClient(@Qualifier("gmsRestClient") RestClient client,AiProperties properties,
                              ObjectMapper json,Validator validator) {
        this.client=client; this.properties=properties; this.validator=validator;
        this.json=json.copy().disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }
    public void requireConfigured() {
        if(!properties.configured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI_NOT_CONFIGURED",
            "서버에 GMS_KEY 환경 변수를 설정한 뒤 재시작해 주세요.");
    }
    public <T> T generate(String instructions,Object data,String schemaName,JsonNode schema,Class<T> type) {
        requireConfigured();
        String input;
        try { input=json.writeValueAsString(data); }
        catch(JsonProcessingException e) { throw new IllegalStateException("AI input serialization failed"); }
        Map<String,Object> payload=Map.of("model",properties.model(),"instructions",instructions,
            "input",input,"store",false,"max_output_tokens",properties.maxOutputTokens(),
            "text",Map.of("format",Map.of("type","json_schema","name",schemaName,"strict",true,"schema",schema)));
        try {
            return client.post().uri("/responses").contentType(MediaType.APPLICATION_JSON)
                .headers(h->h.setBearerAuth(properties.apiKey())).body(payload)
                .exchange((req,res)->{
                    int status=res.getStatusCode().value();
                    if(status<200 || status>=300) throw providerError(status);
                    byte[] body=res.getBody().readNBytes(MAX_RESPONSE_BYTES+1);
                    if(body.length>MAX_RESPONSE_BYTES) throw invalidResponse();
                    return decode(body,type);
                });
        } catch(ResourceAccessException e) {
            for(Throwable t=e;t!=null;t=t.getCause()) {
                if(t instanceof HttpTimeoutException || t instanceof SocketTimeoutException)
                    throw new ApiException(HttpStatus.GATEWAY_TIMEOUT,"AI_TIMEOUT","AI 응답 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요.");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY,"AI_CONNECTION_ERROR","GMS에 연결할 수 없습니다.");
        } catch(RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,"AI_PROVIDER_ERROR","GMS 응답을 처리할 수 없습니다.");
        }
    }
    private <T> T decode(byte[] body,Class<T> type) {
        try {
            JsonNode root=json.readTree(body);
            if(root==null || !root.isObject()) throw invalidResponse();
            if("incomplete".equals(root.path("status").asText()))
                throw new ApiException(HttpStatus.BAD_GATEWAY,"AI_INCOMPLETE","AI 응답이 완료되지 않았습니다. 기간을 줄이거나 출력 토큰 설정을 확인해 주세요.");
            if(!"completed".equals(root.path("status").asText()) || !root.path("error").isNull() && root.has("error")) throw invalidResponse();
            StringBuilder text=new StringBuilder();
            for(JsonNode item:root.path("output")) {
                if(!"message".equals(item.path("type").asText()) || !"assistant".equals(item.path("role").asText())) continue;
                for(JsonNode part:item.path("content")) {
                    if("refusal".equals(part.path("type").asText()))
                        throw new ApiException(HttpStatus.BAD_GATEWAY,"AI_REFUSED","AI가 이 요청의 응답을 제공하지 못했습니다.");
                    if("output_text".equals(part.path("type").asText()) && part.path("text").isTextual()) text.append(part.get("text").asText());
                }
            }
            if(text.isEmpty()) throw invalidResponse();
            T result=json.readValue(text.toString(),type);
            if(result==null || !validator.validate(result).isEmpty()) throw invalidResponse();
            return result;
        } catch(IOException | IllegalArgumentException e) { throw invalidResponse(); }
    }
    private static ApiException providerError(int status) {
        if(status==401 || status==403) return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI_AUTH_ERROR","GMS 키 또는 모델 사용 권한을 확인해 주세요.");
        if(status==429) return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI_QUOTA_EXCEEDED","GMS 사용 한도 또는 호출 제한에 도달했습니다.");
        if(status==400 || status==404) return new ApiException(HttpStatus.BAD_GATEWAY,"AI_PROVIDER_REQUEST_ERROR","GMS 모델·Responses API·구조화 출력 설정을 확인해 주세요.");
        return new ApiException(HttpStatus.BAD_GATEWAY,"AI_PROVIDER_ERROR","GMS에서 요청을 처리하지 못했습니다.");
    }
    public static ApiException invalidResponse() { return new ApiException(HttpStatus.BAD_GATEWAY,"AI_INVALID_RESPONSE","AI 응답 형식이나 계획 조건이 올바르지 않습니다."); }
}
