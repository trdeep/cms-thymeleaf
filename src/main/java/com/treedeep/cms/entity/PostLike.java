package com.treedeep.cms.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Copyright © XXX 版权所有
 * <p>
 * 点赞
 * </p>
 *
 * @author Rubin
 * @since 2025/11/5 02:28
 */
@Entity
@Table(uniqueConstraints = {
    @UniqueConstraint(columnNames = {"postId", "userIdentifier"})
})
@Data
public class PostLike {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 文章
     */
    private String postId;

    /**
     * 用户标识
     */
    private String userIdentifier;

    /**
     * 点赞时间
     */
    private LocalDateTime date;


    @PrePersist
    protected void onCreate() {
        date = LocalDateTime.now();
    }
}
