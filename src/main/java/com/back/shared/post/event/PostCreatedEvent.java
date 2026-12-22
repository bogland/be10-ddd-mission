package com.back.shared.post.event;

import com.back.shared.post.dto.PostDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "글이 작성되었다"는 사실
@Getter
@AllArgsConstructor
public class PostCreatedEvent {
    private final PostDto post;
}
