package com.back.shared.post.out;

import com.back.shared.post.dto.PostDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

// 글 모듈의 API 를 호출하는 창구. 다른 모듈은 글 모듈의 클래스 대신 이것을 쓴다.
@Service
public class PostApiClient {
    private final RestClient restClient;

    // 서버 주소는 application.yml 의 custom.global.internalBackUrl 에서 받는다.
    public PostApiClient(@Value("${custom.global.internalBackUrl}") String internalBackUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(internalBackUrl + "/api/v1/post")
                .build();
    }

    // List<PostDto> 처럼 제네릭이 들어간 타입은 ParameterizedTypeReference 로 알려 준다.
    public List<PostDto> getItems() {
        return restClient.get()
                .uri("/posts")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }

    public PostDto getItem(int id) {
        return restClient.get()
                .uri("/posts/%d".formatted(id))
                .retrieve()
                .body(PostDto.class);
    }
}
