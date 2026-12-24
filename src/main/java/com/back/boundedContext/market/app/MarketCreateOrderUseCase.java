package com.back.boundedContext.market.app;

import com.back.boundedContext.market.domain.Cart;
import com.back.boundedContext.market.domain.Order;
import com.back.boundedContext.market.out.OrderRepository;
import com.back.global.rsData.RsData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 장바구니의 내용으로 주문을 만들고 장바구니를 비운다. 트랜잭션은 Facade 가 건다.
@Service
@RequiredArgsConstructor
public class MarketCreateOrderUseCase {
    private final OrderRepository orderRepository;

    public RsData<Order> createOrder(Cart cart) {
        Order order = orderRepository.save(new Order(cart));

        cart.clearItems();

        return new RsData<>("201-1", "%d번 주문이 생성되었습니다.".formatted(order.getId()), order);
    }
}
