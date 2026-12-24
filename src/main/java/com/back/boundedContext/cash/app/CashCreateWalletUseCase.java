package com.back.boundedContext.cash.app;

import com.back.boundedContext.cash.domain.CashMember;
import com.back.boundedContext.cash.domain.Wallet;
import com.back.boundedContext.cash.out.CashMemberRepository;
import com.back.boundedContext.cash.out.WalletRepository;
import com.back.shared.cash.dto.CashMemberDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

// 회원의 지갑을 만든다. 트랜잭션은 Facade 가 건다.
@Service
@RequiredArgsConstructor
public class CashCreateWalletUseCase {
    private final CashMemberRepository cashMemberRepository;
    private final WalletRepository walletRepository;

    public Wallet createWallet(CashMemberDto holder) {
        // id 만 가진 참조를 얻는다. 연관관계를 맺는 데는 이것으로 충분하다.
        CashMember holderRef = cashMemberRepository.getReferenceById(holder.getId());
        Wallet wallet = new Wallet(holderRef);

        return walletRepository.save(wallet);
    }
}
