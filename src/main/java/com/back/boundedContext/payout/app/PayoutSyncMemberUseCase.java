package com.back.boundedContext.payout.app;

import com.back.boundedContext.payout.domain.PayoutMember;
import com.back.boundedContext.payout.out.PayoutMemberRepository;
import com.back.global.eventPublisher.EventPublisher;
import com.back.shared.member.dto.MemberDto;
import com.back.shared.payout.event.PayoutMemberCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PayoutSyncMemberUseCase {
    private final PayoutMemberRepository payoutMemberRepository;
    private final EventPublisher eventPublisher;

    // 원본 회원의 id, 날짜를 그대로 복제본에 넣는다. password 는 비워 둔다.
    public PayoutMember syncMember(MemberDto member) {
        // 저장하기 전에 확인해야 한다. 저장한 뒤에는 항상 존재한다.
        boolean isNew = !payoutMemberRepository.existsById(member.getId());

        PayoutMember payoutMember = payoutMemberRepository.save(
                new PayoutMember(
                        member.getId(),
                        member.getCreateDate(),
                        member.getModifyDate(),
                        member.getUsername(),
                        "",
                        member.getNickname(),
                        member.getActivityScore()
                )
        );

        // 처음 만들어진 경우에만 알린다. 수정 동기화 때는 정산서를 또 만들면 안 된다.
        if (isNew) {
            eventPublisher.publish(new PayoutMemberCreatedEvent(payoutMember.toDto()));
        }

        return payoutMember;
    }
}
