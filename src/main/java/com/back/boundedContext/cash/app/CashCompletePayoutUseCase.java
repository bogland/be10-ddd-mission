package com.back.boundedContext.cash.app;

import com.back.boundedContext.cash.domain.CashLog;
import com.back.boundedContext.cash.domain.Wallet;
import com.back.shared.payout.dto.PayoutDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 집행된 정산서의 금액을 holding 지갑에서 수령인 지갑으로 옮긴다. 트랜잭션은 Facade 가 건다.
@Service
@RequiredArgsConstructor
public class CashCompletePayoutUseCase {
    private final CashSupport cashSupport;

    public void completePayout(PayoutDto payout) {
        Wallet holdingWallet = cashSupport.findHoldingWallet().orElseThrow();
        Wallet payeeWallet = cashSupport.findWalletByHolderId(payout.getPayeeId()).orElseThrow();

        // 수령인이 system 이면 수수료, 아니면 판매 대금으로 로그의 종류가 나뉜다.
        holdingWallet.debit(
                payout.getAmount(),
                payout.isPayeeSystem() ? CashLog.EventType.정산지급__상품판매_수수료 : CashLog.EventType.정산지급__상품판매_대금,
                payout.getModelTypeCode(),
                payout.getId()
        );

        payeeWallet.credit(
                payout.getAmount(),
                payout.isPayeeSystem() ? CashLog.EventType.정산수령__상품판매_수수료 : CashLog.EventType.정산수령__상품판매_대금,
                payout.getModelTypeCode(),
                payout.getId()
        );
    }
}
