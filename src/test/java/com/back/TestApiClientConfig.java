package com.back;

import com.back.boundedContext.member.app.MemberFacade;
import com.back.shared.cash.dto.WalletDto;
import com.back.shared.cash.out.CashApiClient;
import com.back.shared.market.dto.OrderItemDto;
import com.back.shared.market.out.MarketApiClient;
import com.back.shared.market.out.TossPaymentsService;
import com.back.shared.member.out.MemberApiClient;
import com.back.shared.post.dto.PostDto;
import com.back.shared.post.out.PostApiClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

// 테스트는 실제 서버(8080)를 띄우지 않고 외부(토스)에도 나가지 않는다. HTTP 호출을 하는 클래스들을 대역으로 바꾼다.
@TestConfiguration
public class TestApiClientConfig {
    // 대역은 HTTP 호출을 하지 않으므로 주소는 쓰이지 않는다.
    private static final String UNUSED_URL = "http://unused";

    @Bean
    @Primary
    MemberApiClient testMemberApiClient(MemberFacade memberFacade) {
        return new MemberApiClient(UNUSED_URL) {
            @Override
            public String getRandomSecureTip() {
                return memberFacade.getRandomSecureTip();
            }
        };
    }

    // 글 API 는 MockMvc 로 호출한다. 응답 JSON 을 PostDto 로 되돌리는 과정은 그대로 거친다.
    @Bean
    @Primary
    PostApiClient testPostApiClient(ObjectProvider<MockMvc> mockMvcProvider, JsonMapper jsonMapper) {
        return new PostApiClient(UNUSED_URL) {
            @Override
            public List<PostDto> getItems() {
                return jsonMapper.readValue(getBody(mockMvcProvider, "/api/v1/post/posts"), new TypeReference<>() {
                });
            }

            @Override
            public PostDto getItem(int id) {
                return jsonMapper.readValue(getBody(mockMvcProvider, "/api/v1/post/posts/" + id), PostDto.class);
            }
        };
    }

    // 지갑 API 도 MockMvc 로 호출한다.
    @Bean
    @Primary
    CashApiClient testCashApiClient(ObjectProvider<MockMvc> mockMvcProvider, JsonMapper jsonMapper) {
        return new CashApiClient(UNUSED_URL) {
            @Override
            public WalletDto getItemByHolderId(int holderId) {
                return jsonMapper.readValue(
                        getBody(mockMvcProvider, "/api/v1/cash/wallets/by-holder/" + holderId),
                        WalletDto.class
                );
            }
        };
    }

    // 주문 품목 API 도 MockMvc 로 호출한다.
    @Bean
    @Primary
    MarketApiClient testMarketApiClient(ObjectProvider<MockMvc> mockMvcProvider, JsonMapper jsonMapper) {
        return new MarketApiClient(UNUSED_URL) {
            @Override
            public List<OrderItemDto> getOrderItems(int orderId) {
                return jsonMapper.readValue(
                        getBody(mockMvcProvider, "/api/v1/market/orders/" + orderId + "/items"),
                        new TypeReference<>() {
                        }
                );
            }
        };
    }

    @Bean
    @Primary
    FakeTossPaymentsService testTossPaymentsService(JsonMapper jsonMapper) {
        return new FakeTossPaymentsService(jsonMapper);
    }

    // 토스 승인 요청을 실제로 보내지 않고 기록만 한다. 항상 승인된 것으로 답한다.
    public static class FakeTossPaymentsService extends TossPaymentsService {
        private final List<TossPaymentsConfirmRequest> requests = new ArrayList<>();

        public FakeTossPaymentsService(JsonMapper jsonMapper) {
            super(jsonMapper);
        }

        @Override
        public Map<String, Object> confirmCardPayment(String paymentKey, String orderId, long amount) {
            requests.add(new TossPaymentsConfirmRequest(paymentKey, orderId, amount));

            return Map.of("status", "DONE", "paymentKey", paymentKey, "orderId", orderId, "totalAmount", amount);
        }

        public List<TossPaymentsConfirmRequest> getRequests() {
            return requests;
        }
    }

    // MockMvc 는 호출하는 시점에 꺼내 쓴다.
    private static String getBody(ObjectProvider<MockMvc> mockMvcProvider, String url) {
        try {
            return mockMvcProvider.getObject().perform(get(url))
                    .andReturn()
                    .getResponse()
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
