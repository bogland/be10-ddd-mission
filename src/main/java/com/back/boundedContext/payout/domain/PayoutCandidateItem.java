package com.back.boundedContext.payout.domain;

import com.back.global.jpa.entity.BaseIdAndTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

import static jakarta.persistence.FetchType.LAZY;

// 정산 후보. 결제가 끝난 주문 품목에서 나온 "줘야 할 돈" 1건이다.
// 결제 직후에는 환불될 수 있으므로 바로 정산서에 담지 않고 여기에 쌓아 둔다.
@Entity
@Table(name = "PAYOUT_PAYOUT_CANDIDATE_ITEM")
@NoArgsConstructor
@Getter
public class PayoutCandidateItem extends BaseIdAndTime {
    @Enumerated(EnumType.STRING)
    private PayoutEventType eventType;

    // 어떤 건 때문에 생긴 후보인지. 다른 모듈의 것이라 값으로만 가리킨다. (예: OrderItem, 3)
    private String relTypeCode;
    private int relId;

    // 원래 주문이 결제된 시각. 대기 기간을 여기서부터 센다.
    private LocalDateTime paymentDate;

    // 돈을 내는 쪽과 받는 쪽
    @ManyToOne(fetch = LAZY)
    private PayoutMember payer;

    @ManyToOne(fetch = LAZY)
    private PayoutMember payee;

    private long amount;

    // null 이면 아직 정산서에 담기지 않은 후보다. 담기면 만들어진 정산 항목이 연결된다. (45강)
    @OneToOne(fetch = LAZY)
    @Setter
    private PayoutItem payoutItem;

    public PayoutCandidateItem(PayoutEventType eventType, String relTypeCode, int relId, LocalDateTime paymentDate, PayoutMember payer, PayoutMember payee, long amount) {
        this.eventType = eventType;
        this.relTypeCode = relTypeCode;
        this.relId = relId;
        this.paymentDate = paymentDate;
        this.payer = payer;
        this.payee = payee;
        this.amount = amount;
    }
}
