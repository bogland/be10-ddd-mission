package com.back.global.initData;

import com.back.boundedContext.member.entity.Member;
import com.back.boundedContext.post.entity.Post;
import com.back.boundedContext.member.service.MemberService;
import com.back.boundedContext.post.service.PostService;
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
    private final PostService postService;

    public DataInit(@Lazy DataInit self, MemberService memberService, PostService postService) {
        this.self = self;
        this.memberService = memberService;
        this.postService = postService;
    }

    @Bean
    public ApplicationRunner baseInitDataRunner() {
        return _ -> {
            self.makeBaseMembers();
            self.makeBasePosts();
            self.makeBasePostComments();
        };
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

    @Transactional
    public void makeBasePosts() {
        // 이미 글이 있으면 건너뛴다.
        if (postService.count() > 0) return;

        Member user1 = memberService.findByUsername("user1").orElseThrow();
        Member user2 = memberService.findByUsername("user2").orElseThrow();
        Member user3 = memberService.findByUsername("user3").orElseThrow();

        postService.write(user1, "제목1", "내용1");
        postService.write(user1, "제목2", "내용2");
        postService.write(user1, "제목3", "내용3");
        postService.write(user2, "제목4", "내용4");
        postService.write(user2, "제목5", "내용5");
        postService.write(user3, "제목6", "내용6");

        log.debug("기본 글 {}개 생성", postService.count());
    }

    @Transactional
    public void makeBasePostComments() {
        Post post1 = postService.findById(1).orElseThrow();
        Post post2 = postService.findById(2).orElseThrow();
        Post post3 = postService.findById(3).orElseThrow();
        Post post4 = postService.findById(4).orElseThrow();

        // 이미 댓글이 있으면 건너뛴다.
        if (post1.hasComments()) return;

        Member user1 = memberService.findByUsername("user1").orElseThrow();
        Member user2 = memberService.findByUsername("user2").orElseThrow();
        Member user3 = memberService.findByUsername("user3").orElseThrow();

        // 댓글을 따로 save 하지 않는다. 트랜잭션이 끝날 때 글의 변경과 함께 저장된다.
        post1.addComment(user1, "댓글1");
        post1.addComment(user2, "댓글2");
        post1.addComment(user3, "댓글3");

        post2.addComment(user2, "댓글4");
        post2.addComment(user2, "댓글5");

        post3.addComment(user3, "댓글6");
        post3.addComment(user1, "댓글7");

        post4.addComment(user1, "댓글8");
    }
}
