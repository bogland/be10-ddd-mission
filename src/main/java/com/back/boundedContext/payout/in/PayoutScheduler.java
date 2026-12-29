package com.back.boundedContext.payout.in;

import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.JobRestartException;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// 정해진 시각에 정산 잡을 실행한다. 컨트롤러, 이벤트 리스너와 같은 in 영역이다.
// 운영 환경에서만 등록된다. 개발 중에 새벽마다 배치가 도는 것을 막는다.
@Profile("prod")
@Component
@RequiredArgsConstructor
public class PayoutScheduler {
    private final JobOperator jobOperator;
    private final Job payoutCollectItemsAndCompletePayoutsJob;

    // 매일 01:00 (KST). zone 을 지정해서 서버의 시간대 설정과 상관없이 한국 시간 기준으로 실행한다.
    @Scheduled(cron = "0 0 1 * * *", zone = "Asia/Seoul")
    public void runAt01() throws JobInstanceAlreadyCompleteException, InvalidJobParametersException,
            JobExecutionAlreadyRunningException, JobRestartException {
        runCollectItemsAndCompletePayoutsBatchJob();
    }

    // 매일 04:00 (KST)
    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    public void runAt04() throws JobInstanceAlreadyCompleteException, InvalidJobParametersException,
            JobExecutionAlreadyRunningException, JobRestartException {
        runCollectItemsAndCompletePayoutsBatchJob();
    }

    // 매일 22:00 (KST)
    @Scheduled(cron = "0 0 22 * * *", zone = "Asia/Seoul")
    public void runAt22() throws JobInstanceAlreadyCompleteException, InvalidJobParametersException,
            JobExecutionAlreadyRunningException, JobRestartException {
        runCollectItemsAndCompletePayoutsBatchJob();
    }

    // 하루에 3번 실행하므로 날짜(runDate)가 아니라 날짜와 시각(runDateTime)을 넘긴다.
    // 날짜만 넘기면 두 번째 실행부터는 "이미 완료된 잡"이라 실행되지 않는다.
    // 잡이 여러 번 실행되어도 중복 정산되지 않는 것은 배치가 아니라
    // "아직 처리되지 않은 것만" 가져오는 모으기와 집행의 조회 조건이 담당한다.
    private void runCollectItemsAndCompletePayoutsBatchJob() throws JobInstanceAlreadyCompleteException,
            InvalidJobParametersException, JobExecutionAlreadyRunningException, JobRestartException {
        JobParameters jobParameters = new JobParametersBuilder()
                .addString(
                        "runDateTime",
                        LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                )
                .toJobParameters();

        jobOperator.start(payoutCollectItemsAndCompletePayoutsJob, jobParameters);
    }
}
