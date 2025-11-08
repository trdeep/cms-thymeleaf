package com.treedeep.cms.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Data;

/**
 * Copyright © 深圳市树深计算机系统有限公司 版权所有
 * <p>
 * 文章分类
 * </p>
 *
 * @author 周广明
 * @since 2025/11/5 02:44
 */
@Entity
@Data
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 分类key
     */
    private String key;

    /**
     * 分类名称
     */
    private String name;

    /**
     * 类型（站点、博客）
     */
    private String cType;
}
