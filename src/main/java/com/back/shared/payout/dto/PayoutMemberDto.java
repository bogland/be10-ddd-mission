package com.back.shared.payout.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

// 이벤트에 실어 보내는 정산 모듈의 회원 정보
@AllArgsConstructor
@Getter
public class PayoutMemberDto {
    private final int id;
    private final LocalDateTime createDate;
    private final LocalDateTime modifyDate;
    private final String username;
    private final String nickname;
    private final int activityScore;
}
