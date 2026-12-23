package com.back.shared.member.event;

import com.back.shared.member.dto.MemberDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "회원 정보가 수정되었다"는 사실
@Getter
@AllArgsConstructor
public class MemberModifiedEvent {
    private final MemberDto member;
}
