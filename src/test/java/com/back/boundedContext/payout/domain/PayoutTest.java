package com.back.boundedContext.payout.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PayoutTest {
    private final LocalDateTime now = LocalDateTime.now();
    private final PayoutMember system = new PayoutMember(1, now, now, "system", "", "시스템", 0);
    private final PayoutMember holding = new PayoutMember(2, now, now, "holding", "", "홀딩", 0);
    private final PayoutMember seller = new PayoutMember(4, now, now, "user1", "", "유저1", 0);

    @Test
    @DisplayName("새 정산서는 금액이 0 이고, 집행 전이며, 항목이 없다")
    void t1() {
        Payout payout = new Payout(seller);

        assertThat(payout.getPayee()).isSameAs(seller);
        assertThat(payout.getAmount()).isZero();
        assertThat(payout.getPayoutDate()).isNull();
        assertThat(payout.getItems()).isEmpty();
    }

    @Test
    @DisplayName("항목을 추가하면 합계가 항목 금액만큼 늘어난다")
    void t2() {
        Payout payout = new Payout(seller);

        PayoutItem item1 = payout.addItem(PayoutEventType.정산__상품판매_대금, "OrderItem", 1, now, holding, seller, 9_000);
        payout.addItem(PayoutEventType.정산__상품판매_대금, "OrderItem", 2, now, holding, seller, 13_500);

        assertThat(payout.getItems()).hasSize(2);
        assertThat(payout.getAmount()).isEqualTo(22_500);
        assertThat(payout.getItems().stream().mapToLong(PayoutItem::getAmount).sum()).isEqualTo(payout.getAmount());

        assertThat(item1.getPayout()).isSameAs(payout);
        assertThat(item1.getEventType()).isEqualTo(PayoutEventType.정산__상품판매_대금);
        assertThat(item1.getRelTypeCode()).isEqualTo("OrderItem");
        assertThat(item1.getRelId()).isEqualTo(1);
        assertThat(item1.getPayer()).isSameAs(holding);
        assertThat(item1.getPayee()).isSameAs(seller);
    }
}
