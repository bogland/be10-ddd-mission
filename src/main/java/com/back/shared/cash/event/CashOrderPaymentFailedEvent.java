package com.back.shared.cash.event;

import com.back.shared.market.dto.OrderDto;
import com.back.standard.resultType.ResultType;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "주문 결제에 실패했다"는 사실. 마켓 모듈이 듣고 결제 요청을 취소한다.
@AllArgsConstructor
@Getter
public class CashOrderPaymentFailedEvent implements ResultType {
    private final String resultCode;
    private final String msg;
    private final OrderDto order;
    private final long pgPaymentAmount;
    // 부족한 금액 = 주문 판매가 - 현재 잔액
    private final long shortfallAmount;
}
