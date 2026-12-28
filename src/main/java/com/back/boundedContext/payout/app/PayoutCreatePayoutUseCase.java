package com.back.boundedContext.payout.app;

import com.back.shared.payout.dto.PayoutMemberDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// 수령인의 정산서를 만든다. 지금은 이벤트가 이어지는지 확인하려고 로그만 찍는다. (42강에서 채운다)
@Slf4j
@Service
public class PayoutCreatePayoutUseCase {
    public void createPayout(PayoutMemberDto payee) {
        log.debug("createPayout.payee: {}", payee.getId());
    }
}
