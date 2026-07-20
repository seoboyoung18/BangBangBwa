package com.backend.bangbangbwa.domain.session.signaling;

import lombok.RequiredArgsConstructor;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class SignalingHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ROOM_TOKEN = "roomToken";
    public static final String USER_ID = "userId";

    private final SignalingAccessService signalingAccessService;

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
    ) {
        MultiValueMap<String, String> params = UriComponentsBuilder
                .fromUri(request.getURI())
                .build()
                .getQueryParams();

        String roomToken = params.getFirst(ROOM_TOKEN);
        String userIdValue = params.getFirst(USER_ID);

        if (roomToken == null || roomToken.isBlank() || userIdValue == null) {
            return false;
        }

        try {
            Long userId = Long.valueOf(userIdValue);
            signalingAccessService.validateAccess(roomToken, userId);

            attributes.put(ROOM_TOKEN, roomToken);
            attributes.put(USER_ID, userId);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
    ) {
        // 후처리 없음
    }
}
