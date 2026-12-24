package com.back.boundedContext.cash.in;

import com.back.boundedContext.cash.app.CashFacade;
import com.back.boundedContext.cash.domain.CashLog;
import com.back.boundedContext.cash.domain.CashMember;
import com.back.boundedContext.cash.domain.Wallet;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

// 캐시 모듈의 초기 데이터
@Configuration
@Slf4j
public class CashDataInit {
    // 같은 클래스 안에서 직접 호출하면 @Transactional 이 적용되지 않으므로, 프록시(self)를 거쳐 호출한다.
    private final CashDataInit self;
    private final CashFacade cashFacade;

    public CashDataInit(@Lazy CashDataInit self, CashFacade cashFacade) {
        this.self = self;
        this.cashFacade = cashFacade;
    }

    // 회원 초기화(@Order(1)) 뒤에 실행된다. 가입 이벤트로 CashMember 와 지갑이 만들어져 있어야 한다.
    @Bean
    @Order(2)
    public ApplicationRunner cashDataInitApplicationRunner() {
        return _ -> {
            self.makeBaseCredits();
        };
    }

    @Transactional
    public void makeBaseCredits() {
        CashMember user1 = cashFacade.findMemberByUsername("user1").orElseThrow();
        CashMember user2 = cashFacade.findMemberByUsername("user2").orElseThrow();

        Wallet user1Wallet = cashFacade.findWalletByHolder(user1).orElseThrow();

        // 이미 입금되어 있으면 건너뛴다.
        if (user1Wallet.hasBalance()) return;

        // 로그를 따로 save 하지 않는다. 트랜잭션이 끝날 때 지갑의 변경과 함께 저장된다.
        user1Wallet.credit(150_000, CashLog.EventType.충전__무통장입금);
        user1Wallet.credit(100_000, CashLog.EventType.충전__무통장입금);
        user1Wallet.credit(50_000, CashLog.EventType.충전__무통장입금);

        Wallet user2Wallet = cashFacade.findWalletByHolder(user2).orElseThrow();

        user2Wallet.credit(150_000, CashLog.EventType.충전__무통장입금);
    }
}
