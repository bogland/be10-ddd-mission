package com.back.shared.payout.event;

import com.back.shared.payout.dto.PayoutDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "정산서가 집행되었다"는 사실. 캐시 모듈은 돈을 옮기고, 정산 모듈은 수령인의 새 정산서를 만든다.
@AllArgsConstructor
@Getter
public class PayoutCompletedEvent {
    private final PayoutDto payout;
}
