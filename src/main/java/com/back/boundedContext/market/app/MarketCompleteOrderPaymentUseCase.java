package com.back.boundedContext.market.app;

import com.back.boundedContext.market.domain.Order;
import com.back.boundedContext.market.out.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 결제에 성공한 주문을 결제 완료로 바꾼다.
@Service
@RequiredArgsConstructor
public class MarketCompleteOrderPaymentUseCase {
    private final OrderRepository orderRepository;

    public void completePayment(int orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow();

        order.completePayment();
    }
}
