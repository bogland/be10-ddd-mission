package com.back.boundedContext.payout.in;

import com.back.boundedContext.payout.app.PayoutFacade;
import com.back.boundedContext.payout.domain.PayoutPolicy;
import com.back.standard.ut.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// 정산 모듈의 초기 데이터
@Configuration
@Slf4j
public class PayoutDataInit {
    // 같은 클래스 안에서 직접 호출하면 @Transactional 이 적용되지 않으므로, 프록시(self)를 거쳐 호출한다.
    private final PayoutDataInit self;
    private final PayoutFacade payoutFacade;

    public PayoutDataInit(@Lazy PayoutDataInit self, PayoutFacade payoutFacade) {
        this.self = self;
        this.payoutFacade = payoutFacade;
    }

    // 마켓 초기화(@Order(3)) 뒤에 실행된다. 1번 주문이 결제되어 정산 후보가 만들어져 있어야 한다.
    @Bean
    @Order(4)
    public ApplicationRunner payoutDataInitApplicationRunner() {
        return _ -> {
            self.forceMakePayoutReadyCandidatesItems();
            self.collectPayoutItemsMore();
        };
    }

    // 14일을 기다릴 수 없어서 넣은 실습용 코드. 후보의 결제 시각을 대기 기간보다 하루 더 전으로 바꾼다.
    // setter 를 열지 않으려고 리플렉션을 쓴다. 엔티티가 바뀌었으므로 트랜잭션이 끝날 때 DB 에 반영된다.
    @Transactional
    public void forceMakePayoutReadyCandidatesItems() {
        payoutFacade.findPayoutCandidateItems().forEach(item ->
                Util.reflection.setField(
                        item,
                        "paymentDate",
                        LocalDateTime.now().minusDays(PayoutPolicy.PAYOUT_READY_WAITING_DAYS + 1)
                )
        );
    }

    // 4건, 2건, 2건으로 나눠서 모은다. 나눠 불러도 빠짐없이, 겹치지 않게 처리되는지 보려는 것이다.
    @Transactional
    public void collectPayoutItemsMore() {
        payoutFacade.collectPayoutItemsMore(4);
        payoutFacade.collectPayoutItemsMore(2);
        payoutFacade.collectPayoutItemsMore(2);
    }
}
