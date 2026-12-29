package com.back.boundedContext.payout.domain;

import com.back.global.jpa.entity.BaseIdAndTime;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.PERSIST;
import static jakarta.persistence.CascadeType.REMOVE;
import static jakarta.persistence.FetchType.LAZY;

// 정산서. 수령인 1명이 한 번에 받을 돈의 묶음이다.
@Entity
@Table(name = "PAYOUT_PAYOUT")
@NoArgsConstructor
@Getter
public class Payout extends BaseIdAndTime {
    @ManyToOne(fetch = LAZY)
    private PayoutMember payee;

    // null 이면 아직 집행되지 않은, 열려 있는 정산서다.
    @Setter
    private LocalDateTime payoutDate;

    // 항목 금액의 합계. addItem() 으로만 바뀐다.
    private long amount;

    @OneToMany(mappedBy = "payout", cascade = {PERSIST, REMOVE}, orphanRemoval = true)
    private List<PayoutItem> items = new ArrayList<>();

    public Payout(PayoutMember payee) {
        this.payee = payee;
    }

    // 항목을 추가하면서 합계도 함께 올린다. 항목과 합계가 어긋나지 않게 엔티티가 책임진다.
    public PayoutItem addItem(PayoutEventType eventType, String relTypeCode, int relId, LocalDateTime paymentDate, PayoutMember payer, PayoutMember payee, long amount) {
        PayoutItem payoutItem = new PayoutItem(this, eventType, relTypeCode, relId, paymentDate, payer, payee, amount);

        items.add(payoutItem);

        this.amount += amount;

        return payoutItem;
    }
}
