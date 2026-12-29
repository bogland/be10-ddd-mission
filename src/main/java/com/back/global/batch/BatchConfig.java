package com.back.global.batch;

import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.configuration.annotation.EnableJdbcJobRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;

// 스프링 배치 설정. 배치의 실행 기록(언제, 어디까지, 성공 여부)을 DB 테이블에 남기게 한다.
@Configuration
@EnableBatchProcessing
@EnableJdbcJobRepository
public class BatchConfig {
    // 실행 기록을 담는 BATCH_ 테이블을 만든다. 스크립트는 스프링 배치 라이브러리 안에 들어 있다.
    // 운영(prod)에서는 실행하지 않는다. 운영 DB 의 테이블은 앱이 자동으로 만들지 않고 직접 관리한다.
    @Bean
    @Profile("!prod")
    public DataSourceInitializer notProdDataSourceInitializer(DataSource dataSource) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("/org/springframework/batch/core/schema-h2.sql"));
        // 두 번째 실행부터는 테이블이 이미 있다. 그 오류로 앱이 죽지 않게 한다.
        populator.setContinueOnError(true);

        DataSourceInitializer initializer = new DataSourceInitializer();
        initializer.setDataSource(dataSource);
        initializer.setDatabasePopulator(populator);

        return initializer;
    }
}
