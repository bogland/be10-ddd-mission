package com.back.shared.payout.event;

import com.back.shared.payout.dto.PayoutMemberDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "정산 모듈에 회원이 새로 만들어졌다"는 사실
@Getter
@AllArgsConstructor
public class PayoutMemberCreatedEvent {
    private final PayoutMemberDto member;
}
