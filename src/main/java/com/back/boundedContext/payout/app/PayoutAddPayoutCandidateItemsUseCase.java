package com.back.boundedContext.payout.app;

import com.back.boundedContext.payout.domain.PayoutCandidateItem;
import com.back.boundedContext.payout.domain.PayoutEventType;
import com.back.boundedContext.payout.domain.PayoutMember;
import com.back.boundedContext.payout.out.PayoutCandidateItemRepository;
import com.back.shared.market.dto.OrderDto;
import com.back.shared.market.dto.OrderItemDto;
import com.back.shared.market.out.MarketApiClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

// 결제가 끝난 주문에서 정산 후보를 만든다.
// 이벤트에는 품목 목록이 없으므로 마켓 API 로 받아 온다.
@Service
@RequiredArgsConstructor
public class PayoutAddPayoutCandidateItemsUseCase {
    private final MarketApiClient marketApiClient;
    private final PayoutSupport payoutSupport;
    private final PayoutCandidateItemRepository payoutCandidateItemRepository;

    public void addPayoutCandidateItems(OrderDto order) {
        marketApiClient.getOrderItems(order.getId())
                .forEach(orderItem -> makePayoutCandidateItems(order, orderItem));
    }

    // 주문 품목 1개에서 후보 2건을 만든다. 수수료는 system 에게, 판매 대금은 판매자에게 간다.
    // 금액은 마켓이 계산해서 넘겨준 값을 그대로 쓴다. 수수료율은 마켓의 규칙이다.
    private void makePayoutCandidateItems(OrderDto order, OrderItemDto orderItem) {
        PayoutMember system = payoutSupport.findSystemMember().orElseThrow();
        PayoutMember buyer = payoutSupport.findMemberById(orderItem.getBuyerId()).orElseThrow();
        PayoutMember seller = payoutSupport.findMemberById(orderItem.getSellerId()).orElseThrow();

        makePayoutCandidateItem(
                PayoutEventType.정산__상품판매_수수료,
                orderItem.getModelTypeCode(),
                orderItem.getId(),
                order.getPaymentDate(),
                buyer,
                system,
                orderItem.getPayoutFee()
        );

        makePayoutCandidateItem(
                PayoutEventType.정산__상품판매_대금,
                orderItem.getModelTypeCode(),
                orderItem.getId(),
                order.getPaymentDate(),
                buyer,
                seller,
                orderItem.getSalePriceWithoutFee()
        );
    }

    private void makePayoutCandidateItem(PayoutEventType eventType, String relTypeCode, int relId, LocalDateTime paymentDate, PayoutMember payer, PayoutMember payee, long amount) {
        payoutCandidateItemRepository.save(
                new PayoutCandidateItem(eventType, relTypeCode, relId, paymentDate, payer, payee, amount)
        );
    }
}
