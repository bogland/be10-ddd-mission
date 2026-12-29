package com.back;

import com.back.boundedContext.member.domain.Member;
import com.back.boundedContext.post.domain.Post;
import com.back.boundedContext.post.domain.PostComment;
import com.back.boundedContext.post.domain.PostMember;
import com.back.global.exception.DomainException;
import com.back.boundedContext.cash.app.CashFacade;
import com.back.boundedContext.cash.domain.Wallet;
import com.back.boundedContext.cash.in.CashDataInit;
import com.back.boundedContext.member.in.MemberDataInit;
import com.back.boundedContext.post.in.PostDataInit;
import com.back.global.rsData.RsData;
import com.back.shared.cash.event.CashMemberCreatedEvent;
import com.back.shared.member.dto.MemberDto;
import com.back.shared.member.event.MemberModifiedEvent;
import com.back.shared.post.dto.PostDto;
import com.back.shared.post.out.PostApiClient;
import com.back.shared.cash.event.CashOrderPaymentFailedEvent;
import com.back.shared.cash.event.CashOrderPaymentSucceededEvent;
import com.back.shared.market.event.MarketOrderPaymentRequestedEvent;
import com.back.boundedContext.market.domain.Order;
import com.back.shared.market.event.MarketMemberCreatedEvent;
import com.back.boundedContext.market.app.MarketFacade;
import com.back.shared.market.dto.OrderItemDto;
import com.back.shared.market.out.MarketApiClient;
import com.back.boundedContext.payout.app.PayoutFacade;
import com.back.shared.payout.event.PayoutMemberCreatedEvent;
import com.back.boundedContext.payout.domain.PayoutPolicy;
import com.back.boundedContext.payout.in.PayoutDataInit;
import com.back.boundedContext.market.in.MarketDataInit;
import com.back.boundedContext.member.out.MemberRepository;
import com.back.boundedContext.post.out.PostRepository;
import com.back.boundedContext.member.app.MemberFacade;
import com.back.boundedContext.post.app.PostFacade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import(TestApiClientConfig.class)
class BackApplicationTests {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MemberFacade memberFacade;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private PostFacade postFacade;
    @Autowired
    private PostRepository postRepository;
    @Autowired
    private MemberDataInit memberDataInit;
    @Autowired
    private PostDataInit postDataInit;
    @Autowired
    private CashDataInit cashDataInit;
    @Autowired
    private CashFacade cashFacade;
    @Autowired
    private PostApiClient postApiClient;
    @Autowired
    private MarketDataInit marketDataInit;
    @Autowired
    private MarketFacade marketFacade;
    @Autowired
    private MarketApiClient marketApiClient;
    @Autowired
    private PayoutFacade payoutFacade;
    @Autowired
    private PayoutDataInit payoutDataInit;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private TestApiClientConfig.FakeTossPaymentsService tossPaymentsService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private DataSourceInitializer notProdDataSourceInitializer;
    @Autowired
    private ApplicationEvents applicationEvents;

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
        memberDataInit.makeBaseMembers();

