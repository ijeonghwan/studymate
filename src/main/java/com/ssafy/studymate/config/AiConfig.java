package com.ssafy.studymate.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {
    @Bean("gmsRestClient")
    RestClient gmsRestClient(AiProperties properties) {
        URI base=URI.create(properties.baseUrl());
        if(!"https".equals(base.getScheme()) || base.getHost()==null || base.getUserInfo()!=null
                || base.getQuery()!=null || base.getFragment()!=null) {
            throw new IllegalArgumentException("GMS_BASE_URL must be an HTTPS URL without credentials, query or fragment");
        }
        HttpClient http=HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(properties.connectTimeoutSeconds()))
            .followRedirects(HttpClient.Redirect.NEVER).build();
        JdkClientHttpRequestFactory factory=new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(properties.timeoutSeconds()));
        return RestClient.builder().requestFactory(factory).baseUrl(properties.baseUrl().replaceAll("/+$","")).build();
    }
}
