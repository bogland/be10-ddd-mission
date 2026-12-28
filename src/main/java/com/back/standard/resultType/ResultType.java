package com.back.standard.resultType;

// "결과코드와 메시지를 가진다"는 규격. RsData 와 실패 이벤트가 같은 모양임을 드러낸다.
public interface ResultType {
    String getResultCode();

    String getMsg();

    // 데이터가 없는 구현체는 따로 만들지 않아도 된다.
    default <T> T getData() {
        return null;
    }
}
