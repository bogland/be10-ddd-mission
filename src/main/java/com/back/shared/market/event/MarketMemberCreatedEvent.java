package com.back.shared.market.event;

import com.back.shared.market.dto.MarketMemberDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "마켓 모듈에 회원이 새로 만들어졌다"는 사실
@Getter
@AllArgsConstructor
public class MarketMemberCreatedEvent {
    private final MarketMemberDto member;
}
