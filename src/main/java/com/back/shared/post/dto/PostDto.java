package com.back.shared.post.dto;

import com.back.standard.modelType.HasModelTypeCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

// 모듈 사이를 오가는 글 정보. 엔티티 대신 필요한 값만 담는다.
// 생성자가 하나뿐이라 JSON 을 객체로 되돌릴 때 Jackson 이 이 생성자를 쓴다.
@AllArgsConstructor
@Getter
public class PostDto implements HasModelTypeCode {
    private final int id;
    private final LocalDateTime createDate;
    private final LocalDateTime modifyDate;
    private final int authorId;
    private final String authorName;
    private final String title;
    private final String content;

    // 엔티티 Post 의 getModelTypeCode() 와 같은 값이어야 한다.
    @Override
    public String getModelTypeCode() {
        return "Post";
    }
}
