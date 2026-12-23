package com.back.shared.member.event;

import com.back.shared.member.dto.MemberDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "회원이 가입했다"는 사실
@Getter
@AllArgsConstructor
public class MemberJoinedEvent {
    private final MemberDto member;
}
