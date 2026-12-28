package com.back.boundedContext.payout.domain;

import com.back.shared.member.domain.ReplicaMember;
import com.back.shared.payout.dto.PayoutMemberDto;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 정산 모듈이 가진 회원 복제본. 정산금을 받는 수령인으로 쓰인다.
@Entity
@Table(name = "PAYOUT_MEMBER")
@Getter
@NoArgsConstructor
public class PayoutMember extends ReplicaMember {
    public PayoutMember(int id, LocalDateTime createDate, LocalDateTime modifyDate, String username, String password, String nickname, int activityScore) {
        super(id, createDate, modifyDate, username, password, nickname, activityScore);
    }

    // 다른 모듈에 넘길 값만 담아 DTO 로 만든다. shared 는 엔티티를 몰라도 된다.
    public PayoutMemberDto toDto() {
        return new PayoutMemberDto(
                getId(),
                getCreateDate(),
                getModifyDate(),
                getUsername(),
                getNickname(),
                getActivityScore()
        );
    }
}
