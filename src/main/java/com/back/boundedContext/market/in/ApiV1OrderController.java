package com.back.boundedContext.market.in;

import com.back.boundedContext.market.app.MarketFacade;
import com.back.boundedContext.market.domain.Order;
import com.back.boundedContext.market.domain.OrderItem;
import com.back.global.exception.DomainException;
import com.back.global.rsData.RsData;
import com.back.shared.cash.out.CashApiClient;
import com.back.shared.market.dto.OrderItemDto;
import com.back.shared.market.out.TossPaymentsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/market/orders")
@RequiredArgsConstructor
public class ApiV1OrderController {
    private final MarketFacade marketFacade;
    private final TossPaymentsService tossPaymentsService;
    private final CashApiClient cashApiClient;

    // 토스 결제창에서 결제에 성공하면 프론트가 받는 값들
    public record ConfirmPaymentByTossPaymentsReqBody(
            @NotBlank String paymentKey,
            @NotBlank String orderId,
            @Positive long amount
    ) {
    }

    // 실습용 프론트(코드펜)에서 호출할 수 있도록 허용한다.
    @CrossOrigin(
            origins = {
                    "https://cdpn.io",
                    "https://codepen.io"
            },
            allowedHeaders = "*",
            methods = {RequestMethod.POST}
    )
    @PostMapping("/{id}/payment/confirm/by/tossPayments")
    public RsData<Void> confirmPaymentByTossPayments(
            @PathVariable int id,
            @Valid @RequestBody ConfirmPaymentByTossPaymentsReqBody reqBody
    ) {
        Order order = marketFacade.findOrderById(id).orElseThrow();

        // 토스 승인은 되돌리기 어렵다. 검사를 모두 끝낸 뒤에 승인을 요청한다.
        if (order.isCanceled())
            throw new DomainException("400-1", "이미 취소된 주문입니다.");

        if (order.isPaymentInProgress())
            throw new DomainException("400-2", "이미 결제 진행중인 주문입니다.");

        if (order.isPaid())
            throw new DomainException("400-3", "이미 결제된 주문입니다.");

        if (order.getId() != extractOrderId(reqBody.orderId()))
            throw new DomainException("400-5", "주문번호가 일치하지 않습니다.");

        // 잔액은 캐시 모듈이 주인이므로 API 로 물어본다.
        long walletBalance = cashApiClient.getBalanceByHolderId(order.getBuyer().getId());

        if (order.getSalePrice() > walletBalance + reqBody.amount())
            throw new DomainException("400-4", "결제를 완료하기에 결제 금액이 부족합니다.");

        tossPaymentsService.confirmCardPayment(
                reqBody.paymentKey(),
                reqBody.orderId(),
                reqBody.amount()
        );

        // 여기서부터는 35강의 흐름이다. 이 시점에는 요청만 나간 것이므로 "완료"가 아니라 "시작"이라고 답한다.
        marketFacade.requestPayment(order, reqBody.amount());

        return new RsData<>("202-1", "결제 프로세스가 시작되었습니다.");
    }

    // 다른 모듈(정산)이 주문 품목을 받아 가는 API.
    // toDto() 가 지연 로딩인 주문, 구매자, 상품, 판매자를 읽으므로 DTO 변환까지 트랜잭션 안에서 한다.
    @GetMapping("/{id}/items")
    @Transactional(readOnly = true)
    public List<OrderItemDto> getItems(@PathVariable int id) {
        return marketFacade.findOrderById(id)
                .orElseThrow()
                .getItems()
                .stream()
                .map(OrderItem::toDto)
                .toList();
    }

    // 토스에 보내는 orderId 는 "앞부분-주문번호-뒷부분" 형식이다. 가운데 주문번호를 꺼낸다. 형식이 틀리면 -1.
    private int extractOrderId(String tossOrderId) {
        String[] bits = tossOrderId.split("-", 3);

        if (bits.length < 2) return -1;

        try {
            return Integer.parseInt(bits[1]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
