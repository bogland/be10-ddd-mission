package com.back.boundedContext.cash.domain;

import com.back.global.jpa.entity.BaseIdAndTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static jakarta.persistence.FetchType.LAZY;

// 지갑의 잔액이 바뀔 때마다 남는 기록. 잔액은 결과이고 CashLog 는 그 근거다.
@Entity
@Table(name = "CASH_CASH_LOG")
@Getter
@NoArgsConstructor
public class CashLog extends BaseIdAndTime {
    public enum EventType {
        충전__무통장입금,
        충전__PG결제_토스페이먼츠,
        출금__통장입금,
        사용__주문결제,
        임시보관__주문결제,
        정산지급__상품판매_수수료,
        정산수령__상품판매_수수료,
        정산지급__상품판매_대금,
        정산수령__상품판매_대금,
    }

    @Enumerated(EnumType.STRING)
    private EventType eventType;
    // 이 돈이 무엇 때문에 움직였는지 (예: 어느 주문)
    private String relTypeCode;
    private int relId;
    @ManyToOne(fetch = LAZY)
    private CashMember holder;
    @ManyToOne(fetch = LAZY)
    private Wallet wallet;
    // 입금은 +, 출금은 -
    private long amount;
    // 이 기록이 남은 시점의 잔액
    private long balance;

    // Wallet 의 credit(), debit() 를 통해서만 만들어진다.
    CashLog(EventType eventType, String relTypeCode, int relId, CashMember holder, Wallet wallet, long amount, long balance) {
        this.eventType = eventType;
        this.relTypeCode = relTypeCode;
        this.relId = relId;
        this.holder = holder;
        this.wallet = wallet;
        this.amount = amount;
        this.balance = balance;
    }
}
