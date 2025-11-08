package com.treedeep.cms.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Copyright © 深圳市树深计算机系统有限公司 版权所有
 * <p>
 * 留言
 * </p>
 *
 * @author 周广明
 * @since 2025/11/5 11:27
 */
@Entity
@Data
public class LeaveWord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 留言类型：1客户留言、2新闻订阅
     */
    private String lwType;

    /**
     * 姓名
     */
    private String name;

    /**
     * 公司名称
     */
    private String companyName;

    /**
     * 联系电话
     */
    private String phone;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 服务类型
     */
    private String serviceType;

    /**
     * 留言内容
     */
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
