package com.back.shared.market.out;

import com.back.global.exception.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Map;

// 토스페이먼츠 결제 승인 API 를 호출한다.
// 결제창에서 인증을 마친 결제를 최종 승인하는 단계이고, 이 호출이 성공하면 실제로 돈이 빠져나간다.
@Service
public class TossPaymentsService {
    private static final String TOSS_BASE_URL = "https://api.tosspayments.com";
    private static final String CONFIRM_PATH = "/v1/payments/confirm";

    private final RestClient tossRestClient = RestClient.builder()
            .baseUrl(TOSS_BASE_URL)
            .build();
    private final ObjectMapper objectMapper;

    // .env 의 TOSS_PAYMENTS_SECRET_KEY 값
    @Value("${custom.market.toss.payments.secretKey:}")
    private String tossSecretKey;

    public TossPaymentsService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public record TossPaymentsConfirmRequest(String paymentKey, String orderId, long amount) {
    }

    // 승인에 실패하면 토스가 준 오류 코드와 메시지를 담아 DomainException 을 던진다.
    public Map<String, Object> confirmCardPayment(String paymentKey, String orderId, long amount) {
        if (tossSecretKey == null || tossSecretKey.isBlank()) {
            throw new DomainException("400-TOSS_SECRET_KEY_MISSING", "토스페이먼츠 시크릿 키가 설정되지 않았습니다. .env 파일을 확인해주세요.");
        }

        try {
            Map<String, Object> responseBody = tossRestClient.post()
                    .uri(CONFIRM_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    // 토스는 "시크릿키:" 를 Base64 로 인코딩한 Basic 인증을 쓴다. 비밀번호 자리는 비운다.
                    .headers(headers -> headers.setBasicAuth(tossSecretKey, ""))
                    .body(new TossPaymentsConfirmRequest(paymentKey, orderId, amount))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });

            if (responseBody == null) {
                throw new DomainException("400-EMPTY_RESPONSE", "토스 결제 승인 응답 바디가 비었습니다.");
            }

            return responseBody;
        } catch (RestClientResponseException e) {
            // 4xx, 5xx 응답
            throw createDomainExceptionFromHttpError(e);
        } catch (RestClientException e) {
            // 연결 실패, 응답 변환 실패 등
            throw new DomainException("400-TOSS_CALL_EXCEPTION", "토스 결제 승인 호출 중 예외: " + e.getMessage());
        }
    }

    private DomainException createDomainExceptionFromHttpError(RestClientResponseException e) {
        int httpStatus = e.getStatusCode().value();
        String rawBody = e.getResponseBodyAsString(StandardCharsets.UTF_8);

        if (rawBody.isBlank()) {
            return new DomainException("400-HTTP_" + httpStatus, "토스 결제 승인 실패(빈 바디), HTTP " + httpStatus);
        }

        try {
            Map<String, Object> errorBody = objectMapper.readValue(rawBody, new TypeReference<>() {
            });

            String tossCode = extractStringOrDefault(errorBody, "code", "HTTP_" + httpStatus);
            String tossMessage = extractStringOrDefault(errorBody, "message", "토스 결제 승인 실패, HTTP " + httpStatus);

            return new DomainException("400-" + tossCode, tossMessage);
        } catch (Exception parseFail) {
            return new DomainException("400-HTTP_" + httpStatus, "토스 결제 승인 실패, HTTP " + httpStatus + " / body=" + rawBody);
        }
    }

    private String extractStringOrDefault(Map<String, Object> map, String key, String defaultValue) {
        Object value = map.get(key);

        if (value instanceof String s && !s.isBlank()) return s;

        return defaultValue;
    }
}
