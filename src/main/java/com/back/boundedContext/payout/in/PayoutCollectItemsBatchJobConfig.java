package com.back.boundedContext.payout.in;

import com.back.boundedContext.payout.app.PayoutFacade;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// 정산 항목 모으기를 배치 잡으로 실행한다.
// 배치도 컨트롤러나 이벤트 리스너처럼 "일을 시작시키는 신호"의 하나라서 in 에 두고, Facade 만 호출한다.
@Slf4j
@Configuration
public class PayoutCollectItemsBatchJobConfig {
    // 한 번 호출에 처리할 최대 건수
    private static final int CHUNK_SIZE = 10;

    private final PayoutFacade payoutFacade;

    public PayoutCollectItemsBatchJobConfig(PayoutFacade payoutFacade) {
        this.payoutFacade = payoutFacade;
    }

    @Bean
    public Job payoutCollectItemsJob(JobRepository jobRepository, Step payoutCollectItemsStep) {
        return new JobBuilder("payoutCollectItemsJob", jobRepository)
                .start(payoutCollectItemsStep)
                .build();
    }

    // 처리한 건수가 있으면 CONTINUABLE 을 돌려줘서 다시 실행되게 하고, 0 이면 FINISHED 로 끝낸다.
    // 몇 번을 불러야 끝나는지 미리 알 필요가 없다.
    @Bean
    public Step payoutCollectItemsStep(JobRepository jobRepository) {
        return new StepBuilder("payoutCollectItemsStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    int processedCount = payoutFacade.collectPayoutItemsMore(CHUNK_SIZE).getData();

                    if (processedCount == 0) {
                        return RepeatStatus.FINISHED;
                    }

                    // 실행 기록(BATCH_STEP_EXECUTION.WRITE_COUNT)에 처리 건수를 남긴다.
                    contribution.incrementWriteCount(processedCount);

                    return RepeatStatus.CONTINUABLE;
                })
                .build();
    }
}
