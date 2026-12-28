package com.back.shared.market.dto;

import com.back.standard.modelType.HasModelTypeCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

// 모듈 사이를 오가는 주문 정보. 엔티티 대신 필요한 값만 담는다.
@AllArgsConstructor
@Getter
public class OrderDto implements HasModelTypeCode {
    private final int id;
    private final LocalDateTime createDate;
    private final LocalDateTime modifyDate;
    private final int customerId;
    private final String customerName;
    private final long price;
    private final long salePrice;
    private final LocalDateTime requestPaymentDate;
    private final LocalDateTime paymentDate;

    // 엔티티 Order 의 getModelTypeCode() 와 같은 값이어야 한다.
    @Override
    public String getModelTypeCode() {
        return "Order";
    }
}
