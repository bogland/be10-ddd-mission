package com.back.boundedContext.payout.app;

import com.back.boundedContext.payout.domain.Payout;
import com.back.boundedContext.payout.domain.PayoutCandidateItem;
import com.back.boundedContext.payout.domain.PayoutItem;
import com.back.boundedContext.payout.domain.PayoutMember;
import com.back.boundedContext.payout.domain.PayoutPolicy;
import com.back.boundedContext.payout.out.PayoutCandidateItemRepository;
import com.back.boundedContext.payout.out.PayoutRepository;
import com.back.global.rsData.RsData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

// 대기 기간이 지난 정산 후보를 수령인별 정산서에 담는다.
// 한 번에 전부가 아니라 limit 건씩 처리하고 처리한 건수를 돌려준다. 0 이 나올 때까지 반복해서 부른다.
@Service
@RequiredArgsConstructor
public class PayoutCollectPayoutItemsMoreUseCase {
    private final PayoutRepository payoutRepository;
    private final PayoutCandidateItemRepository payoutCandidateItemRepository;

    public RsData<Integer> collectPayoutItemsMore(int limit) {
        List<PayoutCandidateItem> payoutReadyCandidateItems = findPayoutReadyCandidateItems(limit);

        if (payoutReadyCandidateItems.isEmpty())
            return new RsData<>("200-1", "더 이상 정산에 추가할 항목이 없습니다.", 0);

        // 조회한 순서(수령인, id)를 유지하며 수령인별로 묶는다.
        payoutReadyCandidateItems.stream()
                .collect(Collectors.groupingBy(PayoutCandidateItem::getPayee, LinkedHashMap::new, Collectors.toList()))
                .forEach((payee, candidateItems) -> {
                    // 회원마다 열려 있는 정산서가 항상 1개 있다. (42강)
                    Payout payout = findActiveByPayee(payee).orElseThrow();

                    candidateItems.forEach(item -> {
                        PayoutItem payoutItem = payout.addItem(
                                item.getEventType(),
                                item.getRelTypeCode(),
                                item.getRelId(),
                                item.getPaymentDate(),
                                item.getPayer(),
                                item.getPayee(),
                                item.getAmount()
                        );

                        // 후보에 정산 항목을 연결한다. 다음 조회부터는 이 후보가 빠진다.
                        item.setPayoutItem(payoutItem);
                    });
                });

        return new RsData<>(
                "201-1",
                "%d건의 정산데이터가 생성되었습니다.".formatted(payoutReadyCandidateItems.size()),
                payoutReadyCandidateItems.size()
        );
    }

    private List<PayoutCandidateItem> findPayoutReadyCandidateItems(int limit) {
        // 기준 시각 = (오늘 - 대기 기간) 날짜의 0시. 이보다 먼저 결제된 것만 정산 대상이다.
        LocalDateTime daysAgo = LocalDateTime.now()
                .minusDays(PayoutPolicy.PAYOUT_READY_WAITING_DAYS)
                .toLocalDate()
                .atStartOfDay();

        return payoutCandidateItemRepository.findByPayoutItemIsNullAndPaymentDateBeforeOrderByPayeeAscIdAsc(
                daysAgo,
                PageRequest.of(0, limit)
        );
    }

    private Optional<Payout> findActiveByPayee(PayoutMember payee) {
        return payoutRepository.findByPayeeAndPayoutDateIsNull(payee);
    }
}
