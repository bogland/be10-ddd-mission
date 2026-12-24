package com.back.boundedContext.cash.app;

import com.back.boundedContext.cash.domain.CashMember;
import com.back.boundedContext.cash.out.CashMemberRepository;
import com.back.shared.member.dto.MemberDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 원본 회원을 캐시 모듈의 복제본으로 동기화한다. 트랜잭션은 Facade 가 건다.
@Service
@RequiredArgsConstructor
public class CashSyncMemberUseCase {
    private final CashMemberRepository cashMemberRepository;

    // 원본 회원의 id, 날짜를 그대로 복제본에 넣는다. 캐시 모듈은 로그인을 다루지 않으므로 password 는 비워 둔다.
    public CashMember syncMember(MemberDto member) {
        CashMember cashMember = new CashMember(
                member.getId(),
                member.getCreateDate(),
                member.getModifyDate(),
                member.getUsername(),
                "",
                member.getNickname(),
                member.getActivityScore()
        );

        return cashMemberRepository.save(cashMember);
    }
}
