package com.backend.bangbangbwa.domain.session.client;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AiInspectionSessionClient implements InspectionSessionClient {

    private final RestClient restClient;

    public AiInspectionSessionClient(
            @Value("${app.ai-server.base-url}") String baseUrl
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public void complete(Long sessionId) {
        try {
            restClient.post()
                    .uri(
                            "/v1/inspection-sessions/{sessionId}/complete",
                            sessionId
                    )
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException exception) {
            throw new CustomException(
                    ErrorCode.AI_SESSION_COMPLETION_FAILED
            );
        }
    }
}
