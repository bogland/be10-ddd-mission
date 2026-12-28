package com.back.global.jpa.entity;

import com.back.global.global.GlobalConfig;
import com.back.standard.modelType.HasModelTypeCode;
import jakarta.persistence.MappedSuperclass;

import java.time.LocalDateTime;

// 모든 엔티티의 최상위 부모
// "모든 엔티티는 id, 생성일, 수정일을 가진다"는 약속만 하고, 값을 어떻게 채울지는 자식이 정한다.
@MappedSuperclass
public abstract class BaseEntity implements HasModelTypeCode {
    public abstract int getId();

    public abstract LocalDateTime getCreateDate();

    public abstract LocalDateTime getModifyDate();

    @Override
    public String getModelTypeCode() {
        return this.getClass().getSimpleName();
    }

    // 엔티티 안에서 이벤트를 발행할 때 쓴다.
    protected void publishEvent(Object event) {
        GlobalConfig.getEventPublisher().publish(event);
    }
}
