package com.back;

import com.back.boundedContext.payout.in.PayoutScheduler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.test.context.ActiveProfiles;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// 스케줄러가 잡을 실행하면 배치 실행 기록이 늘어난다. 다른 테스트의 기준 수치에 영향을 주지 않도록 DB 를 따로 쓴다.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:db_test_scheduler;MODE=MySQL")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(TestApiClientConfig.class)
class PayoutSchedulerTests {
    @Autowired
    private ObjectProvider<PayoutScheduler> payoutSchedulerProvider;
    @Autowired
    private JobOperator jobOperator;
    @Autowired
    private Job payoutCollectItemsAndCompletePayoutsJob;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("스케줄링이 켜져 있고, 스케줄러는 prod 프로필 전용이며 한국 시간 01시, 04시, 22시에 실행된다")
    void t1() {
        assertThat(BackApplication.class.isAnnotationPresent(EnableScheduling.class)).isTrue();

        assertThat(PayoutScheduler.class.getAnnotation(Profile.class).value()).containsExactly("prod");
        // prod 가 아닌 환경에서는 빈으로 등록되지 않는다.
        assertThat(payoutSchedulerProvider.getIfAvailable()).isNull();

        List<Scheduled> schedules = Arrays.stream(PayoutScheduler.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(Scheduled.class))
                .map(method -> method.getAnnotation(Scheduled.class))
                .toList();

        assertThat(schedules).extracting(Scheduled::cron)
                .containsExactlyInAnyOrder("0 0 1 * * *", "0 0 4 * * *", "0 0 22 * * *");
        assertThat(schedules).extracting(Scheduled::zone).containsOnly("Asia/Seoul");
    }

    @Test
    @DisplayName("스케줄러가 실행할 때마다 runDateTime 으로 새 잡이 실행되지만, 이미 정산된 것은 다시 정산되지 않는다")
    void t2() throws Exception {
        // 앱이 뜰 때 초기 데이터 코드가 runDate 로 잡을 한 번 실행해 두었다.
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BATCH_JOB_EXECUTION", Integer.class)).isEqualTo(1);

        // test 프로필에는 빈이 없으므로 직접 만들어서 예약된 메서드를 호출한다.
        PayoutScheduler payoutScheduler = new PayoutScheduler(jobOperator, payoutCollectItemsAndCompletePayoutsJob);

        payoutScheduler.runAt01();
        payoutScheduler.runAt04();
        payoutScheduler.runAt22();

        // 같은 날이어도 시각이 달라 잡 인스턴스가 매번 새로 만들어진다.
        List<Map<String, Object>> jobExecutions = jdbcTemplate.queryForList("""
                SELECT JE.STATUS, JP.PARAMETER_NAME, JP.PARAMETER_VALUE
                FROM BATCH_JOB_EXECUTION JE
                INNER JOIN BATCH_JOB_EXECUTION_PARAMS JP ON JP.JOB_EXECUTION_ID = JE.JOB_EXECUTION_ID
                ORDER BY JE.JOB_EXECUTION_ID
                """);

        assertThat(jobExecutions).hasSize(4);
        assertThat(jobExecutions).extracting(row -> row.get("STATUS")).containsOnly("COMPLETED");
        assertThat(jobExecutions).extracting(row -> row.get("PARAMETER_NAME"))
                .containsExactly("runDate", "runDateTime", "runDateTime", "runDateTime");
        assertThat(jobExecutions).extracting(row -> row.get("PARAMETER_VALUE")).doesNotHaveDuplicates();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BATCH_JOB_INSTANCE", Integer.class)).isEqualTo(4);

        // 처리할 것이 없어도 스텝은 0건으로 완료된다.
        List<Map<String, Object>> stepExecutions = jdbcTemplate.queryForList(
                "SELECT STATUS, WRITE_COUNT FROM BATCH_STEP_EXECUTION ORDER BY STEP_EXECUTION_ID"
        );

        assertThat(stepExecutions).extracting(row -> row.get("STATUS")).containsOnly("COMPLETED");
        assertThat(stepExecutions).extracting(row -> ((Number) row.get("WRITE_COUNT")).intValue())
                .containsExactly(6, 3, 0, 0, 0, 0, 0, 0);

        // 업무 데이터는 그대로다. 정산 항목, 정산서, 지급 로그, 잔액이 늘지 않았다.
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT_ITEM", Integer.class)).isEqualTo(8);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PAYOUT_PAYOUT", Integer.class)).isEqualTo(10);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM CASH_CASH_LOG WHERE REL_TYPE_CODE = 'Payout'", Integer.class)).isEqualTo(8);
        assertThat(jdbcTemplate.queryForList("SELECT BALANCE FROM CASH_WALLET ORDER BY ID", Long.class))
                .containsExactly(7_000L, 0L, 0L, 270_500L, 172_500L, 0L);
    }
}
