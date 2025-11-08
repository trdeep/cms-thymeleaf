package com.treedeep.cms.service.impl;

import com.treedeep.cms.entity.Comment;
import com.treedeep.cms.repository.CommentRepository;
import com.treedeep.cms.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;

    @Autowired
    public CommentServiceImpl(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    @Override
    @Transactional(readOnly = true) // Use read-only transaction for find operations
    public List<Comment> findCommentsByPostId(String postId) {
        return commentRepository.findByPostIdOrderByDateDesc(postId);
    }

    @Override
    @Transactional // Use default transaction for save operations
    public Comment saveComment(Comment comment) {
        // Add any validation or processing logic here if needed
        return commentRepository.save(comment);
    }
} 