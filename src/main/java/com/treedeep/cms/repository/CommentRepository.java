package com.treedeep.cms.repository;

import com.treedeep.cms.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    /**
     * Finds all comments for a specific blog post, ordered by date descending.
     *
     * @param postId The ID of the blog post.
     * @return A list of comments for the given post ID, ordered by newest first.
     */
    List<Comment> findByPostIdOrderByDateDesc(String postId);
} 