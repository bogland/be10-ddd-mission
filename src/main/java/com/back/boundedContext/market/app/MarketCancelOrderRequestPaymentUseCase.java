package com.back.boundedContext.market.app;

import com.back.boundedContext.market.domain.Order;
import com.back.boundedContext.market.out.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 결제에 실패한 주문의 결제 요청을 되돌린다. (보상)
@Service
@RequiredArgsConstructor
public class MarketCancelOrderRequestPaymentUseCase {
    private final OrderRepository orderRepository;

    public void cancelRequestPayment(int orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow();

        order.cancelRequestPayment();
    }
}
