package com.back.global.rsData;

import com.back.standard.resultType.ResultType;
import lombok.AllArgsConstructor;
import lombok.Getter;

// 처리 결과를 결과코드, 메시지, 데이터 한 묶음으로 돌려준다.
// resultCode 는 "201-1" 처럼 앞 3자리가 HTTP 상태코드와 같은 의미를 갖는다.
@AllArgsConstructor
@Getter
public class RsData<T> implements ResultType {
    private final String resultCode;
    private final String msg;
    private final T data;

    public RsData(String resultCode, String msg) {
        this(resultCode, msg, null);
    }
}
