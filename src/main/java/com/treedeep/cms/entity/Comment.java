package com.treedeep.cms.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Copyright © XXX 版权所有
 * <p>
 * 评论
 * </p>
 *
 * @author Rubin
 * @since 2025/11/5 02:28
 */
@Entity
@Data
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /**
     * 文章
     */
    private String postId;

    /**
     * 昵称
     */
    private String name;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 内容
     */
    @Lob
    @Column(columnDefinition = "TEXT")
    private String content;

    /**
     * 创建时间
     */
    private LocalDateTime date;

    @PrePersist
    protected void onCreate() {
        date = LocalDateTime.now();
    }
}
