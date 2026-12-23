package com.back.boundedContext.post.app;

import com.back.boundedContext.member.app.MemberFacade;
import com.back.boundedContext.member.domain.Member;
import com.back.boundedContext.post.domain.Post;
import com.back.boundedContext.post.out.PostRepository;
import com.back.global.eventPublisher.EventPublisher;
import com.back.global.rsData.RsData;
import com.back.shared.post.dto.PostDto;
import com.back.shared.post.event.PostCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 글쓰기 기능 하나만 구현한다. 트랜잭션은 Facade 가 건다.
@Service
@RequiredArgsConstructor
public class PostWriteUseCase {
    private final PostRepository postRepository;
    private final EventPublisher eventPublisher;
    // 글 모듈이 회원 모듈의 Facade 를 직접 호출한다. (14강에서 제거할 결합)
    private final MemberFacade memberFacade;

    public RsData<Post> write(Member author, String title, String content) {
        Post post = postRepository.save(new Post(author, title, content));

        // "글을 쓰면 이벤트가 나간다"는 글쓰기 기능의 일부다.
        eventPublisher.publish(new PostCreatedEvent(new PostDto(post)));

        // 이벤트는 던지고 끝이라 결과를 받을 수 없다. 팁은 받아와야 하므로 직접 호출한다.
        String randomSecureTip = memberFacade.getRandomSecureTip();

        return new RsData<>(
                "201-1",
                "%d번 글이 생성되었습니다. 보안 팁 : %s".formatted(post.getId(), randomSecureTip),
                post
        );
    }
}
