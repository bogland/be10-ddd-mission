package com.back.shared.market.event;

import com.back.shared.market.dto.OrderDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "주문의 결제가 요청되었다"는 사실. 캐시 모듈이 듣고 지갑에서 돈을 옮긴다.
@AllArgsConstructor
@Getter
public class MarketOrderPaymentRequestedEvent {
    private final OrderDto order;
    // PG(토스페이먼츠 등)로 결제한 금액. 예치금만으로 결제하면 0 이다.
    private final long pgPaymentAmount;
}
