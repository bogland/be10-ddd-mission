package com.back.boundedContext.payout.app;

import com.back.shared.market.dto.OrderDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// 결제가 끝난 주문에서 정산 후보를 만든다. 지금은 이벤트가 이어지는지 확인하려고 로그만 찍는다. (43~44강에서 채운다)
@Slf4j
@Service
public class PayoutAddPayoutCandidateItemsUseCase {
    public void addPayoutCandidateItems(OrderDto order) {
        log.debug("addPayoutCandidateItems.order: {}", order.getId());
    }
}
