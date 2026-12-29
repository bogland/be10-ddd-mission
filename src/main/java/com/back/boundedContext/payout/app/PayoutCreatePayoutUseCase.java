package com.back.boundedContext.payout.app;

import com.back.boundedContext.payout.domain.Payout;
import com.back.boundedContext.payout.domain.PayoutMember;
import com.back.boundedContext.payout.out.PayoutMemberRepository;
import com.back.boundedContext.payout.out.PayoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 수령인의 열려 있는 정산서를 미리 하나 만들어 둔다. 금액은 0 에서 시작한다.
@Service
@RequiredArgsConstructor
public class PayoutCreatePayoutUseCase {
    private final PayoutRepository payoutRepository;
    private final PayoutMemberRepository payoutMemberRepository;

    // 회원 생성 이벤트와 정산 완료 이벤트 양쪽에서 부른다. 둘이 공통으로 가진 값이 수령인 id 다.
    public Payout createPayout(int payeeId) {
        // 수령인의 값은 필요 없고 FK 로 연결만 하면 되므로, 조회하지 않고 참조만 얻는다.
        PayoutMember payoutMember = payoutMemberRepository.getReferenceById(payeeId);

        return payoutRepository.save(new Payout(payoutMember));
    }
}
