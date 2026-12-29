package com.back.shared.market.dto;

import com.back.standard.modelType.HasModelTypeCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

// 모듈 사이를 오가는 주문 품목 정보. 정산에 필요한 구매자, 판매자, 금액, 정산 비율을 담는다.
@AllArgsConstructor
@Getter
public class OrderItemDto implements HasModelTypeCode {
    private final int id;
    private final LocalDateTime createDate;
    private final LocalDateTime modifyDate;
    private final int orderId;
    private final int buyerId;
    private final String buyerName;
    private final int sellerId;
    private final String sellerName;
    private final int productId;
    private final String productName;
    private final long price;
    private final long salePrice;
    private final double payoutRate;
    // 마켓이 계산해서 넘겨주는 값. 받는 쪽은 다시 계산하지 않고 그대로 쓴다.
    private final long payoutFee;
    private final long salePriceWithoutFee;

    // 엔티티 OrderItem 의 getModelTypeCode() 와 같은 값이어야 한다.
    @Override
    public String getModelTypeCode() {
        return "OrderItem";
    }
}
