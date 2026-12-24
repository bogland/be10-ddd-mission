package com.back.boundedContext.market.in;

import com.back.boundedContext.market.app.MarketFacade;
import com.back.shared.post.out.PostApiClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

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

    // 아직은 글 모듈의 API 로 글을 받아오는 것까지만 확인한다. 상품 생성은 다음 강의에서 한다.
    @Transactional
    public void makeBaseProducts() {
        postApiClient
                .getItems()
                .forEach(post -> log.info("post.getId() : {}", post.getId()));
    }
}
