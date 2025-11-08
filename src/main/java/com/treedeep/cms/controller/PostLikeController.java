package com.treedeep.cms.controller;

import com.treedeep.cms.service.PostLikeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class PostLikeController {

    private final Logger logger = LoggerFactory.getLogger(PostLikeController.class);
    private final PostLikeService postLikeService;

    @Autowired
    public PostLikeController(PostLikeService postLikeService) {
        this.postLikeService = postLikeService;
    }

    /**
     * Toggle like status for a post.
     *
     * @param postId The ID of the blog post.
     * @param request The HTTP request containing session information.
     * @return JSON response with like count and like status.
     */
    @PostMapping("/{postId}/like")
    public ResponseEntity<Map<String, Object>> toggleLike(
            @PathVariable String postId,
            HttpServletRequest request) {
        
        // Get session for user identification
        HttpSession session = request.getSession(true);
        String userIdentifier = session.getId();
        
        // Toggle like and get new status
        boolean isLiked = postLikeService.toggleLike(postId, userIdentifier);
        long likeCount = postLikeService.countLikesByPostId(postId);
        
        // Prepare response
        Map<String, Object> response = new HashMap<>();
        response.put("liked", isLiked);
        response.put("likeCount", likeCount);
        
        logger.debug("Toggled like for post: {}, user: {}, new status: {}, count: {}", 
                     postId, userIdentifier, isLiked, likeCount);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Get like information for a post.
     *
     * @param postId The ID of the blog post.
     * @param request The HTTP request containing session information.
     * @return JSON response with like count and user's like status.
     */
    @GetMapping("/{postId}/like")
    public ResponseEntity<Map<String, Object>> getLikeInfo(
            @PathVariable String postId,
            HttpServletRequest request) {
        
        HttpSession session = request.getSession(false);
        String userIdentifier = session != null ? session.getId() : "";
        
        boolean userLiked = !userIdentifier.isEmpty() && 
                            postLikeService.hasUserLiked(postId, userIdentifier);
        long likeCount = postLikeService.countLikesByPostId(postId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("liked", userLiked);
        response.put("likeCount", likeCount);
        
        return ResponseEntity.ok(response);
    }
} 