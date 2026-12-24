package com.back.boundedContext.market.domain;

import com.back.global.jpa.entity.BaseIdAndTime;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "MARKET_PRODUCT")
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class Product extends BaseIdAndTime {
    @ManyToOne(fetch = LAZY)
    private MarketMember seller;
    // 무엇을 상품으로 만들었는지 값으로만 가진다. 글 엔티티를 참조하지 않으므로 글 모듈과 결합이 없다.
    private String sourceTypeCode; // 예: "Post"
    private int sourceId;          // 예: 글 번호
    // 상품을 만들 때 글의 제목과 내용을 복사해 둔다. 이후 글이 바뀌어도 상품은 그대로다.
    private String name;
    private String description;
    private long price;     // 정가
    private long salePrice; // 실제 판매가
}
