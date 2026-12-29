package com.back.boundedContext.payout.in;

import com.back.boundedContext.payout.app.PayoutFacade;
import com.back.boundedContext.payout.domain.PayoutPolicy;
import com.back.standard.ut.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.JobRestartException;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// 정산 모듈의 초기 데이터
@Configuration
@Slf4j
public class PayoutDataInit {
    // 같은 클래스 안에서 직접 호출하면 @Transactional 이 적용되지 않으므로, 프록시(self)를 거쳐 호출한다.
    private final PayoutDataInit self;
    private final PayoutFacade payoutFacade;
    private final JobOperator jobOperator;
    private final Job payoutCollectItemsJob;

    public PayoutDataInit(@Lazy PayoutDataInit self, PayoutFacade payoutFacade, JobOperator jobOperator, Job payoutCollectItemsJob) {
        this.self = self;
        this.payoutFacade = payoutFacade;
        this.jobOperator = jobOperator;
        this.payoutCollectItemsJob = payoutCollectItemsJob;
    }

    // 마켓 초기화(@Order(3)) 뒤에 실행된다. 1번 주문이 결제되어 정산 후보가 만들어져 있어야 한다.
    @Bean
    @Order(4)
    public ApplicationRunner payoutDataInitApplicationRunner() {
        return _ -> {
            self.forceMakePayoutReadyCandidatesItems();
            self.collectPayoutItemsMore();
            self.runCollectPayoutItemsBatchJob();
            self.completePayoutsMore();
        };
    }

    // 14일을 기다릴 수 없어서 넣은 실습용 코드. 후보의 결제 시각을 대기 기간보다 하루 더 전으로 바꾼다.
    // setter 를 열지 않으려고 리플렉션을 쓴다. 엔티티가 바뀌었으므로 트랜잭션이 끝날 때 DB 에 반영된다.
    @Transactional
    public void forceMakePayoutReadyCandidatesItems() {
        payoutFacade.findPayoutCandidateItems().forEach(item ->
                Util.reflection.setField(
                        item,
                        "paymentDate",
                        LocalDateTime.now().minusDays(PayoutPolicy.PAYOUT_READY_WAITING_DAYS + 1)
                )
        );
    }

    // 8건 중 4건만 직접 모은다. 나머지 4건은 아래 배치 잡이 처리한다.
    @Transactional
    public void collectPayoutItemsMore() {
        payoutFacade.collectPayoutItemsMore(4);
    }

    // 트랜잭션을 걸지 않는다. 배치가 스텝마다 자기 트랜잭션을 관리한다.
    public void runCollectPayoutItemsBatchJob() {
        // 같은 잡을 같은 파라미터로 이미 성공시켰으면 스프링 배치가 다시 실행하지 않는다.
        // 오늘 날짜를 넘기므로 하루에 한 번만 실행된다.
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("runDate", LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE))
                .toJobParameters();

        try {
            jobOperator.start(payoutCollectItemsJob, jobParameters);
        } catch (JobInstanceAlreadyCompleteException e) {
            log.error("Job instance already complete", e);
        } catch (JobExecutionAlreadyRunningException e) {
            log.error("Job execution already running", e);
        } catch (InvalidJobParametersException e) {
            log.error("Invalid job parameters", e);
        } catch (JobRestartException e) {
            log.error("job restart exception", e);
        }
    }

    // 금액이 모인 정산서를 집행한다. 대상은 3건이라 첫 호출에서 모두 처리되고 나머지는 0건이다.
    @Transactional
    public void completePayoutsMore() {
        payoutFacade.completePayoutsMore(4);
        payoutFacade.completePayoutsMore(2);
        payoutFacade.completePayoutsMore(2);
    }
}
