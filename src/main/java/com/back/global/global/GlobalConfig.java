package com.back.global.global;

import com.back.global.eventPublisher.EventPublisher;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

// 엔티티는 스프링 빈이 아니라서 주입을 받을 수 없다.
// 엔티티가 이벤트를 발행할 수 있도록 EventPublisher 를 static 으로 보관한다.
@Configuration
public class GlobalConfig {
    @Getter
    private static EventPublisher eventPublisher;

    @Autowired
    public void setEventPublisher(EventPublisher eventPublisher) {
        GlobalConfig.eventPublisher = eventPublisher;
    }
}
