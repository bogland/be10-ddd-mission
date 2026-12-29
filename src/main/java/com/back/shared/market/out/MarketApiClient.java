package com.back.shared.market.out;

import com.back.shared.market.dto.OrderItemDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

// 마켓 모듈의 API 를 호출하는 창구. 다른 모듈은 마켓 모듈의 클래스 대신 이것을 쓴다.
@Service
public class MarketApiClient {
    private final RestClient restClient;

    // 서버 주소는 application.yml 의 custom.global.internalBackUrl 에서 받는다.
    public MarketApiClient(@Value("${custom.global.internalBackUrl}") String internalBackUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(internalBackUrl + "/api/v1/market")
                .build();
    }

    public List<OrderItemDto> getOrderItems(int orderId) {
        return restClient.get()
                .uri("/orders/%d/items".formatted(orderId))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }
}
