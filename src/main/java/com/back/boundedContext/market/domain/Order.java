package com.back.boundedContext.market.domain;

import com.back.global.jpa.entity.BaseIdAndTime;
import com.back.shared.market.dto.OrderDto;
import com.back.shared.market.event.MarketOrderPaymentCompletedEvent;
import com.back.shared.market.event.MarketOrderPaymentRequestedEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.PERSIST;
import static jakarta.persistence.CascadeType.REMOVE;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "MARKET_ORDER")
@NoArgsConstructor
@Getter
public class Order extends BaseIdAndTime {
    @ManyToOne(fetch = LAZY)
    private MarketMember buyer;
    // 주문을 취소한 시각. 값이 있으면 취소된 주문이다.
    private LocalDateTime cancelDate;
    // 결제를 요청한 시각. 결제에 실패하면 다시 비운다.
    private LocalDateTime requestPaymentDate;
    // 결제가 완료된 시각. 값이 있으면 결제된 주문이다.
    private LocalDateTime paymentDate;
    // 품목들의 정가 합계, 판매가 합계
    private long price;
    private long salePrice;

    @OneToMany(mappedBy = "order", cascade = {PERSIST, REMOVE}, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    // 장바구니에 담긴 상품들로 주문을 만든다.
    public Order(Cart cart) {
        this.buyer = cart.getBuyer();

        cart.getItems().forEach(item -> addItem(item.getProduct()));
    }

    // 주문 당시의 상품명과 가격을 품목에 복사한다. 이후 상품이 바뀌어도 주문은 그대로다.
    public void addItem(Product product) {
        OrderItem orderItem = new OrderItem(
                this,
                product,
                product.getName(),
                product.getPrice(),
                product.getSalePrice()
        );

        items.add(orderItem);

        price += product.getPrice();
        salePrice += product.getSalePrice();
    }

    // 결제를 요청한다. 요청 시각을 먼저 기록한 뒤에 DTO 를 만들어야 이벤트에 그 값이 담긴다.
    public void requestPayment(long pgPaymentAmount) {
        requestPaymentDate = LocalDateTime.now();

        publishEvent(new MarketOrderPaymentRequestedEvent(toDto(), pgPaymentAmount));
    }

    // 결제 실패 시 요청을 되돌린다. (보상)
    public void cancelRequestPayment() {
        requestPaymentDate = null;
    }

    public void completePayment() {
        paymentDate = LocalDateTime.now();

        // 결제가 끝났다는 사실만 알린다. 누가 듣는지는 모른다.
        publishEvent(new MarketOrderPaymentCompletedEvent(toDto()));
    }

    public boolean isPaid() {
        return paymentDate != null;
    }

    public boolean isCanceled() {
        return cancelDate != null;
    }

    // 결제를 요청했지만 아직 완료도 취소도 되지 않은 상태
    public boolean isPaymentInProgress() {
        return requestPaymentDate != null && paymentDate == null && cancelDate == null;
    }

    // 다른 모듈에 넘길 값만 담아 DTO 로 만든다. shared 는 엔티티를 몰라도 된다.
    public OrderDto toDto() {
        return new OrderDto(
                getId(),
                getCreateDate(),
                getModifyDate(),
                buyer.getId(),
                buyer.getNickname(),
                price,
                salePrice,
                requestPaymentDate,
                paymentDate
        );
    }
}