        assertThat(memberFacade.count()).isEqualTo(6);
    }

    @Test
    @DisplayName("이미 존재하는 username 으로 가입하면 409-1 예외가 발생한다")
    void t3() {
        assertThatThrownBy(() -> memberFacade.join("user1", "1234", "중복"))
                .isInstanceOf(DomainException.class)
                .extracting("resultCode")
                .isEqualTo("409-1");

        assertThat(memberFacade.count()).isEqualTo(6);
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
        postDataInit.makeBasePosts();

        assertThat(postFacade.count()).isEqualTo(6);
    }

    @Test
    @DisplayName("기본 댓글 8개가 글별 3/2/2/1개, 작성자별 3/3/2개로 생성된다")
    @Transactional
    void t6() {
        List<PostComment> comments = postRepository.findAll().stream()
                .flatMap(post -> post.getComments().stream())
                .toList();

        assertThat(comments).hasSize(8);
        assertThat(comments).extracting(PostComment::getContent).containsExactlyInAnyOrder(
                "댓글1", "댓글2", "댓글3", "댓글4", "댓글5", "댓글6", "댓글7", "댓글8"
        );

        Map<Integer, Long> countByPostId = comments.stream()
                .collect(Collectors.groupingBy(comment -> comment.getPost().getId(), Collectors.counting()));

        assertThat(countByPostId).containsOnly(
                Map.entry(1, 3L),
                Map.entry(2, 2L),
                Map.entry(3, 2L),
                Map.entry(4, 1L)
        );

        Map<String, Long> countByAuthor = comments.stream()
                .collect(Collectors.groupingBy(comment -> comment.getAuthor().getUsername(), Collectors.counting()));

        assertThat(countByAuthor).containsOnly(
                Map.entry("user1", 3L),
                Map.entry("user2", 3L),
                Map.entry("user3", 2L)
        );
    }

    @Test
    @DisplayName("초기화를 다시 실행해도 댓글이 늘지 않는다")
    @Transactional
    void t7() {
        postDataInit.makeBasePostComments();

        long commentCount = postRepository.findAll().stream()
                .mapToLong(post -> post.getComments().size())
                .sum();

        assertThat(commentCount).isEqualTo(8);
    }

    @Test
    @DisplayName("활동점수는 글 수 x 3 + 댓글 수 이다")
    void t8() {
        Map<String, Integer> scoreByUsername = memberRepository.findAll().stream()
                .collect(Collectors.toMap(Member::getUsername, Member::getActivityScore));

        assertThat(scoreByUsername).containsOnly(
                Map.entry("system", 0),
                Map.entry("holding", 0),
                Map.entry("admin", 0),
                Map.entry("user1", 12),
                Map.entry("user2", 9),
                Map.entry("user3", 5)
        );
    }

    @Test
    @DisplayName("글 작성 결과에서 결과코드, 메시지, 글을 함께 받는다")
    @Transactional
    void t9() {
        PostMember author = postFacade.findMemberByUsername("user1").orElseThrow();

        RsData<Post> rsData = postFacade.write(author, "새 제목", "새 내용");

        Post post = rsData.getData();

        assertThat(rsData.getResultCode()).isEqualTo("201-1");
        assertThat(rsData.getMsg())
                .isEqualTo("%d번 글이 생성되었습니다. 보안 팁 : 비밀번호의 유효기간은 90일 입니다.".formatted(post.getId()));
        assertThat(post.getTitle()).isEqualTo("새 제목");
    }

    @Test
    @DisplayName("회원 가입 결과에서 결과코드, 메시지, 회원을 함께 받는다")
    @Transactional
    void t10() {
        RsData<Member> rsData = memberFacade.join("newUser", "1234", "새 회원");

        Member member = rsData.getData();

        assertThat(rsData.getResultCode()).isEqualTo("201-1");
        assertThat(rsData.getMsg()).isEqualTo("%d번 회원이 생성되었습니다.".formatted(member.getId()));
        assertThat(member.getUsername()).isEqualTo("newUser");
    }

    @Test
    @DisplayName("보안 팁 조회 API 는 팁 문구를 돌려준다")
    void t11() throws Exception {
        mockMvc.perform(get("/api/v1/member/members/randomSecureTip"))
                .andExpect(status().isOk())
                .andExpect(content().string("비밀번호의 유효기간은 90일 입니다."));
    }

    @Test
    @DisplayName("테이블 이름에 모듈 접두어가 붙는다")
    void t12() {
        List<String> tableNames = jdbcTemplate.queryForList(
                "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME NOT LIKE 'BATCH\\_%' ORDER BY TABLE_NAME",
                String.class
        );

        assertThat(tableNames).containsExactly("CASH_CASH_LOG", "CASH_MEMBER", "CASH_WALLET", "MARKET_CART", "MARKET_CART_ITEM", "MARKET_MEMBER", "MARKET_ORDER", "MARKET_ORDER_ITEM", "MARKET_PRODUCT", "MEMBER_MEMBER", "PAYOUT_MEMBER", "PAYOUT_PAYOUT", "PAYOUT_PAYOUT_CANDIDATE_ITEM", "PAYOUT_PAYOUT_ITEM", "POST_MEMBER", "POST_POST", "POST_POST_COMMENT");

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MEMBER_MEMBER", Integer.class)).isEqualTo(6);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM POST_POST", Integer.class)).isEqualTo(6);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM POST_POST_COMMENT", Integer.class)).isEqualTo(8);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM POST_MEMBER", Integer.class)).isEqualTo(6);
    }

    @Test
    @DisplayName("POST_MEMBER 의 id 는 자동 생성이 아니고, 원본 MEMBER_MEMBER 의 id 는 자동 생성이다")
    void t13() {
        String sql = "SELECT IS_IDENTITY FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME = ? AND COLUMN_NAME = 'ID'";

        assertThat(jdbcTemplate.queryForObject(sql, String.class, "POST_MEMBER")).isEqualTo("NO");
        assertThat(jdbcTemplate.queryForObject(sql, String.class, "MEMBER_MEMBER")).isEqualTo("YES");
    }

    @Test
    @DisplayName("MEMBER_MEMBER 와 POST_MEMBER 는 같은 컬럼을 가진다")
    void t14() {
        String sql = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME = ? ORDER BY COLUMN_NAME";

        List<String> memberColumns = jdbcTemplate.queryForList(sql, String.class, "MEMBER_MEMBER");
        List<String> postMemberColumns = jdbcTemplate.queryForList(sql, String.class, "POST_MEMBER");

        assertThat(memberColumns).containsExactly(
                "ACTIVITY_SCORE", "CREATE_DATE", "ID", "MODIFY_DATE", "NICKNAME", "PASSWORD", "USERNAME"
        );
        assertThat(postMemberColumns).isEqualTo(memberColumns);
    }

    @Test
    @DisplayName("회원 가입 시 POST_MEMBER 에 같은 id, username, nickname, 생성일로 복제된다")
    void t15() {
        Integer sameCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM MEMBER_MEMBER M
                INNER JOIN POST_MEMBER PM ON PM.ID = M.ID
                WHERE PM.USERNAME = M.USERNAME
                AND PM.NICKNAME = M.NICKNAME
                AND PM.CREATE_DATE = M.CREATE_DATE
                """, Integer.class);

        assertThat(sameCount).isEqualTo(6);
    }

    @Test
    @DisplayName("POST_MEMBER 의 password 는 전부 빈 문자열이다")
    void t16() {
        List<String> passwords = jdbcTemplate.queryForList("SELECT DISTINCT PASSWORD FROM POST_MEMBER", String.class);

        assertThat(passwords).containsExactly("");
    }

    @Test
    @DisplayName("활동점수가 바뀌면 POST_MEMBER 의 활동점수도 원본과 같아지고, 행 수는 6 을 유지한다")
    void t17() {
        String sql = "SELECT ID, ACTIVITY_SCORE FROM %s ORDER BY ID";

        List<Map<String, Object>> memberScores = jdbcTemplate.queryForList(sql.formatted("MEMBER_MEMBER"));
        List<Map<String, Object>> postMemberScores = jdbcTemplate.queryForList(sql.formatted("POST_MEMBER"));

        assertThat(postMemberScores).hasSize(6);
        assertThat(postMemberScores).isEqualTo(memberScores);
        assertThat(postMemberScores).extracting(row -> row.get("ACTIVITY_SCORE")).containsExactly(0, 0, 0, 12, 9, 5);
    }

    @Test
    @DisplayName("활동점수 변경량이 0 이면 수정 이벤트를 발행하지 않는다")
    void t18() {
        Member member = new Member("eventUser", "1234", "이벤트 회원");

        member.increaseActivityScore(0);

        assertThat(applicationEvents.stream(MemberModifiedEvent.class)).isEmpty();

        member.increaseActivityScore(1);

        assertThat(applicationEvents.stream(MemberModifiedEvent.class))
                .singleElement()
                .satisfies(event -> assertThat(event.getMember().getActivityScore()).isEqualTo(1));
    }

    @Test
    @DisplayName("글과 댓글의 작성자 외래키는 POST_MEMBER 를 가리키고, MEMBER_MEMBER 를 가리키는 외래키는 없다")
    void t19() {
        List<String> foreignKeys = jdbcTemplate.queryForList("""
                SELECT CONCAT(TC.TABLE_NAME, ' -> ', UTC.TABLE_NAME)
                FROM INFORMATION_SCHEMA.REFERENTIAL_CONSTRAINTS RC
                INNER JOIN INFORMATION_SCHEMA.TABLE_CONSTRAINTS TC ON TC.CONSTRAINT_NAME = RC.CONSTRAINT_NAME
                INNER JOIN INFORMATION_SCHEMA.TABLE_CONSTRAINTS UTC ON UTC.CONSTRAINT_NAME = RC.UNIQUE_CONSTRAINT_NAME
                WHERE TC.TABLE_NAME NOT LIKE 'BATCH\\_%'
                ORDER BY 1
                """, String.class);

        assertThat(foreignKeys).containsExactly(
                "CASH_CASH_LOG -> CASH_MEMBER",
                "CASH_CASH_LOG -> CASH_WALLET",
                "CASH_WALLET -> CASH_MEMBER",
                "MARKET_CART -> MARKET_MEMBER",
                "MARKET_CART_ITEM -> MARKET_CART",
                "MARKET_CART_ITEM -> MARKET_PRODUCT",
                "MARKET_ORDER -> MARKET_MEMBER",
                "MARKET_ORDER_ITEM -> MARKET_ORDER",
                "MARKET_ORDER_ITEM -> MARKET_PRODUCT",
                "MARKET_PRODUCT -> MARKET_MEMBER",
                "PAYOUT_PAYOUT -> PAYOUT_MEMBER",
                "PAYOUT_PAYOUT_CANDIDATE_ITEM -> PAYOUT_MEMBER",
                "PAYOUT_PAYOUT_CANDIDATE_ITEM -> PAYOUT_MEMBER",
                "PAYOUT_PAYOUT_CANDIDATE_ITEM -> PAYOUT_PAYOUT_ITEM",
                "PAYOUT_PAYOUT_ITEM -> PAYOUT_MEMBER",
                "PAYOUT_PAYOUT_ITEM -> PAYOUT_MEMBER",
                "PAYOUT_PAYOUT_ITEM -> PAYOUT_PAYOUT",
                "POST_POST -> POST_MEMBER",
                "POST_POST_COMMENT -> POST_MEMBER",
                "POST_POST_COMMENT -> POST_POST"
        );
    }

    @Test
    @DisplayName("CASH_MEMBER 에도 회원 6명이 같은 id, username, 생성일, 활동점수로 복제된다")
    void t20() {
        Integer sameCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM MEMBER_MEMBER M
                INNER JOIN CASH_MEMBER CM ON CM.ID = M.ID
                WHERE CM.USERNAME = M.USERNAME
                AND CM.NICKNAME = M.NICKNAME
                AND CM.CREATE_DATE = M.CREATE_DATE
                AND CM.ACTIVITY_SCORE = M.ACTIVITY_SCORE
                AND CM.PASSWORD = ''
                """, Integer.class);

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM CASH_MEMBER", Integer.class)).isEqualTo(6);
        assertThat(sameCount).isEqualTo(6);
    }

    @Test
    @DisplayName("회원마다 지갑이 1개씩 생기고, 지갑의 id 는 주인의 id 와 같으며 날짜는 자동으로 기록된다")
    void t21() {
        List<Map<String, Object>> wallets = jdbcTemplate.queryForList(
                "SELECT ID, HOLDER_ID, CREATE_DATE, MODIFY_DATE FROM CASH_WALLET ORDER BY ID"
        );

        assertThat(wallets).hasSize(6);
        assertThat(wallets).extracting(row -> row.get("ID")).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(wallets).allSatisfy(row -> {
            assertThat(row.get("HOLDER_ID")).isEqualTo(row.get("ID"));
            assertThat(row.get("CREATE_DATE")).isNotNull();
            assertThat(row.get("MODIFY_DATE")).isNotNull();
        });
    }

    @Test
    @DisplayName("CASH_WALLET 의 id 는 자동 생성이 아니다")
    void t22() {
        String isIdentity = jdbcTemplate.queryForObject(
                "SELECT IS_IDENTITY FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME = 'CASH_WALLET' AND COLUMN_NAME = 'ID'",
                String.class
        );

        assertThat(isIdentity).isEqualTo("NO");
    }

    @Test
    @DisplayName("결제와 정산이 끝나면 system 7,000원, holding 0원, user1 270,500원, user2 172,500원이고 합계는 450,000원 그대로다")
    void t23() {
        List<Long> balances = jdbcTemplate.queryForList("SELECT BALANCE FROM CASH_WALLET ORDER BY ID", Long.class);

        // user1 : 300,000 - 70,000(결제) + 40,500(정산) / user2 : 150,000 + 22,500(정산) / holding : 70,000 - 70,000
        assertThat(balances).containsExactly(7_000L, 0L, 0L, 270_500L, 172_500L, 0L);
        // 돈은 옮겨졌을 뿐 생기거나 사라지지 않았다.
        assertThat(balances.stream().mapToLong(Long::longValue).sum()).isEqualTo(450_000L);
    }

    @Test
    @DisplayName("입금마다 CashLog 가 남고, 로그의 잔액은 150,000 -> 250,000 -> 300,000 으로 쌓인다")
    void t24() {
        List<Map<String, Object>> logs = jdbcTemplate.queryForList("""
                SELECT WALLET_ID, HOLDER_ID, EVENT_TYPE, REL_TYPE_CODE, REL_ID, AMOUNT, BALANCE
                FROM CASH_CASH_LOG
                WHERE EVENT_TYPE = '충전__무통장입금'
                ORDER BY ID
                """);

        assertThat(logs).hasSize(4);
        assertThat(logs).extracting(row -> row.get("WALLET_ID")).containsExactly(4, 4, 4, 5);
        assertThat(logs).extracting(row -> row.get("AMOUNT")).containsExactly(150_000L, 100_000L, 50_000L, 150_000L);
        assertThat(logs).extracting(row -> row.get("BALANCE")).containsExactly(150_000L, 250_000L, 300_000L, 150_000L);
        assertThat(logs).allSatisfy(row -> {
            assertThat(row.get("EVENT_TYPE")).isEqualTo("충전__무통장입금");
            assertThat(row.get("REL_TYPE_CODE")).isEqualTo("CashMember");
            assertThat(row.get("REL_ID")).isEqualTo(row.get("HOLDER_ID"));
        });
    }

    @Test
    @DisplayName("입금 초기화를 다시 실행해도 잔액과 로그가 늘어나지 않는다")
    void t25() {
        cashDataInit.makeBaseCredits();

        assertThat(jdbcTemplate.queryForObject("SELECT SUM(BALANCE) FROM CASH_WALLET", Long.class)).isEqualTo(450_000L);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM CASH_CASH_LOG WHERE EVENT_TYPE = '충전__무통장입금'", Integer.class)).isEqualTo(4);
    }

    @Test
    @DisplayName("Wallet 에는 잔액을 직접 바꾸는 setter 가 없다")
    void t26() {
        assertThat(Wallet.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setBalance");
    }

    @Test
    @DisplayName("이미 있는 회원을 다시 동기화하면 생성 이벤트가 나가지 않고, 지갑과 잔액이 그대로다")
    void t27() {
        Member user1 = memberFacade.findByUsername("user1").orElseThrow();

        cashFacade.syncMember(user1.toDto());

        assertThat(applicationEvents.stream(CashMemberCreatedEvent.class)).isEmpty();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM CASH_WALLET", Integer.class)).isEqualTo(6);
        assertThat(jdbcTemplate.queryForObject("SELECT BALANCE FROM CASH_WALLET WHERE ID = ?", Long.class, user1.getId()))
                .isEqualTo(270_500L);
    }

    @Test
    @DisplayName("회원이 가입하거나 수정되면 MARKET_MEMBER 에도 같은 id 로 복제되고, 활동점수까지 원본과 같다")
    void t28() {
        Integer sameCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM MEMBER_MEMBER M
                INNER JOIN MARKET_MEMBER MM ON MM.ID = M.ID
                WHERE MM.USERNAME = M.USERNAME
                AND MM.NICKNAME = M.NICKNAME
                AND MM.CREATE_DATE = M.CREATE_DATE
                AND MM.ACTIVITY_SCORE = M.ACTIVITY_SCORE
                AND MM.PASSWORD = ''
                """, Integer.class);

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MARKET_MEMBER", Integer.class)).isEqualTo(6);
        assertThat(sameCount).isEqualTo(6);
        assertThat(jdbcTemplate.queryForList("SELECT ACTIVITY_SCORE FROM MARKET_MEMBER ORDER BY ID", Integer.class))
                .containsExactly(0, 0, 0, 12, 9, 5);
    }

    @Test
    @DisplayName("글 목록 API 는 글 6개를 id 내림차순으로 돌려준다")
    void t29() throws Exception {
        mockMvc.perform(get("/api/v1/post/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].id").value(6))
                .andExpect(jsonPath("$[5].id").value(1))
                .andExpect(jsonPath("$[5].authorName").value("사용자1"));
    }

    @Test
    @DisplayName("글 단건 API 는 해당 글을 돌려준다")
    void t30() throws Exception {
        Post post = postFacade.findById(1).orElseThrow();

        mockMvc.perform(get("/api/v1/post/posts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value(post.getTitle()))
                .andExpect(jsonPath("$.content").value(post.getContent()));
    }

    @Test
    @DisplayName("PostApiClient 는 API 응답 JSON 을 PostDto 로 되돌린다")
    void t31() {
        List<PostDto> posts = postApiClient.getItems();

        assertThat(posts).extracting(PostDto::getId).containsExactly(6, 5, 4, 3, 2, 1);
        assertThat(posts).allSatisfy(post -> {
            assertThat(post.getCreateDate()).isNotNull();
            assertThat(post.getTitle()).isNotBlank();
            assertThat(post.getAuthorName()).isNotBlank();
        });

        PostDto post = postApiClient.getItem(1);

        assertThat(post.getId()).isEqualTo(1);
        assertThat(post.getAuthorId()).isEqualTo(posts.getLast().getAuthorId());
    }

    @Test
    @DisplayName("글 6개로부터 상품 6개가 만들어지고, 판매가는 10,000 부터 5,000 씩 오른다")
    void t32() {
        List<Map<String, Object>> products = jdbcTemplate.queryForList("""
                SELECT P.ID, MM.USERNAME, P.SOURCE_TYPE_CODE, P.SOURCE_ID, P.NAME, P.DESCRIPTION, P.PRICE, P.SALE_PRICE,
                       PP.TITLE, PP.CONTENT
                FROM MARKET_PRODUCT P
                INNER JOIN MARKET_MEMBER MM ON MM.ID = P.SELLER_ID
                INNER JOIN POST_POST PP ON PP.ID = P.SOURCE_ID
                ORDER BY P.ID
                """);

        assertThat(products).hasSize(6);
        assertThat(products).extracting(row -> row.get("ID")).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(products).extracting(row -> row.get("SOURCE_ID")).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(products).extracting(row -> row.get("USERNAME"))
                .containsExactly("user1", "user1", "user1", "user2", "user2", "user3");
        assertThat(products).extracting(row -> row.get("SALE_PRICE"))
                .containsExactly(10_000L, 15_000L, 20_000L, 25_000L, 30_000L, 35_000L);
        assertThat(products).allSatisfy(row -> {
            assertThat(row.get("SOURCE_TYPE_CODE")).isEqualTo("Post");
            assertThat(row.get("PRICE")).isEqualTo(row.get("SALE_PRICE"));
            assertThat(row.get("NAME")).isEqualTo(row.get("TITLE"));
            assertThat(row.get("DESCRIPTION")).isEqualTo(row.get("CONTENT"));
        });
    }

    @Test
    @DisplayName("상품 초기화를 다시 실행해도 상품이 늘지 않는다")
    void t33() {
        marketDataInit.makeBaseProducts();

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MARKET_PRODUCT", Integer.class)).isEqualTo(6);
    }

    @Test
    @DisplayName("회원마다 장바구니가 1개씩 생기고, 장바구니의 id 는 주인의 id 와 같다")
    void t34() {
        List<Map<String, Object>> carts = jdbcTemplate.queryForList(
                "SELECT ID, BUYER_ID, ITEMS_COUNT, CREATE_DATE FROM MARKET_CART ORDER BY ID"
        );

        assertThat(carts).extracting(row -> row.get("ID")).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(carts).extracting(row -> row.get("ITEMS_COUNT")).containsExactly(0, 0, 0, 4, 0, 0);
        assertThat(carts).allSatisfy(row -> {
            assertThat(row.get("BUYER_ID")).isEqualTo(row.get("ID"));
            assertThat(row.get("CREATE_DATE")).isNotNull();
        });
    }

    @Test
    @DisplayName("주문 후 장바구니 품목은 다시 채운 user1 의 4개만 남는다")
    void t35() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT CART_ID, COUNT(*) AS CNT FROM MARKET_CART_ITEM GROUP BY CART_ID ORDER BY CART_ID"
        );

        assertThat(rows).extracting(row -> row.get("CART_ID")).containsExactly(4);
        assertThat(rows).extracting(row -> row.get("CNT")).containsExactly(4L);
        assertThat(jdbcTemplate.queryForList(
                "SELECT PRODUCT_ID FROM MARKET_CART_ITEM WHERE CART_ID = 4 ORDER BY ID", Integer.class
        )).containsExactly(1, 2, 3, 4);
    }

    @Test
    @DisplayName("장바구니 초기화를 다시 실행해도 품목이 늘지 않는다")
    void t36() {
        marketDataInit.makeBaseCartItems();

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MARKET_CART_ITEM", Integer.class)).isEqualTo(4);
    }

    @Test
    @DisplayName("이미 있는 회원을 다시 동기화하면 생성 이벤트가 나가지 않고, 장바구니와 품목이 그대로다")
    void t37() {
        Member user1 = memberFacade.findByUsername("user1").orElseThrow();

        marketFacade.syncMember(user1.toDto());

        assertThat(applicationEvents.stream(MarketMemberCreatedEvent.class)).isEmpty();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MARKET_CART", Integer.class)).isEqualTo(6);
        assertThat(jdbcTemplate.queryForObject("SELECT ITEMS_COUNT FROM MARKET_CART WHERE ID = ?", Integer.class, user1.getId()))
                .isEqualTo(4);
    }

    @Test
    @DisplayName("주문 3건의 금액은 70,000 / 45,000 / 25,000 이다")
    void t38() {
        List<Map<String, Object>> orders = jdbcTemplate.queryForList("""
                SELECT O.ID, MM.USERNAME, O.PRICE, O.SALE_PRICE
                FROM MARKET_ORDER O
                INNER JOIN MARKET_MEMBER MM ON MM.ID = O.BUYER_ID
                ORDER BY O.ID
                """);

        assertThat(orders).extracting(row -> row.get("ID")).containsExactly(1, 2, 3);
        assertThat(orders).extracting(row -> row.get("USERNAME")).containsExactly("user1", "user2", "user3");
        assertThat(orders).extracting(row -> row.get("SALE_PRICE")).containsExactly(70_000L, 45_000L, 25_000L);
        assertThat(orders).extracting(row -> row.get("PRICE")).containsExactly(70_000L, 45_000L, 25_000L);
    }

    @Test
    @DisplayName("주문 품목 9건에 주문 당시의 상품명, 가격, 정산 비율 90 이 복사되어 있다")
    void t39() {
        List<Map<String, Object>> items = jdbcTemplate.queryForList("""
                SELECT OI.ORDER_ID, OI.PRODUCT_NAME, OI.PRICE, OI.SALE_PRICE, OI.PAYOUT_RATE,
                       P.NAME, P.PRICE AS P_PRICE, P.SALE_PRICE AS P_SALE_PRICE
                FROM MARKET_ORDER_ITEM OI
                INNER JOIN MARKET_PRODUCT P ON P.ID = OI.PRODUCT_ID
                ORDER BY OI.ID
                """);

        assertThat(items).hasSize(9);
        assertThat(items).extracting(row -> row.get("ORDER_ID")).containsExactly(1, 1, 1, 1, 2, 2, 2, 3, 3);
        assertThat(items).allSatisfy(row -> {
            assertThat(row.get("PAYOUT_RATE")).isEqualTo(90.0);
            assertThat(row.get("PRODUCT_NAME")).isEqualTo(row.get("NAME"));
            assertThat(row.get("PRICE")).isEqualTo(row.get("P_PRICE"));
            assertThat(row.get("SALE_PRICE")).isEqualTo(row.get("P_SALE_PRICE"));
        });
    }

    @Test
    @DisplayName("주문 초기화를 다시 실행해도 주문과 장바구니 품목이 늘지 않는다")
    void t40() {
        marketDataInit.makeBaseOrders();

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MARKET_ORDER", Integer.class)).isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MARKET_ORDER_ITEM", Integer.class)).isEqualTo(9);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MARKET_CART_ITEM", Integer.class)).isEqualTo(4);
    }

    @Test
    @DisplayName("1번 주문만 결제 요청 시각과 결제 완료 시각이 모두 채워져 있다")
    void t41() {
        List<Map<String, Object>> orders = jdbcTemplate.queryForList(
                "SELECT ID, REQUEST_PAYMENT_DATE, PAYMENT_DATE FROM MARKET_ORDER ORDER BY ID"
        );

        assertThat(orders).hasSize(3);
        assertThat(orders.get(0).get("REQUEST_PAYMENT_DATE")).isNotNull();
        assertThat(orders.get(0).get("PAYMENT_DATE")).isNotNull();
        assertThat(orders.subList(1, 3)).allSatisfy(row -> {
            assertThat(row.get("REQUEST_PAYMENT_DATE")).isNull();
            assertThat(row.get("PAYMENT_DATE")).isNull();
        });
    }

    @Test
    @DisplayName("주문 결제는 구매자 지갑의 사용 로그와 holding 지갑의 임시보관 로그 2건을 남긴다")
    void t42() {
        List<Map<String, Object>> logs = jdbcTemplate.queryForList("""
                SELECT WALLET_ID, EVENT_TYPE, REL_ID, AMOUNT, BALANCE
                FROM CASH_CASH_LOG
                WHERE REL_TYPE_CODE = 'Order'
                ORDER BY ID
                """);

        assertThat(logs).hasSize(2);
        assertThat(logs).extracting(row -> row.get("WALLET_ID")).containsExactly(4, 2);
        assertThat(logs).extracting(row -> row.get("EVENT_TYPE")).containsExactly("사용__주문결제", "임시보관__주문결제");
        assertThat(logs).extracting(row -> row.get("AMOUNT")).containsExactly(-70_000L, 70_000L);
        assertThat(logs).extracting(row -> row.get("BALANCE")).containsExactly(230_000L, 70_000L);
        assertThat(logs).allSatisfy(row -> assertThat(row.get("REL_ID")).isEqualTo(1));
    }

    @Test
    @DisplayName("결제 초기화를 다시 실행해도 이미 결제된 주문은 다시 결제되지 않는다")
    void t43() {
        marketDataInit.makeBasePaidOrders();

        assertThat(applicationEvents.stream(MarketOrderPaymentRequestedEvent.class)).isEmpty();
        assertThat(jdbcTemplate.queryForObject("SELECT BALANCE FROM CASH_WALLET WHERE ID = 4", Long.class)).isEqualTo(270_500L);
        assertThat(jdbcTemplate.queryForObject("SELECT BALANCE FROM CASH_WALLET WHERE ID = 2", Long.class)).isZero();
    }

    @Test
    @DisplayName("잔액이 부족하면 실패 이벤트가 나가고, 결제 요청 시각이 다시 비워지며 잔액과 로그는 그대로다")
    void t44() {
        Long sumBefore = jdbcTemplate.queryForObject("SELECT SUM(BALANCE) FROM CASH_WALLET", Long.class);
        Integer logCountBefore = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM CASH_CASH_LOG", Integer.class);

        // 잔액이 0원인 user3 의 3번 주문(25,000원)을 PG 결제 없이 결제 요청한다.
        // 엔티티를 조회한 트랜잭션 안에서 요청해야 변경이 저장되므로 트랜잭션으로 감싼다.
        transactionTemplate.executeWithoutResult(_ -> {
            Order order3 = marketFacade.findOrderById(3).orElseThrow();

            marketFacade.requestPayment(order3, 0);
        });

        assertThat(applicationEvents.stream(MarketOrderPaymentRequestedEvent.class)).hasSize(1);
        assertThat(applicationEvents.stream(CashOrderPaymentSucceededEvent.class)).isEmpty();
        assertThat(applicationEvents.stream(CashOrderPaymentFailedEvent.class)).singleElement().satisfies(event -> {
            assertThat(event.getResultCode()).isEqualTo("400-1");
            assertThat(event.getMsg()).contains("3번 주문");
            assertThat(event.getOrder().getId()).isEqualTo(3);
            assertThat(event.getShortfallAmount()).isEqualTo(25_000L);
        });

        Map<String, Object> order = jdbcTemplate.queryForMap(
                "SELECT REQUEST_PAYMENT_DATE, PAYMENT_DATE FROM MARKET_ORDER WHERE ID = 3"
        );

        assertThat(order.get("REQUEST_PAYMENT_DATE")).isNull();
        assertThat(order.get("PAYMENT_DATE")).isNull();
        assertThat(jdbcTemplate.queryForObject("SELECT BALANCE FROM CASH_WALLET WHERE ID = 6", Long.class)).isEqualTo(0L);
        assertThat(jdbcTemplate.queryForObject("SELECT SUM(BALANCE) FROM CASH_WALLET", Long.class)).isEqualTo(sumBefore);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM CASH_CASH_LOG", Integer.class)).isEqualTo(logCountBefore);
    }

    @Test
    @DisplayName("지갑 조회 API 는 주인 id 로 지갑을 돌려준다")
    void t45() throws Exception {
        mockMvc.perform(get("/api/v1/cash/wallets/by-holder/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.holderId").value(4))
                .andExpect(jsonPath("$.holderName").value("user1"))
                .andExpect(jsonPath("$.balance").value(270_500));
    }

    private void assertConfirmPaymentRejected(int orderId, String tossOrderId, long amount, String resultCode) {
        String reqBody = """
                {
                    "paymentKey": "test_payment_key",
                    "orderId": "%s",
                    "amount": %d
                }
                """.formatted(tossOrderId, amount);

        assertThatThrownBy(() -> mockMvc.perform(post("/api/v1/market/orders/%d/payment/confirm/by/tossPayments".formatted(orderId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(reqBody)))
                .rootCause()
                .isInstanceOf(DomainException.class)
                .hasMessageContaining(resultCode);

        // 거절된 요청은 토스 승인까지 가지 않는다.
        assertThat(tossPaymentsService.getRequests()).isEmpty();
    }

    @Test
    @DisplayName("이미 결제된 1번 주문을 다시 결제하면 400-3 이고, 토스 승인을 요청하지 않는다")
    void t46() {
        assertConfirmPaymentRejected(1, "order-1-a1b2c3", 70_000, "400-3");
    }

    @Test
    @DisplayName("지갑 잔액 + PG 결제 금액이 주문 금액보다 적으면 400-4 이고, 토스 승인을 요청하지 않는다")
    void t47() {
        // user3 의 잔액은 0원, 3번 주문은 25,000원
        assertConfirmPaymentRejected(3, "order-3-a1b2c3", 24_999, "400-4");
    }

    @Test
    @DisplayName("토스 주문번호 가운데 값이 URL 의 주문번호와 다르거나 형식이 틀리면 400-5 이다")
    void t48() {
        assertConfirmPaymentRejected(3, "order-2-a1b2c3", 25_000, "400-5");
        assertConfirmPaymentRejected(3, "order3", 25_000, "400-5");
        assertConfirmPaymentRejected(3, "order-x-a1b2c3", 25_000, "400-5");
    }

    @Test
    @DisplayName("paymentKey 가 비어 있거나 금액이 0 이하이면 400 응답이다")
    void t49() throws Exception {
        mockMvc.perform(post("/api/v1/market/orders/3/payment/confirm/by/tossPayments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"paymentKey": "", "orderId": "order-3-a1b2c3", "amount": 25000}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/market/orders/3/payment/confirm/by/tossPayments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"paymentKey": "test_payment_key", "orderId": "order-3-a1b2c3", "amount": 0}
                                """))
                .andExpect(status().isBadRequest());

        assertThat(tossPaymentsService.getRequests()).isEmpty();
    }

    @Test
    @DisplayName("DTO 의 타입 코드는 엔티티의 타입 코드와 같다")
    void t50() {
        // toDto() 는 지연 로딩인 작성자·구매자를 읽으므로 트랜잭션 안에서 부른다.
        transactionTemplate.executeWithoutResult(status -> {
            Post post = postFacade.findById(1).orElseThrow();
            Order order = marketFacade.findOrderById(1).orElseThrow();

            assertThat(post.toDto().getModelTypeCode()).isEqualTo(post.getModelTypeCode()).isEqualTo("Post");
            assertThat(order.toDto().getModelTypeCode()).isEqualTo(order.getModelTypeCode()).isEqualTo("Order");

            var orderItem = order.getItems().get(0);
            assertThat(orderItem.toDto().getModelTypeCode()).isEqualTo(orderItem.getModelTypeCode()).isEqualTo("OrderItem");
        });
    }

    @Test
    @DisplayName("PAYOUT_MEMBER 에도 회원 6명이 같은 id, username, 생성일, 활동점수로 복제된다")
    void t51() {
        Integer sameCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM MEMBER_MEMBER M
                INNER JOIN PAYOUT_MEMBER PM ON PM.ID = M.ID
                WHERE PM.USERNAME = M.USERNAME
                AND PM.NICKNAME = M.NICKNAME
                AND PM.CREATE_DATE = M.CREATE_DATE
                AND PM.ACTIVITY_SCORE = M.ACTIVITY_SCORE
                AND PM.PASSWORD = ''
                """, Integer.class);

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_MEMBER", Integer.class)).isEqualTo(6);
        assertThat(sameCount).isEqualTo(6);
    }

    @Test
    @DisplayName("이미 있는 회원을 정산 모듈에 다시 동기화하면 PayoutMemberCreatedEvent 가 나가지 않는다")
    void t52() {
        Member user1 = memberFacade.findByUsername("user1").orElseThrow();

        payoutFacade.syncMember(user1.toDto());

        assertThat(applicationEvents.stream(PayoutMemberCreatedEvent.class)).isEmpty();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT", Integer.class)).isEqualTo(10);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_MEMBER", Integer.class)).isEqualTo(6);
    }

    @Test
    @DisplayName("정산서 4건이 집행되었고(system 은 두 번), 회원마다 열려 있는 금액 0 의 정산서가 1개씩 있다")
    void t53() {
        List<Map<String, Object>> payouts = jdbcTemplate.queryForList(
                "SELECT PAYEE_ID, AMOUNT, PAYOUT_DATE FROM PAYOUT_PAYOUT ORDER BY PAYEE_ID, ID"
        );

        // 처음 6건 + 직접 집행 후 1건 + 배치 집행 후 3건
        assertThat(payouts).hasSize(10);

        // 집행된 정산서 : system 2,500(직접) + 4,500(배치) = 7,000 / user1 40,500 / user2 22,500
        List<Map<String, Object>> completedPayouts = payouts.stream().filter(row -> row.get("PAYOUT_DATE") != null).toList();

        assertThat(completedPayouts).extracting(row -> row.get("PAYEE_ID")).containsExactly(1, 1, 4, 5);
        assertThat(completedPayouts).extracting(row -> row.get("AMOUNT")).containsExactly(2_500L, 4_500L, 40_500L, 22_500L);

        // 열려 있는 정산서 : 회원마다 정확히 1개, 금액은 전부 0
        List<Map<String, Object>> activePayouts = payouts.stream().filter(row -> row.get("PAYOUT_DATE") == null).toList();

        assertThat(activePayouts).extracting(row -> row.get("PAYEE_ID")).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(activePayouts).allSatisfy(row -> assertThat(row.get("AMOUNT")).isEqualTo(0L));
    }

    @Test
    @DisplayName("GET /api/v1/market/orders/1/items 는 1번 주문의 품목 4개를 구매자, 판매자 정보와 함께 돌려준다")
    void t54() throws Exception {
        mockMvc.perform(get("/api/v1/market/orders/1/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].orderId").value(1))
                .andExpect(jsonPath("$[0].buyerId").value(4))
                .andExpect(jsonPath("$[0].sellerId").value(4))
                .andExpect(jsonPath("$[0].productId").value(1))
                .andExpect(jsonPath("$[0].salePrice").value(10_000))
                .andExpect(jsonPath("$[0].payoutRate").value(90.0))
                .andExpect(jsonPath("$[0].payoutFee").value(1_000))
                .andExpect(jsonPath("$[0].salePriceWithoutFee").value(9_000))
                // 4번째 상품은 user2(5번)가 판매자다. 한 주문 안에 판매자가 여러 명이다.
                .andExpect(jsonPath("$[3].id").value(4))
                .andExpect(jsonPath("$[3].buyerId").value(4))
                .andExpect(jsonPath("$[3].sellerId").value(5))
                .andExpect(jsonPath("$[3].salePrice").value(25_000));
    }

    @Test
    @DisplayName("MarketApiClient 로 받은 주문 품목은 OrderItemDto 로 되돌려진다")
    void t55() {
        List<OrderItemDto> items = marketApiClient.getOrderItems(1);

        assertThat(items).extracting(OrderItemDto::getId).containsExactly(1, 2, 3, 4);
        assertThat(items).extracting(OrderItemDto::getSellerId).containsExactly(4, 4, 4, 5);
        assertThat(items).extracting(OrderItemDto::getSalePrice).containsExactly(10_000L, 15_000L, 20_000L, 25_000L);
        assertThat(items).extracting(OrderItemDto::getPayoutFee).containsExactly(1_000L, 1_500L, 2_000L, 2_500L);
        assertThat(items).extracting(OrderItemDto::getSalePriceWithoutFee).containsExactly(9_000L, 13_500L, 18_000L, 22_500L);
        assertThat(items).allSatisfy(item -> {
            assertThat(item.getOrderId()).isEqualTo(1);
            assertThat(item.getBuyerId()).isEqualTo(4);
            assertThat(item.getPayoutRate()).isEqualTo(90.0);
        });
    }

    @Test
    @DisplayName("결제된 1번 주문의 품목 4개에서 정산 후보 8건이 생기고, 합계는 결제 금액 70,000원과 같다")
    void t56() {
        List<Map<String, Object>> candidates = jdbcTemplate.queryForList("""
                SELECT EVENT_TYPE, REL_TYPE_CODE, REL_ID, PAYER_ID, PAYEE_ID, AMOUNT
                FROM PAYOUT_PAYOUT_CANDIDATE_ITEM
                ORDER BY ID
                """);

        assertThat(candidates).hasSize(8);

        // 품목 1개마다 수수료, 판매 대금 순서로 2건씩
        assertThat(candidates).extracting(row -> row.get("EVENT_TYPE")).containsExactly(
                "정산__상품판매_수수료", "정산__상품판매_대금",
                "정산__상품판매_수수료", "정산__상품판매_대금",
                "정산__상품판매_수수료", "정산__상품판매_대금",
                "정산__상품판매_수수료", "정산__상품판매_대금"
        );
        assertThat(candidates).extracting(row -> row.get("REL_ID")).containsExactly(1, 1, 2, 2, 3, 3, 4, 4);
        assertThat(candidates).extracting(row -> row.get("AMOUNT"))
                .containsExactly(1_000L, 9_000L, 1_500L, 13_500L, 2_000L, 18_000L, 2_500L, 22_500L);
        // 수수료는 system(1번), 판매 대금은 판매자(user1 = 4번, user2 = 5번)가 받는다.
        assertThat(candidates).extracting(row -> row.get("PAYEE_ID")).containsExactly(1, 4, 1, 4, 1, 4, 1, 5);

        assertThat(candidates).allSatisfy(row -> {
            assertThat(row.get("REL_TYPE_CODE")).isEqualTo("OrderItem");
            // 내는 쪽은 구매자(user1 = 4번)
            assertThat(row.get("PAYER_ID")).isEqualTo(4);
        });

        assertThat(jdbcTemplate.queryForObject("SELECT SUM(AMOUNT) FROM PAYOUT_PAYOUT_CANDIDATE_ITEM", Long.class)).isEqualTo(70_000L);

    }

    @Test
    @DisplayName("대기 기간이 지난 후보 8건이 수령인별 정산서에 담기고, 후보에는 만들어진 정산 항목이 연결된다")
    void t57() {
        assertThat(PayoutPolicy.PAYOUT_READY_WAITING_DAYS).isEqualTo(14);

        // 후보와 정산 항목을 이어서 본다. 종류, 관련 대상, 결제 시각, 내는 쪽, 받는 쪽, 금액이 그대로 옮겨져야 한다.
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT C.ID AS CANDIDATE_ID, I.ID AS ITEM_ID, P.PAYEE_ID AS PAYOUT_PAYEE_ID,
                       C.PAYEE_ID AS C_PAYEE_ID, I.PAYEE_ID AS I_PAYEE_ID,
                       C.PAYER_ID AS C_PAYER_ID, I.PAYER_ID AS I_PAYER_ID,
                       C.EVENT_TYPE AS C_EVENT_TYPE, I.EVENT_TYPE AS I_EVENT_TYPE,
                       C.REL_TYPE_CODE AS C_REL_TYPE_CODE, I.REL_TYPE_CODE AS I_REL_TYPE_CODE,
                       C.REL_ID AS C_REL_ID, I.REL_ID AS I_REL_ID,
                       C.PAYMENT_DATE AS C_PAYMENT_DATE, I.PAYMENT_DATE AS I_PAYMENT_DATE,
                       C.AMOUNT AS C_AMOUNT, I.AMOUNT AS I_AMOUNT
                FROM PAYOUT_PAYOUT_CANDIDATE_ITEM C
                INNER JOIN PAYOUT_PAYOUT_ITEM I ON I.ID = C.PAYOUT_ITEM_ID
                INNER JOIN PAYOUT_PAYOUT P ON P.ID = I.PAYOUT_ID
                ORDER BY C.ID
                """);

        // 8건 모두 연결되어 있고, 정산 항목은 서로 다르다. (같은 후보가 두 번 담기지 않았다)
        assertThat(rows).hasSize(8);
        assertThat(rows).extracting(row -> row.get("ITEM_ID")).doesNotHaveDuplicates();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT_ITEM", Integer.class)).isEqualTo(8);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT_CANDIDATE_ITEM WHERE PAYOUT_ITEM_ID IS NULL", Integer.class)).isZero();

        assertThat(rows).allSatisfy(row -> {
            // 받는 사람의 정산서에 담겼다.
            assertThat(row.get("PAYOUT_PAYEE_ID")).isEqualTo(row.get("C_PAYEE_ID"));
            assertThat(row.get("I_PAYEE_ID")).isEqualTo(row.get("C_PAYEE_ID"));
            assertThat(row.get("I_PAYER_ID")).isEqualTo(row.get("C_PAYER_ID"));
            assertThat(row.get("I_EVENT_TYPE")).isEqualTo(row.get("C_EVENT_TYPE"));
            assertThat(row.get("I_REL_TYPE_CODE")).isEqualTo(row.get("C_REL_TYPE_CODE"));
            assertThat(row.get("I_REL_ID")).isEqualTo(row.get("C_REL_ID"));
            assertThat(row.get("I_PAYMENT_DATE")).isEqualTo(row.get("C_PAYMENT_DATE"));
            assertThat(row.get("I_AMOUNT")).isEqualTo(row.get("C_AMOUNT"));
        });

        // 정산서의 합계는 담긴 항목의 합과 같다.
        Integer mismatchCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM PAYOUT_PAYOUT P
                WHERE P.AMOUNT <> (SELECT COALESCE(SUM(I.AMOUNT), 0) FROM PAYOUT_PAYOUT_ITEM I WHERE I.PAYOUT_ID = P.ID)
                """, Integer.class);

        assertThat(mismatchCount).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT SUM(AMOUNT) FROM PAYOUT_PAYOUT", Long.class)).isEqualTo(70_000L);
    }

    @Test
    @DisplayName("모든 후보를 처리한 뒤 다시 모으면 0건이고 아무것도 바뀌지 않는다")
    void t58() {
        RsData<Integer> rsData = payoutFacade.collectPayoutItemsMore(10);

        assertThat(rsData.getResultCode()).isEqualTo("200-1");
        assertThat(rsData.getData()).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT_ITEM", Integer.class)).isEqualTo(8);
        assertThat(jdbcTemplate.queryForObject("SELECT SUM(AMOUNT) FROM PAYOUT_PAYOUT", Long.class)).isEqualTo(70_000L);
    }

    @Test
    @DisplayName("스프링 배치의 실행 기록 테이블 6개가 만들어져 있다")
    void t59() {
        List<String> batchTableNames = jdbcTemplate.queryForList(
                "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME LIKE 'BATCH\\_%' ORDER BY TABLE_NAME",
                String.class
        );

        assertThat(batchTableNames).containsExactly(
                "BATCH_JOB_EXECUTION",
                "BATCH_JOB_EXECUTION_CONTEXT",
                "BATCH_JOB_EXECUTION_PARAMS",
                "BATCH_JOB_INSTANCE",
                "BATCH_STEP_EXECUTION",
                "BATCH_STEP_EXECUTION_CONTEXT"
        );
    }

    @Test
    @DisplayName("배치 테이블 생성 스크립트를 다시 실행해도(앱 재실행) 오류로 죽지 않고 테이블은 그대로다")
    void t60() {
        // 이미 테이블이 있는 DB 에 스크립트를 한 번 더 실행한다.
        assertThatCode(() -> notProdDataSourceInitializer.afterPropertiesSet()).doesNotThrowAnyException();

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME LIKE 'BATCH\\_%'", Integer.class
        )).isEqualTo(6);
    }

    @Test
    @DisplayName("정산 잡이 오늘 날짜로 한 번 실행되어 완료되었고, 모으기 스텝은 6건, 집행 스텝은 3건을 처리했다")
    void t61() {
        List<Map<String, Object>> jobExecutions = jdbcTemplate.queryForList("""
                SELECT JI.JOB_NAME, JE.STATUS, JE.EXIT_CODE, JP.PARAMETER_NAME, JP.PARAMETER_VALUE
                FROM BATCH_JOB_EXECUTION JE
                INNER JOIN BATCH_JOB_INSTANCE JI ON JI.JOB_INSTANCE_ID = JE.JOB_INSTANCE_ID
                INNER JOIN BATCH_JOB_EXECUTION_PARAMS JP ON JP.JOB_EXECUTION_ID = JE.JOB_EXECUTION_ID
                """);

        assertThat(jobExecutions).hasSize(1);
        assertThat(jobExecutions.get(0).get("JOB_NAME")).isEqualTo("payoutCollectItemsAndCompletePayoutsJob");
        assertThat(jobExecutions.get(0).get("STATUS")).isEqualTo("COMPLETED");
        assertThat(jobExecutions.get(0).get("EXIT_CODE")).isEqualTo("COMPLETED");
        assertThat(jobExecutions.get(0).get("PARAMETER_NAME")).isEqualTo("runDate");
        assertThat(jobExecutions.get(0).get("PARAMETER_VALUE")).isEqualTo(java.time.LocalDate.now().toString());

        // 스텝은 모으기 -> 집행 순서로 실행된다.
        List<Map<String, Object>> stepExecutions = jdbcTemplate.queryForList(
                "SELECT STEP_NAME, STATUS, WRITE_COUNT, COMMIT_COUNT FROM BATCH_STEP_EXECUTION ORDER BY STEP_EXECUTION_ID"
        );

        assertThat(stepExecutions).extracting(row -> row.get("STEP_NAME"))
                .containsExactly("payoutCollectItemsStep", "payoutCompletePayouts");
        assertThat(stepExecutions).extracting(row -> row.get("STATUS")).containsExactly("COMPLETED", "COMPLETED");
        // 모으기 : 8건 중 2건은 직접 모았고 배치는 남은 6건(정산 항목 수)을 처리했다.
        // 집행 : 1건은 직접 집행했고 배치는 3건(정산서 수)을 처리했다.
        assertThat(stepExecutions).extracting(row -> ((Number) row.get("WRITE_COUNT")).intValue()).containsExactly(6, 3);
        // 각 스텝은 처리한 호출 1번 + 0건이라 끝낸 호출 1번
        assertThat(stepExecutions).extracting(row -> ((Number) row.get("COMMIT_COUNT")).intValue()).containsExactly(2, 2);

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT_ITEM", Integer.class)).isEqualTo(8);
    }

    @Test
    @DisplayName("같은 날 잡을 다시 실행하면 이미 완료된 잡이라 실행되지 않는다")
    void t62() {
        payoutDataInit.runCollectItemsAndCompletePayoutsBatchJob();

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BATCH_JOB_EXECUTION", Integer.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BATCH_STEP_EXECUTION", Integer.class)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT_ITEM", Integer.class)).isEqualTo(8);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT", Integer.class)).isEqualTo(10);
    }

    @Test
    @DisplayName("정산 집행으로 holding 지갑에서 수령인 지갑으로 돈이 옮겨지고, 지급과 수령 로그가 4쌍 남는다")
    void t63() {
        List<Map<String, Object>> logs = jdbcTemplate.queryForList("""
                SELECT WALLET_ID, EVENT_TYPE, REL_ID, AMOUNT, BALANCE
                FROM CASH_CASH_LOG
                WHERE REL_TYPE_CODE = 'Payout'
                ORDER BY ID
                """);

        // 정산서 1건마다 지급(holding), 수령(수령인) 순서로 2건씩
        // 첫 쌍은 직접 집행한 system 2,500. 나머지 세 쌍은 배치가 정산서 id 순(user1, user2, system 의 새 정산서)으로 집행했다.
        assertThat(logs).extracting(row -> row.get("EVENT_TYPE")).containsExactly(
                "정산지급__상품판매_수수료", "정산수령__상품판매_수수료",
                "정산지급__상품판매_대금", "정산수령__상품판매_대금",
                "정산지급__상품판매_대금", "정산수령__상품판매_대금",
                "정산지급__상품판매_수수료", "정산수령__상품판매_수수료"
        );
        assertThat(logs).extracting(row -> row.get("WALLET_ID")).containsExactly(2, 1, 2, 4, 2, 5, 2, 1);
        assertThat(logs).extracting(row -> row.get("AMOUNT"))
                .containsExactly(-2_500L, 2_500L, -40_500L, 40_500L, -22_500L, 22_500L, -4_500L, 4_500L);
        // holding : 70,000 -> 67,500 -> 27,000 -> 4,500 -> 0 / system : 2,500 -> 7,000
        assertThat(logs).extracting(row -> row.get("BALANCE"))
                .containsExactly(67_500L, 2_500L, 27_000L, 270_500L, 4_500L, 172_500L, 0L, 7_000L);

        // 로그가 가리키는 정산서는 집행된 정산서이고, 금액과 수령인이 일치한다.
        List<Map<String, Object>> creditLogs = jdbcTemplate.queryForList("""
                SELECT L.HOLDER_ID, L.AMOUNT, P.PAYEE_ID, P.AMOUNT AS PAYOUT_AMOUNT, P.PAYOUT_DATE
                FROM CASH_CASH_LOG L
                INNER JOIN PAYOUT_PAYOUT P ON P.ID = L.REL_ID
                WHERE L.REL_TYPE_CODE = 'Payout' AND L.AMOUNT > 0
                """);

        assertThat(creditLogs).hasSize(4);
        assertThat(creditLogs).allSatisfy(row -> {
            assertThat(row.get("HOLDER_ID")).isEqualTo(row.get("PAYEE_ID"));
            assertThat(row.get("AMOUNT")).isEqualTo(row.get("PAYOUT_AMOUNT"));
            assertThat(row.get("PAYOUT_DATE")).isNotNull();
        });
    }

    @Test
    @DisplayName("집행할 정산서가 없으면 0건이고 돈이 다시 움직이지 않는다")
    void t64() {
        RsData<Integer> rsData = payoutFacade.completePayoutsMore(10);

        assertThat(rsData.getResultCode()).isEqualTo("200-1");
        assertThat(rsData.getData()).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT", Integer.class)).isEqualTo(10);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM CASH_CASH_LOG WHERE REL_TYPE_CODE = 'Payout'", Integer.class)).isEqualTo(8);
        assertThat(jdbcTemplate.queryForObject("SELECT BALANCE FROM CASH_WALLET WHERE ID = 2", Long.class)).isZero();
    }
}
