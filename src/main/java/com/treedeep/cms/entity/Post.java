package com.treedeep.cms.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Copyright © XXX 版权所有
 * <p>
 * 文章
 * </p>
 *
 * @author Rubin
 * @since 2025/11/5 02:38
 */
@Entity
@Data
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 封面图片
     */
    private String image;

    /**
     * 标题
     */
    private String title;

    /**
     * 摘要
     */
    @Transient
    private String summary;

    /**
     * 内容
     */
    @Lob
    @Column(columnDefinition = "TEXT")
    private String content;

    /**
     * 作者
     */
    private String author;

    /**
     * 状态：1草稿、2发布、3私密
     */
    private String status;

    /**
     * 是否置顶
     */
    private Boolean top;

    /**
     * 阅读次数
     */
    private Integer views;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToMany
    @JoinTable(name = "post_tags",
            joinColumns = @JoinColumn(name = "post_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private List<Tag> tags;


    private LocalDateTime date;

    @PrePersist
    protected void onCreate() {
        date = LocalDateTime.now();
    }
}
