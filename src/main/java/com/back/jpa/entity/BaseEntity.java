package com.back.jpa.entity;

import jakarta.persistence.MappedSuperclass;

// 모든 엔티티의 최상위 부모
@MappedSuperclass
public abstract class BaseEntity {
    public String getModelTypeCode() {
        return this.getClass().getSimpleName();
    }
}
