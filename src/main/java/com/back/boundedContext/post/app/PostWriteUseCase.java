package com.back.boundedContext.post.app;

import com.back.boundedContext.member.domain.Member;
import com.back.boundedContext.post.domain.Post;
import com.back.boundedContext.post.out.PostRepository;
import com.back.global.eventPublisher.EventPublisher;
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

    public Post write(Member author, String title, String content) {
        Post post = postRepository.save(new Post(author, title, content));

        // "글을 쓰면 이벤트가 나간다"는 글쓰기 기능의 일부다.
        eventPublisher.publish(new PostCreatedEvent(new PostDto(post)));

        return post;
    }
}
