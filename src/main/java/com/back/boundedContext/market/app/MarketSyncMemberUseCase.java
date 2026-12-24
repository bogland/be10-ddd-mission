package com.back.boundedContext.market.app;

import com.back.boundedContext.market.domain.MarketMember;
import com.back.boundedContext.market.out.MarketMemberRepository;
import com.back.global.eventPublisher.EventPublisher;
import com.back.shared.market.dto.MarketMemberDto;
import com.back.shared.market.event.MarketMemberCreatedEvent;
import com.back.shared.member.dto.MemberDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MarketSyncMemberUseCase {
    private final MarketMemberRepository marketMemberRepository;
    private final EventPublisher eventPublisher;

    // 원본 회원의 id, 날짜를 그대로 복제본에 넣는다. password 는 비워 둔다.
    public MarketMember syncMember(MemberDto member) {
        // 저장하기 전에 확인해야 한다. 저장한 뒤에는 항상 존재한다.
        boolean isNew = !marketMemberRepository.existsById(member.getId());

        MarketMember marketMember = marketMemberRepository.save(
                new MarketMember(
                        member.getId(),
                        member.getCreateDate(),
                        member.getModifyDate(),
                        member.getUsername(),
                        "",
                        member.getNickname(),
                        member.getActivityScore()
                )
        );

        // 처음 만들어진 경우에만 알린다. 수정 동기화 때는 장바구니를 또 만들면 안 된다.
        if (isNew) {
            eventPublisher.publish(new MarketMemberCreatedEvent(new MarketMemberDto(marketMember)));
        }

        return marketMember;
    }
}
