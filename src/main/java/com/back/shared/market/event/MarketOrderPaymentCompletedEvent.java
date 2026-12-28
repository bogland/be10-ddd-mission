package com.back.shared.market.event;

import com.back.shared.market.dto.OrderDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "주문 결제가 끝났다"는 사실. 마켓은 이 뒤에 무슨 일이 일어나는지(정산) 모른다.
@AllArgsConstructor
@Getter
public class MarketOrderPaymentCompletedEvent {
    private final OrderDto order;
}
