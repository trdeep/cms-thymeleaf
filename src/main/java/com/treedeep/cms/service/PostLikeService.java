package com.treedeep.cms.service;

import com.treedeep.cms.entity.PostLike;

public interface PostLikeService {

    /**
     * Toggles a like for a post by a specific user. If the user has already liked the post,
     * the like will be removed. Otherwise, a new like will be added.
     *
     * @param postId The ID of the blog post.
     * @param userIdentifier The identifier of the user.
     * @return true if the post is now liked, false if the like was removed.
     */
    boolean toggleLike(String postId, String userIdentifier);

    /**
     * Counts the number of likes for a specific post.
     *
     * @param postId The ID of the blog post.
     * @return The number of likes.
     */
    long countLikesByPostId(String postId);

    /**
     * Checks if a user has liked a specific post.
     *
     * @param postId The ID of the blog post.
     * @param userIdentifier The identifier of the user.
     * @return true if the user has liked the post, false otherwise.
     */
    boolean hasUserLiked(String postId, String userIdentifier);
} 