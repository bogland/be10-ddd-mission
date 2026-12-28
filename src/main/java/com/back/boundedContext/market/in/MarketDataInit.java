package com.back.boundedContext.market.in;

import com.back.boundedContext.market.app.MarketFacade;
import com.back.boundedContext.market.domain.Cart;
import com.back.boundedContext.market.domain.MarketMember;
import com.back.boundedContext.market.domain.Order;
import com.back.boundedContext.market.domain.Product;
import com.back.shared.post.dto.PostDto;
import com.back.shared.post.out.PostApiClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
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
    // 주문 엔티티(Order)와 이름이 겹치므로 어노테이션은 전체 이름으로 쓴다.
    @org.springframework.core.annotation.Order(3)
    public ApplicationRunner marketDataInitApplicationRunner() {
        return _ -> {
            self.makeBaseProducts();
            self.makeBaseCartItems();
            self.makeBaseOrders();
            self.makeBasePaidOrders();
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
        marketFacade.createProduct(user1, post1.getModelTypeCode(), post1.getId(), post1.getTitle(), post1.getContent(), 10_000, 10_000);
        marketFacade.createProduct(user1, post2.getModelTypeCode(), post2.getId(), post2.getTitle(), post2.getContent(), 15_000, 15_000);
        marketFacade.createProduct(user1, post3.getModelTypeCode(), post3.getId(), post3.getTitle(), post3.getContent(), 20_000, 20_000);
        marketFacade.createProduct(user2, post4.getModelTypeCode(), post4.getId(), post4.getTitle(), post4.getContent(), 25_000, 25_000);
        marketFacade.createProduct(user2, post5.getModelTypeCode(), post5.getId(), post5.getTitle(), post5.getContent(), 30_000, 30_000);
        marketFacade.createProduct(user3, post6.getModelTypeCode(), post6.getId(), post6.getTitle(), post6.getContent(), 35_000, 35_000);
    }

    // user1 4개, user2 3개, user3 2개를 장바구니에 담는다.
    @Transactional
    public void makeBaseCartItems() {
        MarketMember user1 = marketFacade.findMemberByUsername("user1").orElseThrow();
        MarketMember user2 = marketFacade.findMemberByUsername("user2").orElseThrow();
        MarketMember user3 = marketFacade.findMemberByUsername("user3").orElseThrow();

        // 장바구니는 회원 복제본이 만들어질 때 이벤트로 이미 생성되어 있다.
        Cart cart1 = marketFacade.findCartByBuyer(user1).orElseThrow();
        Cart cart2 = marketFacade.findCartByBuyer(user2).orElseThrow();
        Cart cart3 = marketFacade.findCartByBuyer(user3).orElseThrow();

        // 이미 담겨 있으면 건너뛴다.
        if (cart1.hasItems()) return;

        Product product1 = marketFacade.findProductById(1).orElseThrow();
        Product product2 = marketFacade.findProductById(2).orElseThrow();
        Product product3 = marketFacade.findProductById(3).orElseThrow();
        Product product4 = marketFacade.findProductById(4).orElseThrow();

        // 품목을 따로 save 하지 않는다. 트랜잭션이 끝날 때 장바구니의 변경과 함께 저장된다.
        cart1.addItem(product1);
        cart1.addItem(product2);
        cart1.addItem(product3);
        cart1.addItem(product4);

        cart2.addItem(product1);
        cart2.addItem(product2);
        cart2.addItem(product3);

        cart3.addItem(product1);
        cart3.addItem(product2);
    }

    // 세 회원의 장바구니로 주문 3건을 만든다. 주문하면 장바구니는 비워진다.
    @Transactional
    public void makeBaseOrders() {
        // 이미 주문이 있으면 건너뛴다.
        if (marketFacade.ordersCount() > 0) return;

        MarketMember user1 = marketFacade.findMemberByUsername("user1").orElseThrow();
        MarketMember user2 = marketFacade.findMemberByUsername("user2").orElseThrow();
        MarketMember user3 = marketFacade.findMemberByUsername("user3").orElseThrow();

        Cart cart1 = marketFacade.findCartByBuyer(user1).orElseThrow();
        Cart cart2 = marketFacade.findCartByBuyer(user2).orElseThrow();
        Cart cart3 = marketFacade.findCartByBuyer(user3).orElseThrow();

        marketFacade.createOrder(cart1);
        marketFacade.createOrder(cart2);
        marketFacade.createOrder(cart3);

        // 주문과는 별개의 동작이다. 이후 실습에 쓰려고 user1 의 장바구니만 다시 채워 둔다.
        cart1.addItem(marketFacade.findProductById(1).orElseThrow());
        cart1.addItem(marketFacade.findProductById(2).orElseThrow());
        cart1.addItem(marketFacade.findProductById(3).orElseThrow());
        cart1.addItem(marketFacade.findProductById(4).orElseThrow());
    }

    // 1번 주문(user1, 70,000원)을 PG 결제 없이 예치금만으로 결제한다.
    @Transactional
    public void makeBasePaidOrders() {
        Order order1 = marketFacade.findOrderById(1).orElseThrow();

        // 이미 결제했으면 건너뛴다.
        if (order1.isPaid()) return;

        marketFacade.requestPayment(order1, 0);
    }
}
