package com.back.boundedContext.cash.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class WalletTest {
    private Wallet newWallet() {
        LocalDateTime now = LocalDateTime.now();
        CashMember holder = new CashMember(4, now, now, "user1", "", "사용자1", 0);

        return new Wallet(holder);
    }

    @Test
    @DisplayName("지갑의 id 는 주인의 id 와 같다")
    void t1() {
        Wallet wallet = newWallet();

        assertThat(wallet.getId()).isEqualTo(4);
        assertThat(wallet.getBalance()).isZero();
        assertThat(wallet.hasBalance()).isFalse();
    }

    @Test
    @DisplayName("입금하면 잔액이 늘고, 그 시점의 잔액이 담긴 로그가 남는다")
    void t2() {
        Wallet wallet = newWallet();

        wallet.credit(150_000, CashLog.EventType.충전__무통장입금);
        wallet.credit(100_000, CashLog.EventType.충전__무통장입금);

        assertThat(wallet.getBalance()).isEqualTo(250_000);
        assertThat(wallet.getCashLogs()).extracting(CashLog::getAmount).containsExactly(150_000L, 100_000L);
        assertThat(wallet.getCashLogs()).extracting(CashLog::getBalance).containsExactly(150_000L, 250_000L);
    }

    @Test
    @DisplayName("출금하면 잔액이 줄고, 로그의 금액은 음수로 남는다")
    void t3() {
        Wallet wallet = newWallet();

        wallet.credit(150_000, CashLog.EventType.충전__무통장입금);
        wallet.debit(40_000, CashLog.EventType.사용__주문결제, "Order", 7);

        assertThat(wallet.getBalance()).isEqualTo(110_000);

        CashLog debitLog = wallet.getCashLogs().get(1);

        assertThat(debitLog.getAmount()).isEqualTo(-40_000);
        assertThat(debitLog.getBalance()).isEqualTo(110_000);
        assertThat(debitLog.getEventType()).isEqualTo(CashLog.EventType.사용__주문결제);
        assertThat(debitLog.getRelTypeCode()).isEqualTo("Order");
        assertThat(debitLog.getRelId()).isEqualTo(7);
    }

    @Test
    @DisplayName("관련 대상을 주지 않으면 지갑 주인이 관련 대상으로 기록된다")
    void t4() {
        Wallet wallet = newWallet();

        wallet.credit(50_000, CashLog.EventType.충전__무통장입금);

        CashLog log = wallet.getCashLogs().getFirst();

        assertThat(log.getRelTypeCode()).isEqualTo("CashMember");
        assertThat(log.getRelId()).isEqualTo(4);
    }
}
