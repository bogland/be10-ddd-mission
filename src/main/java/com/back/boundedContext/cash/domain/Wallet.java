package com.back.boundedContext.cash.domain;

import com.back.global.jpa.entity.BaseManualIdAndTime;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static jakarta.persistence.FetchType.LAZY;

// 회원 1명당 1개인 지갑. 지갑의 id 는 주인(holder)의 id 와 같다.
@Entity
@Table(name = "CASH_WALLET")
@Getter
@NoArgsConstructor
public class Wallet extends BaseManualIdAndTime {
    @ManyToOne(fetch = LAZY)
    private CashMember holder;

    public Wallet(CashMember holder) {
        super(holder.getId());
        this.holder = holder;
    }
}
