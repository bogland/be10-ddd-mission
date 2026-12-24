package com.back.boundedContext.market.domain;

import com.back.global.jpa.entity.BaseManualIdAndTime;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.PERSIST;
import static jakarta.persistence.CascadeType.REMOVE;
import static jakarta.persistence.FetchType.LAZY;

// 회원당 1개인 장바구니. id 는 주인(buyer)의 id 와 같다.
@Entity
@Table(name = "MARKET_CART")
@NoArgsConstructor
@Getter
public class Cart extends BaseManualIdAndTime {
    @ManyToOne(fetch = LAZY)
    private MarketMember buyer;

    @OneToMany(mappedBy = "cart", cascade = {PERSIST, REMOVE}, orphanRemoval = true)
    private List<CartItem> items = new ArrayList<>();

    private int itemsCount;

    public Cart(MarketMember buyer) {
        super(buyer.getId());
        this.buyer = buyer;
    }

    public boolean hasItems() {
        return itemsCount > 0;
    }

    // 품목은 장바구니 없이 존재할 수 없으므로, 장바구니가 품목 생성을 책임진다.
    public void addItem(Product product) {
        CartItem cartItem = new CartItem(this, product);

        items.add(cartItem);
        itemsCount++;
    }

    // 목록과 개수를 함께 비운다. 개수를 그대로 두면 품목이 없는데도 hasItems() 가 true 가 된다.
    public void clearItems() {
        items.clear();
        itemsCount = 0;
    }
}
