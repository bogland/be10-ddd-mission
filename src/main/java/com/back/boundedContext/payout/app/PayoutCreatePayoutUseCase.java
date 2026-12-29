package com.back.boundedContext.payout.app;

import com.back.boundedContext.payout.domain.Payout;
import com.back.boundedContext.payout.domain.PayoutMember;
import com.back.boundedContext.payout.out.PayoutMemberRepository;
import com.back.boundedContext.payout.out.PayoutRepository;
import com.back.shared.payout.dto.PayoutMemberDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 수령인의 열려 있는 정산서를 미리 하나 만들어 둔다. 금액은 0 에서 시작한다.
@Service
@RequiredArgsConstructor
public class PayoutCreatePayoutUseCase {
    private final PayoutRepository payoutRepository;
    private final PayoutMemberRepository payoutMemberRepository;

    public Payout createPayout(PayoutMemberDto payee) {
        // 수령인의 값은 필요 없고 FK 로 연결만 하면 되므로, 조회하지 않고 참조만 얻는다.
        PayoutMember payoutMember = payoutMemberRepository.getReferenceById(payee.getId());

        return payoutRepository.save(new Payout(payoutMember));
    }
}
