package com.back.boundedContext.payout.domain;

import com.back.global.jpa.entity.BaseIdAndTime;
import com.back.shared.payout.dto.PayoutDto;
import com.back.shared.payout.event.PayoutCompletedEvent;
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

    // 집행한다. 집행 시각이 채워지면 닫힌 정산서가 되어 더 이상 항목이 담기지 않는다.
    // 돈을 옮기는 것은 캐시 모듈의 일이라, 집행되었다는 사실만 알린다.
    public void completePayout() {
        this.payoutDate = LocalDateTime.now();

        publishEvent(new PayoutCompletedEvent(toDto()));
    }

    // 다른 모듈에 넘길 값만 담아 DTO 로 만든다. shared 는 엔티티를 몰라도 된다.
    public PayoutDto toDto() {
        return new PayoutDto(
                getId(),
                getCreateDate(),
                getModifyDate(),
                payee.getId(),
                payee.getNickname(),
                payoutDate,
                amount,
                payee.isSystem()
        );
    }
}
