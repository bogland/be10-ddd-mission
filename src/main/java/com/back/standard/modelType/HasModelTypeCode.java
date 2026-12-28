package com.back.standard.modelType;

// "이 객체는 자기 타입 코드를 알려줄 수 있다"는 규격. 엔티티와 DTO 가 함께 구현한다.
// 업무와 관계없는 범용 규격이라 standard 패키지에 둔다.
public interface HasModelTypeCode {
    String getModelTypeCode();
}
