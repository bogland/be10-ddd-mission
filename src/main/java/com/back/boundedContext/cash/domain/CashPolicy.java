package com.back.boundedContext.cash.domain;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// 캐시 모듈의 정책 값. 숫자는 application.yml 에서 받는다.
@Service
public class CashPolicy {
    // 결제된 돈을 정산 전까지 맡아 두는 holding 회원의 id (초기 데이터에서 두 번째로 만든 회원)
    public static int HOLDING_MEMBER_ID;

    @Value("${custom.global.holdingMemberId}")
    public void setHoldingMemberId(int id) {
        HOLDING_MEMBER_ID = id;
    }
}
