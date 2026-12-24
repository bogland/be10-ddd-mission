package com.back.boundedContext.market.domain;

import com.back.global.jpa.entity.BaseIdAndTime;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "MARKET_ORDER_ITEM")
@NoArgsConstructor
@Getter
public class OrderItem extends BaseIdAndTime {
    @ManyToOne(fetch = LAZY)
    private Order order;

    @ManyToOne(fetch = LAZY)
    private Product product;

    // 상품을 참조하면서도 주문 당시의 값을 따로 저장한다.
    private String productName;
    private long price;
    private long salePrice;
    // 정산 비율도 주문 당시의 값으로 고정한다. 정책이 바뀌어도 과거 주문은 그대로 정산된다.
    private double payoutRate = MarketPolicy.PRODUCT_PAYOUT_RATE;

    // 같은 패키지의 Order 만 만들 수 있다. 바깥에서는 order.addItem() 을 쓴다.
    OrderItem(Order order, Product product, String productName, long price, long salePrice) {
        this.order = order;
        this.product = product;
        this.productName = productName;
        this.price = price;
        this.salePrice = salePrice;
    }
}
