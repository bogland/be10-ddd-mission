package com.back.global.jpa.entity;

import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;

import java.time.LocalDateTime;

// id, createDate, modifyDate 를 자동으로 채우지 않는 부모
// 다른 모듈의 원본을 복제한 엔티티가 쓴다. 값은 전부 원본에서 받아온다.
@MappedSuperclass
@Getter
public abstract class BaseIdAndTimeManual extends BaseEntity {
    @Id
    private int id;
    private LocalDateTime createDate;
    private LocalDateTime modifyDate;
}
