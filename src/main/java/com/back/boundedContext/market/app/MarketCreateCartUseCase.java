package com.back.boundedContext.market.app;

import com.back.boundedContext.market.domain.Cart;
import com.back.boundedContext.market.domain.MarketMember;
import com.back.boundedContext.market.out.CartRepository;
import com.back.boundedContext.market.out.MarketMemberRepository;
import com.back.global.rsData.RsData;
import com.back.shared.market.dto.MarketMemberDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 회원의 장바구니를 만든다. 트랜잭션은 Facade 가 건다.
@Service
@RequiredArgsConstructor
public class MarketCreateCartUseCase {
    private final MarketMemberRepository marketMemberRepository;
    private final CartRepository cartRepository;

    public RsData<Cart> createCart(MarketMemberDto buyer) {
        // id 만 가진 참조를 얻는다. 연관관계를 맺는 데는 이것으로 충분하다.
        MarketMember buyerRef = marketMemberRepository.getReferenceById(buyer.getId());

        Cart cart = cartRepository.save(new Cart(buyerRef));

        return new RsData<>("201-1", "장바구니가 생성되었습니다.", cart);
    }
}
