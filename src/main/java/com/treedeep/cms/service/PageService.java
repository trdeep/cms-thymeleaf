package com.treedeep.cms.service;

import org.springframework.ui.Model;

import java.util.*;

/**
 * 页面数据服务接口
 */
public interface PageService {

    /**
     * 获取站点数据
     *
     * @return 站点数据Map
     */
    Map<String, Object> getSiteData();

    /**
     * 检查页面是否有效
     *
     * @param pageName 页面名称
     * @return 是否是有效页面
     */
    boolean isValidPage(String pageName);

    /**
     * 加载页面数据
     *
     * @param pageName 页面名称
     * @return 页面数据Map
     */
    Map<String, Object> loadPageData(String pageName);

    /**
     * 清除所有缓存数据
     */
    void clearAllCaches();

    /**
     * 查找案例详情和相关案例
     *
     * @param caseId    案例ID
     * @param casesData 所有案例数据
     * @return 包含案例详情和相关案例的Map
     */
    Map<String, Object> findCaseDetails(String caseId, Map<String, Object> casesData);

    /**
     * 查找新闻详情和相关新闻
     *
     * @param newsId   新闻ID
     * @param newsData 所有新闻数据
     * @return 包含新闻详情和相关新闻的Map
     */
    Map<String, Object> findNewsDetails(String newsId, Map<String, Object> newsData);

    /**
     * 生成结构化数据
     *
     * @param model    模型对象
     * @param pageKey  页面类型
     * @param pagePath 页面路径
     */
    void generateStructuredData(Model model, String pageKey, String pagePath);

    /**
     * 加载博客文章数据
     *
     * @param postId 文章ID
     * @return 博客文章数据Map
     */
    Map<String, Object> loadBlogPostData(String postId);

    /**
     * 获取相关博客文章
     *
     * @param currentPost 当前文章数据
     * @param allPosts    所有文章数据列表
     * @param count       需要获取的相关文章数量
     * @return 相关文章列表
     */
    List<Map<String, Object>> findRelatedBlogPosts(Map<String, Object> currentPost, List<Map<String, Object>> allPosts, int count);
}