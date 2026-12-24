package com.back.boundedContext.cash.app;

import com.back.boundedContext.cash.domain.CashMember;
import com.back.boundedContext.cash.out.CashMemberRepository;
import com.back.global.eventPublisher.EventPublisher;
import com.back.shared.cash.dto.CashMemberDto;
import com.back.shared.cash.event.CashMemberCreatedEvent;
import com.back.shared.member.dto.MemberDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 원본 회원을 캐시 모듈의 복제본으로 동기화한다. 트랜잭션은 Facade 가 건다.
@Service
@RequiredArgsConstructor
public class CashSyncMemberUseCase {
    private final CashMemberRepository cashMemberRepository;
    private final EventPublisher eventPublisher;

    public CashMember syncMember(MemberDto member) {
        // 가입과 수정이 같은 메서드를 쓰므로, 저장하기 전에 새 회원인지 확인해 둔다.
        boolean isNew = !cashMemberRepository.existsById(member.getId());

        // 원본 회원의 id, 날짜를 그대로 복제본에 넣는다. 캐시 모듈은 로그인을 다루지 않으므로 password 는 비워 둔다.
        CashMember cashMember = cashMemberRepository.save(
                new CashMember(
                        member.getId(),
                        member.getCreateDate(),
                        member.getModifyDate(),
                        member.getUsername(),
                        "",
                        member.getNickname(),
                        member.getActivityScore()
                )
        );

        // 새 회원일 때만 알린다. 수정 때도 알리면 활동점수가 바뀔 때마다 지갑을 또 만들려고 한다.
        if (isNew) {
            eventPublisher.publish(new CashMemberCreatedEvent(new CashMemberDto(cashMember)));
        }

        return cashMember;
    }
}
