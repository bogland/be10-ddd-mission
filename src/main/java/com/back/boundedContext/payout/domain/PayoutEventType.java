package com.back.boundedContext.payout.domain;

// 정산 항목의 종류. 주문 품목 1개에서 수수료와 판매 대금이 따로 나온다.
public enum PayoutEventType {
    정산__상품판매_수수료,
    정산__상품판매_대금
}
