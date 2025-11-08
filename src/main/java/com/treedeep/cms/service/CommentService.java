package com.treedeep.cms.service;

import com.treedeep.cms.entity.Comment;
import java.util.List;

public interface CommentService {

    /**
     * Finds all comments for a given post ID, ordered by date descending.
     *
     * @param postId The ID of the blog post.
     * @return A list of comments.
     */
    List<Comment> findCommentsByPostId(String postId);

    /**
     * Saves a new comment.
     *
     * @param comment The comment entity to save.
     * @return The saved comment entity.
     */
    Comment saveComment(Comment comment);
} 