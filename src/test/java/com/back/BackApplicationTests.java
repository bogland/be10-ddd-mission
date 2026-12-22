package com.back;

import com.back.entity.Member;
import com.back.entity.Post;
import com.back.exception.DomainException;
import com.back.initData.DataInit;
import com.back.repository.MemberRepository;
import com.back.repository.PostRepository;
import com.back.service.MemberService;
import com.back.service.PostService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class BackApplicationTests {
    @Autowired
    private MemberService memberService;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private PostService postService;
    @Autowired
    private PostRepository postRepository;
    @Autowired
    private DataInit dataInit;

    @Test
    @DisplayName("기본 회원 6명이 순서대로 생성된다")
    void t1() {
        List<Member> members = memberRepository.findAll();

        assertThat(members).extracting(Member::getId).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(members).extracting(Member::getUsername)
                .containsExactly("system", "holding", "admin", "user1", "user2", "user3");
        assertThat(members).allSatisfy(member -> {
            assertThat(member.getCreateDate()).isNotNull();
            assertThat(member.getModifyDate()).isNotNull();
        });
    }

    @Test
    @DisplayName("초기화를 다시 실행해도 회원이 늘지 않는다")
    void t2() {
        dataInit.makeBaseMembers();

        assertThat(memberService.count()).isEqualTo(6);
    }

    @Test
    @DisplayName("이미 존재하는 username 으로 가입하면 409-1 예외가 발생한다")
    void t3() {
        assertThatThrownBy(() -> memberService.join("user1", "1234", "중복"))
                .isInstanceOf(DomainException.class)
                .extracting("resultCode")
                .isEqualTo("409-1");

        assertThat(memberService.count()).isEqualTo(6);
    }

    @Test
    @DisplayName("기본 글 6개가 user1 3개, user2 2개, user3 1개로 생성된다")
    @Transactional
    void t4() {
        List<Post> posts = postRepository.findAll();

        assertThat(posts).extracting(Post::getId).containsExactly(1, 2, 3, 4, 5, 6);

        Map<Integer, Long> countByAuthorId = posts.stream()
                .collect(Collectors.groupingBy(post -> post.getAuthor().getId(), Collectors.counting()));

        assertThat(countByAuthorId).containsOnly(
                Map.entry(4, 3L),
                Map.entry(5, 2L),
                Map.entry(6, 1L)
        );
    }

    @Test
    @DisplayName("초기화를 다시 실행해도 글이 늘지 않는다")
    void t5() {
        dataInit.makeBasePosts();

        assertThat(postService.count()).isEqualTo(6);
    }
}
