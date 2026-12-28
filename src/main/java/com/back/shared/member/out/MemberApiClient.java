package com.back.shared.member.out;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

// 회원 모듈의 API 를 호출하는 창구. 다른 모듈은 회원 모듈의 클래스 대신 이것을 쓴다.
// 회원 모듈의 API 규격을 담고 있으므로 shared/member 아래에 둔다.
@Service
public class MemberApiClient {
    private final RestClient restClient;

    // 서버 주소는 application.yml 의 custom.global.internalBackUrl 에서 받는다.
    public MemberApiClient(@Value("${custom.global.internalBackUrl}") String internalBackUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(internalBackUrl + "/api/v1/member")
                .build();
    }

    public String getRandomSecureTip() {
        return restClient.get()
                .uri("/members/randomSecureTip")
                .retrieve()
                .body(String.class);
    }
}
