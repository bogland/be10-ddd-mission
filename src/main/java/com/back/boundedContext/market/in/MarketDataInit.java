package com.back.boundedContext.market.in;

import com.back.boundedContext.market.app.MarketFacade;
import com.back.boundedContext.market.domain.MarketMember;
import com.back.shared.post.dto.PostDto;
import com.back.shared.post.out.PostApiClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 마켓 모듈의 초기 데이터
@Configuration
@Slf4j
public class MarketDataInit {
    // 같은 클래스 안에서 직접 호출하면 @Transactional 이 적용되지 않으므로, 프록시(self)를 거쳐 호출한다.
    private final MarketDataInit self;
    private final MarketFacade marketFacade;
    private final PostApiClient postApiClient;

    public MarketDataInit(@Lazy MarketDataInit self, MarketFacade marketFacade, PostApiClient postApiClient) {
        this.self = self;
        this.marketFacade = marketFacade;
        this.postApiClient = postApiClient;
    }

    // 글 초기화(@Order(2)) 뒤에 실행된다. 상품으로 만들 글이 먼저 있어야 한다.
    @Bean
    @Order(3)
    public ApplicationRunner marketDataInitApplicationRunner() {
        return _ -> {
            self.makeBaseProducts();
        };
    }

    // 글 6개를 글 모듈의 API 로 받아와 상품 6개를 만든다.
    @Transactional
    public void makeBaseProducts() {
        // 이미 상품이 있으면 건너뛴다.
        if (marketFacade.productsCount() > 0) return;

        List<PostDto> posts = postApiClient.getItems();

        // 목록은 id 내림차순이다. 목록의 위치와 글 번호가 반대이므로 주의한다.
        PostDto post1 = posts.get(5);
        PostDto post2 = posts.get(4);
        PostDto post3 = posts.get(3);
        PostDto post4 = posts.get(2);
        PostDto post5 = posts.get(1);
        PostDto post6 = posts.get(0);

        MarketMember user1 = marketFacade.findMemberByUsername("user1").orElseThrow();
        MarketMember user2 = marketFacade.findMemberByUsername("user2").orElseThrow();
        MarketMember user3 = marketFacade.findMemberByUsername("user3").orElseThrow();

        // 글의 id, 제목, 내용을 값으로 넘긴다. 상품은 글 엔티티를 알지 못한다.
        marketFacade.createProduct(user1, "Post", post1.getId(), post1.getTitle(), post1.getContent(), 10_000, 10_000);
        marketFacade.createProduct(user1, "Post", post2.getId(), post2.getTitle(), post2.getContent(), 15_000, 15_000);
        marketFacade.createProduct(user1, "Post", post3.getId(), post3.getTitle(), post3.getContent(), 20_000, 20_000);
        marketFacade.createProduct(user2, "Post", post4.getId(), post4.getTitle(), post4.getContent(), 25_000, 25_000);
        marketFacade.createProduct(user2, "Post", post5.getId(), post5.getTitle(), post5.getContent(), 30_000, 30_000);
        marketFacade.createProduct(user3, "Post", post6.getId(), post6.getTitle(), post6.getContent(), 35_000, 35_000);
    }
}
