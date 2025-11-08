package com.treedeep.cms.service.impl;

import com.treedeep.cms.entity.PostLike;
import com.treedeep.cms.repository.PostLikeRepository;
import com.treedeep.cms.service.PostLikeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostLikeServiceImpl implements PostLikeService {

    private final Logger logger = LoggerFactory.getLogger(PostLikeServiceImpl.class);
    private final PostLikeRepository postLikeRepository;

    @Autowired
    public PostLikeServiceImpl(PostLikeRepository postLikeRepository) {
        this.postLikeRepository = postLikeRepository;
    }

    @Override
    @Transactional
    public boolean toggleLike(String postId, String userIdentifier) {
        logger.debug("Toggling like for post: {}, user: {}", postId, userIdentifier);
        
        PostLike existingLike = postLikeRepository.findByPostIdAndUserIdentifier(postId, userIdentifier);
        
        if (existingLike != null) {
            // User already liked this post, so remove the like
            postLikeRepository.delete(existingLike);
            logger.debug("Removed like for post: {}, user: {}", postId, userIdentifier);
            return false;
        } else {
            // User hasn't liked this post yet, so add a new like
            PostLike newLike = new PostLike();
            newLike.setPostId(postId);
            newLike.setUserIdentifier(userIdentifier);
            postLikeRepository.save(newLike);
            logger.debug("Added like for post: {}, user: {}", postId, userIdentifier);
            return true;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long countLikesByPostId(String postId) {
        return postLikeRepository.countByPostId(postId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasUserLiked(String postId, String userIdentifier) {
        return postLikeRepository.findByPostIdAndUserIdentifier(postId, userIdentifier) != null;
    }
} 