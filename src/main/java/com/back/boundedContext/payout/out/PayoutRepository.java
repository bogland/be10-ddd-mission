package com.back.boundedContext.payout.out;

import com.back.boundedContext.payout.domain.Payout;
import com.back.boundedContext.payout.domain.PayoutMember;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayoutRepository extends JpaRepository<Payout, Integer> {
    // 수령인의 열려 있는(아직 집행되지 않은) 정산서
    Optional<Payout> findByPayeeAndPayoutDateIsNull(PayoutMember payee);

    // 아직 집행하지 않았고 금액이 기준보다 큰 정산서를 id 순으로 가져온다.
    List<Payout> findByPayoutDateIsNullAndAmountGreaterThanOrderByIdAsc(long amount, Pageable pageable);
}
