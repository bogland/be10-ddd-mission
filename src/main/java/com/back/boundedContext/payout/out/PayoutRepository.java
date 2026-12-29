package com.back.boundedContext.payout.out;

import com.back.boundedContext.payout.domain.Payout;
import com.back.boundedContext.payout.domain.PayoutMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PayoutRepository extends JpaRepository<Payout, Integer> {
    // 수령인의 열려 있는(아직 집행되지 않은) 정산서
    Optional<Payout> findByPayeeAndPayoutDateIsNull(PayoutMember payee);
}
