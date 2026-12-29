package com.back;

import com.back.TestApiClientConfig.FakeTossPaymentsService;
import com.back.boundedContext.payout.app.PayoutFacade;
import com.back.global.exception.DomainException;
import com.back.global.rsData.RsData;
import com.back.shared.market.event.MarketOrderPaymentCompletedEvent;
import com.back.shared.market.out.TossPaymentsService.TossPaymentsConfirmRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 결제에 성공하면 잔액, 로그, 주문 상태가 바뀐다. 다른 테스트의 기준 수치에 영향을 주지 않도록 DB 를 따로 쓴다.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:db_test_toss;MODE=MySQL")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import(TestApiClientConfig.class)
class OrderPaymentByTossTests {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private FakeTossPaymentsService tossPaymentsService;
    @Autowired
    private ApplicationEvents applicationEvents;
    @Autowired
    private PayoutFacade payoutFacade;

    @Test
    @DisplayName("PG 결제 금액으로 지갑을 충전한 뒤 주문 결제가 완료되고, 같은 주문을 다시 결제하면 400-3 이다")
    void t1() throws Exception {
        // 잔액이 0원인 user3(6번)의 3번 주문(25,000원)을 PG 결제 25,000원으로 결제한다.
        String reqBody = """
                {
                    "paymentKey": "test_payment_key",
                    "orderId": "order-3-a1b2c3",
                    "amount": 25000
                }
                """;

        mockMvc.perform(post("/api/v1/market/orders/3/payment/confirm/by/tossPayments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultCode").value("202-1"))
                .andExpect(jsonPath("$.msg").value("결제 프로세스가 시작되었습니다."));

        // 토스 승인은 한 번, 요청 받은 값 그대로 호출된다.
        assertThat(tossPaymentsService.getRequests())
                .containsExactly(new TossPaymentsConfirmRequest("test_payment_key", "order-3-a1b2c3", 25_000));

        Map<String, Object> order = jdbcTemplate.queryForMap(
                "SELECT REQUEST_PAYMENT_DATE, PAYMENT_DATE, CANCEL_DATE FROM MARKET_ORDER WHERE ID = 3"
        );

        assertThat(order.get("REQUEST_PAYMENT_DATE")).isNotNull();
        assertThat(order.get("PAYMENT_DATE")).isNotNull();
        assertThat(order.get("CANCEL_DATE")).isNull();

        // 결제가 끝나면 마켓이 결제 완료 이벤트를 한 번 발행한다. 정산 모듈이 이것을 듣는다.
        assertThat(applicationEvents.stream(MarketOrderPaymentCompletedEvent.class))
                .extracting(event -> event.getOrder().getId())
                .containsExactly(3);

        List<Map<String, Object>> logs = jdbcTemplate.queryForList("""
                SELECT WALLET_ID, EVENT_TYPE, AMOUNT, BALANCE
                FROM CASH_CASH_LOG
                WHERE REL_TYPE_CODE = 'Order' AND REL_ID = 3
                ORDER BY ID
                """);

        assertThat(logs).extracting(row -> row.get("EVENT_TYPE"))
                .containsExactly("충전__PG결제_토스페이먼츠", "사용__주문결제", "임시보관__주문결제");
        assertThat(logs).extracting(row -> row.get("WALLET_ID")).containsExactly(6, 6, 2);
        assertThat(logs).extracting(row -> row.get("AMOUNT")).containsExactly(25_000L, -25_000L, 25_000L);
        assertThat(logs).extracting(row -> row.get("BALANCE")).containsExactly(25_000L, 0L, 95_000L);

        // 결제가 끝난 3번 주문의 품목 2개(8, 9번)에서 정산 후보 4건이 생긴다. 내는 쪽은 구매자 user3(6번)이다.
        List<Map<String, Object>> candidates = jdbcTemplate.queryForList("""
                SELECT REL_ID, PAYER_ID, PAYEE_ID, AMOUNT
                FROM PAYOUT_PAYOUT_CANDIDATE_ITEM
                WHERE REL_TYPE_CODE = 'OrderItem' AND REL_ID IN (8, 9)
                ORDER BY ID
                """);

        assertThat(candidates).extracting(row -> row.get("REL_ID")).containsExactly(8, 8, 9, 9);
        assertThat(candidates).extracting(row -> row.get("PAYER_ID")).containsExactly(6, 6, 6, 6);
        assertThat(candidates).extracting(row -> row.get("PAYEE_ID")).containsExactly(1, 4, 1, 4);
        assertThat(candidates).extracting(row -> row.get("AMOUNT")).containsExactly(1_000L, 9_000L, 1_500L, 13_500L);

        // 방금 결제한 주문은 대기 기간(14일)이 지나지 않았으므로 정산서에 담기지 않는다.
        RsData<Integer> collectRsData = payoutFacade.collectPayoutItemsMore(10);

        assertThat(collectRsData.getResultCode()).isEqualTo("200-1");
        assertThat(collectRsData.getData()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM PAYOUT_PAYOUT_CANDIDATE_ITEM WHERE REL_ID IN (8, 9) AND PAYOUT_ITEM_ID IS NULL", Integer.class
        )).isEqualTo(4);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT_ITEM", Integer.class)).isEqualTo(8);

        // 같은 주문을 다시 결제하면 거절되고, 토스 승인은 추가로 호출되지 않는다.
        assertThatThrownBy(() -> mockMvc.perform(post("/api/v1/market/orders/3/payment/confirm/by/tossPayments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(reqBody)))
                .rootCause()
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("400-3");

        assertThat(tossPaymentsService.getRequests()).hasSize(1);
    }
}
