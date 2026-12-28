package com.back.shared.cash.out;

import com.back.shared.cash.dto.WalletDto;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

// 캐시 모듈의 API 를 호출하는 창구. 다른 모듈은 캐시 모듈의 클래스 대신 이것을 쓴다.
@Service
public class CashApiClient {
    private final RestClient restClient = RestClient.builder()
            .baseUrl("http://localhost:8080/api/v1/cash")
            .build();

    public WalletDto getItemByHolderId(int holderId) {
        return restClient.get()
                .uri("/wallets/by-holder/%d".formatted(holderId))
                .retrieve()
                .body(WalletDto.class);
    }

    public long getBalanceByHolderId(int holderId) {
        return getItemByHolderId(holderId).getBalance();
    }
}
