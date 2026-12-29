package com.back.boundedContext.payout.domain;

import com.back.global.jpa.entity.BaseIdAndTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

import static jakarta.persistence.FetchType.LAZY;

// 정산 항목. 정산서에 실제로 담긴 1건이다.
@Entity
@Table(name = "PAYOUT_PAYOUT_ITEM")
@NoArgsConstructor
@Getter
public class PayoutItem extends BaseIdAndTime {
    @ManyToOne(fetch = LAZY)
    private Payout payout;

    @Enumerated(EnumType.STRING)
    private PayoutEventType eventType;

    // 어떤 건 때문에 생긴 항목인지. 다른 모듈의 것이라 값으로만 가리킨다. (예: OrderItem, 3)
    private String relTypeCode;
    private int relId;

    // 원래 주문이 결제된 시각
    private LocalDateTime paymentDate;

    // 돈을 내는 쪽과 받는 쪽
    @ManyToOne(fetch = LAZY)
    private PayoutMember payer;

    @ManyToOne(fetch = LAZY)
    private PayoutMember payee;

    private long amount;

    // 같은 패키지의 Payout 만 만들 수 있다. 바깥에서는 payout.addItem() 을 쓴다.
    PayoutItem(Payout payout, PayoutEventType eventType, String relTypeCode, int relId, LocalDateTime paymentDate, PayoutMember payer, PayoutMember payee, long amount) {
        this.payout = payout;
        this.eventType = eventType;
        this.relTypeCode = relTypeCode;
        this.relId = relId;
        this.paymentDate = paymentDate;
        this.payer = payer;
        this.payee = payee;
        this.amount = amount;
    }
}
