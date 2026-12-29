package com.back.boundedContext.payout.domain;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// 정산 모듈의 정책 값. 숫자는 application.yml 에서 받는다.
@Service
public class PayoutPolicy {
    // 결제 후 이 기간(일)이 지나야 정산 대상이 된다. 그 전에는 환불될 수 있다.
    public static int PAYOUT_READY_WAITING_DAYS;

    @Value("${custom.payout.readyWaitingDays}")
    public void setPayoutReadyWaitingDays(int payoutReadyWaitingDays) {
        PAYOUT_READY_WAITING_DAYS = payoutReadyWaitingDays;
    }
}
