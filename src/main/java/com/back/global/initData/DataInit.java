package com.back.global.initData;

import com.back.boundedContext.member.domain.Member;
import com.back.boundedContext.post.domain.Post;
import com.back.boundedContext.post.domain.PostMember;
import com.back.global.rsData.RsData;
import com.back.boundedContext.member.app.MemberFacade;
import com.back.boundedContext.post.app.PostFacade;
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
    private final MemberFacade memberFacade;
    private final PostFacade postFacade;

    public DataInit(@Lazy DataInit self, MemberFacade memberFacade, PostFacade postFacade) {
        this.self = self;
        this.memberFacade = memberFacade;
        this.postFacade = postFacade;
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
        if (memberFacade.count() > 0) return;

        Member system = memberFacade.join("system", "1234", "시스템").getData();
        Member holding = memberFacade.join("holding", "1234", "홀딩").getData();
        Member admin = memberFacade.join("admin", "1234", "관리자").getData();
        Member user1 = memberFacade.join("user1", "1234", "사용자1").getData();
        Member user2 = memberFacade.join("user2", "1234", "사용자2").getData();
        Member user3 = memberFacade.join("user3", "1234", "사용자3").getData();

        log.debug("기본 회원 {}명 생성", memberFacade.count());
    }

    @Transactional
    public void makeBasePosts() {
        // 이미 글이 있으면 건너뛴다.
        if (postFacade.count() > 0) return;

        PostMember user1 = postFacade.findMemberByUsername("user1").orElseThrow();
        PostMember user2 = postFacade.findMemberByUsername("user2").orElseThrow();
        PostMember user3 = postFacade.findMemberByUsername("user3").orElseThrow();

        Post post1 = writePost(user1, "제목1", "내용1");
        Post post2 = writePost(user1, "제목2", "내용2");
        Post post3 = writePost(user1, "제목3", "내용3");
        Post post4 = writePost(user2, "제목4", "내용4");
        Post post5 = writePost(user2, "제목5", "내용5");
        Post post6 = writePost(user3, "제목6", "내용6");

        log.debug("기본 글 {}개 생성", postFacade.count());
    }

    // 글을 쓰고 결과 메시지를 로그로 남긴 뒤 글을 돌려준다.
    private Post writePost(PostMember author, String title, String content) {
        RsData<Post> rsData = postFacade.write(author, title, content);

        log.debug(rsData.getMsg());

        return rsData.getData();
    }

    @Transactional
    public void makeBasePostComments() {
        Post post1 = postFacade.findById(1).orElseThrow();
        Post post2 = postFacade.findById(2).orElseThrow();
        Post post3 = postFacade.findById(3).orElseThrow();
        Post post4 = postFacade.findById(4).orElseThrow();

        // 이미 댓글이 있으면 건너뛴다.
        if (post1.hasComments()) return;

        PostMember user1 = postFacade.findMemberByUsername("user1").orElseThrow();
        PostMember user2 = postFacade.findMemberByUsername("user2").orElseThrow();
        PostMember user3 = postFacade.findMemberByUsername("user3").orElseThrow();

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
