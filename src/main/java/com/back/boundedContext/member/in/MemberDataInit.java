package com.back.boundedContext.member.in;

import com.back.boundedContext.member.app.MemberFacade;
import com.back.boundedContext.member.domain.Member;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

// 회원 모듈의 초기 데이터
@Configuration
@Slf4j
public class MemberDataInit {
    // 같은 클래스 안에서 직접 호출하면 @Transactional 이 적용되지 않으므로, 프록시(self)를 거쳐 호출한다.
    private final MemberDataInit self;
    private final MemberFacade memberFacade;

    public MemberDataInit(@Lazy MemberDataInit self, MemberFacade memberFacade) {
        this.self = self;
        this.memberFacade = memberFacade;
    }

    // 글 초기화보다 먼저 실행된다. 회원 가입 이벤트로 PostMember 가 만들어져야 글을 쓸 수 있다.
    @Bean
    @Order(1)
    public ApplicationRunner memberDataInitApplicationRunner() {
        return _ -> {
            self.makeBaseMembers();
        };
    }

    @Transactional
    public void makeBaseMembers() {
        // 이미 회원이 있으면 건너뛴다.
        if (memberFacade.count() > 0) return;

        Member system = memberFacade.join("system", "1234", "시스템").getData();
        Member holding = memberFacade.join("holding", "1234", "홀딩").getData();
        Member admin = memberFacade.join("admin", "1234", "관리자").getData();
        Member user1 = memberFacade.join("user1", "1234", "사용자1").getData();
        Member user2 = memberFacade.join("user2", "1234", "사용자2").getData();
        Member user3 = memberFacade.join("user3", "1234", "사용자3").getData();

        log.debug("기본 회원 {}명 생성", memberFacade.count());
    }
}
