package com.back.boundedContext.market.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MarketPolicyTest {
    @Test
    @DisplayName("정산 비율 90% 이면 10,000원에서 판매 대금 9,000원, 수수료 1,000원이다")
    void t1() {
        assertThat(MarketPolicy.calculateSalePriceWithoutFee(10_000, 90)).isEqualTo(9_000);
        assertThat(MarketPolicy.calculatePayoutFee(10_000, 90)).isEqualTo(1_000);
    }

    @Test
    @DisplayName("나누어 떨어지지 않아도 판매 대금과 수수료의 합은 항상 판매가와 같다")
    void t2() {
        for (long salePrice : new long[]{1, 3, 5, 7, 999, 1_001, 12_345, 33_333}) {
            for (double payoutRate : new double[]{0, 33.3, 50, 87.5, 90, 100}) {
                long salePriceWithoutFee = MarketPolicy.calculateSalePriceWithoutFee(salePrice, payoutRate);
                long payoutFee = MarketPolicy.calculatePayoutFee(salePrice, payoutRate);

                assertThat(salePriceWithoutFee + payoutFee).isEqualTo(salePrice);
                assertThat(payoutFee).isBetween(0L, salePrice);
            }
        }
    }

    @Test
    @DisplayName("판매 대금은 원 단위로 반올림한다")
    void t3() {
        // 5원의 90% 는 4.5원 -> 5원, 수수료는 0원
        assertThat(MarketPolicy.calculateSalePriceWithoutFee(5, 90)).isEqualTo(5);
        assertThat(MarketPolicy.calculatePayoutFee(5, 90)).isZero();

        // 3원의 90% 는 2.7원 -> 3원
        assertThat(MarketPolicy.calculateSalePriceWithoutFee(3, 90)).isEqualTo(3);

        // 4원의 90% 는 3.6원 -> 4원, 1,004원의 90% 는 903.6원 -> 904원
        assertThat(MarketPolicy.calculateSalePriceWithoutFee(1_004, 90)).isEqualTo(904);
        assertThat(MarketPolicy.calculatePayoutFee(1_004, 90)).isEqualTo(100);
    }
}
