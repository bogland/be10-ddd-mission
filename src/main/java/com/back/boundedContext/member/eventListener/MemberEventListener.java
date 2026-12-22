package com.back.boundedContext.member.eventListener;

import com.back.boundedContext.member.entity.Member;
import com.back.boundedContext.member.service.MemberService;
import com.back.shared.post.event.PostCommentCreatedEvent;
import com.back.shared.post.event.PostCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import static org.springframework.transaction.annotation.Propagation.REQUIRES_NEW;
import static org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT;

// 활동점수 정책은 회원 모듈의 것이다. 글 모듈은 사실만 알리고, 점수는 여기서 올린다.
@Component
@RequiredArgsConstructor
public class MemberEventListener {
    private final MemberService memberService;

    // AFTER_COMMIT : 글 작성이 커밋된 뒤에만 실행한다.
    // REQUIRES_NEW : 이미 커밋이 끝난 시점이므로 새 트랜잭션을 열어야 점수 변경이 저장된다.
    @TransactionalEventListener(phase = AFTER_COMMIT)
    @Transactional(propagation = REQUIRES_NEW)
    public void handle(PostCreatedEvent event) {
        Member member = memberService.findById(event.getPost().getAuthorId()).orElseThrow();

        member.increaseActivityScore(3);
    }

    @TransactionalEventListener(phase = AFTER_COMMIT)
    @Transactional(propagation = REQUIRES_NEW)
    public void handle(PostCommentCreatedEvent event) {
        Member member = memberService.findById(event.getPostComment().getAuthorId()).orElseThrow();

        member.increaseActivityScore(1);
    }
}
