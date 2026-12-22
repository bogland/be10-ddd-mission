package com.back.initData;

import com.back.service.MemberService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.transaction.annotation.Transactional;

@Configuration
@Slf4j
public class DataInit {
    // 같은 클래스 안에서 직접 호출하면 @Transactional 이 적용되지 않으므로, 프록시(self)를 거쳐 호출한다.
    private final DataInit self;
    private final MemberService memberService;

    public DataInit(@Lazy DataInit self, MemberService memberService) {
        this.self = self;
        this.memberService = memberService;
    }

    @Bean
    public ApplicationRunner baseInitDataRunner() {
        return _ -> self.makeBaseMembers();
    }

    @Transactional
    public void makeBaseMembers() {
        // 이미 회원이 있으면 건너뛴다.
        if (memberService.count() > 0) return;

        memberService.join("system", "1234", "시스템");
        memberService.join("holding", "1234", "홀딩");
        memberService.join("admin", "1234", "관리자");
        memberService.join("user1", "1234", "사용자1");
        memberService.join("user2", "1234", "사용자2");
        memberService.join("user3", "1234", "사용자3");

        log.debug("기본 회원 {}명 생성", memberService.count());
    }
}
