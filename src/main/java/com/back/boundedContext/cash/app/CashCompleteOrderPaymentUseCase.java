package com.back.boundedContext.cash.app;

import com.back.boundedContext.cash.domain.CashLog;
import com.back.boundedContext.cash.domain.Wallet;
import com.back.global.eventPublisher.EventPublisher;
import com.back.shared.cash.event.CashOrderPaymentFailedEvent;
import com.back.shared.cash.event.CashOrderPaymentSucceededEvent;
import com.back.shared.market.dto.OrderDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 주문 결제를 지갑에서 처리하고, 결과를 이벤트로 알린다. 트랜잭션은 Facade 가 건다.
// 어떤 경로(이벤트, API 등)로 호출됐는지는 모른다. 필요한 값만 받는다.
@Service
@RequiredArgsConstructor
public class CashCompleteOrderPaymentUseCase {
    private final CashSupport cashSupport;
    private final EventPublisher eventPublisher;

    public void completeOrderPayment(OrderDto order, long pgPaymentAmount) {
        Wallet customerWallet = cashSupport.findWalletByHolderId(order.getCustomerId()).orElseThrow();
        Wallet holdingWallet = cashSupport.findHoldingWallet().orElseThrow();

        // PG 로 결제한 금액이 있으면 먼저 구매자 지갑에 충전한다.
        if (pgPaymentAmount > 0) {
            customerWallet.credit(
                    pgPaymentAmount,
                    CashLog.EventType.충전__PG결제_토스페이먼츠,
                    order.getModelTypeCode(),
                    order.getId()
            );
        }

        boolean canPay = customerWallet.getBalance() >= order.getSalePrice();

        if (!canPay) {
            eventPublisher.publish(
                    new CashOrderPaymentFailedEvent(
                            "400-1",
                            "충전은 완료했지만 %d번 주문을 결제완료처리를 하기에는 예치금이 부족합니다.".formatted(order.getId()),
                            order,
                            pgPaymentAmount,
                            order.getSalePrice() - customerWallet.getBalance()
                    )
            );

            return;
        }

        // 구매자 지갑에서 빼서 holding 지갑에 넣는다. 판매자에게는 정산 때 지급한다.
        customerWallet.debit(
                order.getSalePrice(),
                CashLog.EventType.사용__주문결제,
                order.getModelTypeCode(),
                order.getId()
        );

        holdingWallet.credit(
                order.getSalePrice(),
                CashLog.EventType.임시보관__주문결제,
                order.getModelTypeCode(),
                order.getId()
        );

        eventPublisher.publish(new CashOrderPaymentSucceededEvent(order, pgPaymentAmount));
    }
}
