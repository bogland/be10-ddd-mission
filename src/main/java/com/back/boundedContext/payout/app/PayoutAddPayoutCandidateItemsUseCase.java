package com.back.boundedContext.payout.app;

import com.back.shared.market.dto.OrderDto;
import com.back.shared.market.dto.OrderItemDto;
import com.back.shared.market.out.MarketApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

// 결제가 끝난 주문에서 정산 후보를 만든다.
// 이벤트에는 품목 목록이 없으므로 마켓 API 로 받아 온다. 지금은 받아 온 품목을 로그로만 확인한다. (44강에서 채운다)
@Slf4j
@Service
@RequiredArgsConstructor
public class PayoutAddPayoutCandidateItemsUseCase {
    private final MarketApiClient marketApiClient;

    public void addPayoutCandidateItems(OrderDto order) {
        List<OrderItemDto> items = marketApiClient.getOrderItems(order.getId());

        items.forEach(item -> log.debug("orderItem.id : {}", item.getId()));
    }
}
