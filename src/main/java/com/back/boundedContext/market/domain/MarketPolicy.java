package com.back.boundedContext.market.domain;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// 마켓 모듈의 정책 값. 숫자는 application.yml 에서 받는다.
// OrderItem 같은 엔티티는 빈을 주입받을 수 없어서 static 필드로 둔다.
@Service
public class MarketPolicy {
    // 판매가 중 판매자 몫의 비율(%). 나머지 10% 는 수수료다.
    public static double PRODUCT_PAYOUT_RATE;

    @Value("${custom.market.product.payoutRate}")
    public void setProductPayoutRate(double rate) {
        PRODUCT_PAYOUT_RATE = rate;
    }

    // 수수료 = 판매가 - 판매 대금. 빼서 구하므로 둘의 합은 항상 판매가와 같다.
    public static long calculatePayoutFee(long salePrice, double payoutRate) {
        return salePrice - calculateSalePriceWithoutFee(salePrice, payoutRate);
    }

    // 판매자가 받는 판매 대금. 원 단위로 반올림한다.
    public static long calculateSalePriceWithoutFee(long salePrice, double payoutRate) {
        return Math.round(salePrice * payoutRate / 100);
    }
}
