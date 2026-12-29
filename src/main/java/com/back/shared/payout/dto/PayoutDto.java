package com.back.shared.payout.dto;

import com.back.standard.modelType.HasModelTypeCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

// 모듈 사이를 오가는 정산서 정보. 캐시 모듈이 이것을 보고 돈을 옮긴다.
@AllArgsConstructor
@Getter
public class PayoutDto implements HasModelTypeCode {
    private final int id;
    private final LocalDateTime createDate;
    private final LocalDateTime modifyDate;
    private final int payeeId;
    private final String payeeName;
    private final LocalDateTime payoutDate;
    private final long amount;
    // 수령인이 system 이면 수수료 정산, 아니면 판매 대금 정산이다.
    private final boolean payeeSystem;

    // 엔티티 Payout 의 getModelTypeCode() 와 같은 값이어야 한다.
    @Override
    public String getModelTypeCode() {
        return "Payout";
    }
}
