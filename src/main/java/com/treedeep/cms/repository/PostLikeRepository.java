package com.treedeep.cms.repository;

import com.treedeep.cms.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    /**
     * Count the number of likes for a specific post.
     *
     * @param postId The ID of the blog post.
     * @return The number of likes for the given post.
     */
    long countByPostId(String postId);

    /**
     * Check if a user has already liked a specific post.
     *
     * @param postId The ID of the blog post.
     * @param userIdentifier The identifier of the user.
     * @return The PostLike entity if found, or null if not found.
     */
    PostLike findByPostIdAndUserIdentifier(String postId, String userIdentifier);

    /**
     * Delete a like by post ID and user identifier.
     *
     * @param postId The ID of the blog post.
     * @param userIdentifier The identifier of the user.
     * @return The number of records deleted.
     */
    void deleteByPostIdAndUserIdentifier(String postId, String userIdentifier);
} 