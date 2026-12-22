package com.back.shared.post.event;

import com.back.shared.post.dto.PostCommentDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

// "댓글이 작성되었다"는 사실
@Getter
@AllArgsConstructor
public class PostCommentCreatedEvent {
    private final PostCommentDto postComment;
}
