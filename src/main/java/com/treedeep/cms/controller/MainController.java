package com.treedeep.cms.controller;

import com.treedeep.cms.entity.Comment;
import com.treedeep.cms.service.CommentService;
import com.treedeep.cms.service.PageService;
import com.treedeep.cms.service.PostLikeService;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.io.InputStream;
import java.util.ArrayList;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

/**
 * 主控制器，负责处理页面请求
 *
 * <p>该控制器通过PageService加载数据，为各种页面提供数据支持，
 * 包括首页、常规页面、案例页面和新闻页面等。</p>
 */
@Controller
@AllArgsConstructor
public class MainController {
    private final Logger logger = LoggerFactory.getLogger(MainController.class);

    private final PageService pageService;
    private final CommentService commentService;
    private final PostLikeService postLikeService;
    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;


    /**
     * 处理首页请求
     *
     * <p>加载首页数据，设置结构化数据，并返回首页模板</p>
     *
     * @param model Spring MVC模型对象，用于传递数据到视图
     * @return 首页模板路径
     */
    @GetMapping("/")
    public String index(Model model) {
        model.addAllAttributes(pageService.getSiteData());
        model.addAllAttributes(pageService.loadPageData("index"));
        model.addAttribute("pagePath", "/");
        pageService.generateStructuredData(model, "index", "/");
        return "pages/index";
    }

    /**
     * 处理动态页面请求
     *
     * <p>根据URL中的页面名称加载相应的页面数据</p>
     *
     * @param pageName 页面名称，从URL路径中获取
     * @param model    Spring MVC模型对象
     * @return 对应页面的模板路径
     * @throws ResponseStatusException 当请求的页面不存在时抛出404错误
     */
    @GetMapping("/{pageName}")
    public String page(@PathVariable String pageName, Model model) {
        // 检查是否是有效页面
        if (!pageService.isValidPage(pageName)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Page not found: " + pageName);
        }

        model.addAllAttributes(pageService.getSiteData());
        model.addAllAttributes(pageService.loadPageData(pageName));
        model.addAttribute("pagePath", "/" + pageName);
        pageService.generateStructuredData(model, pageName, "/" + pageName);
        return "pages/" + pageName;
    }

    /**
     * 处理案例列表页面请求
     *
     * <p>加载案例列表数据，并返回案例列表页面</p>
     *
     * @param model Spring MVC模型对象
     * @return 案例列表页面模板路径
     */
    @GetMapping("/cases")
    public String cases(Model model) {
        model.addAllAttributes(pageService.getSiteData());
        model.addAllAttributes(pageService.loadPageData("cases"));
        model.addAttribute("pagePath", "/cases");
        pageService.generateStructuredData(model, "cases", "/cases");
        return "pages/cases";
    }

    /**
     * 处理案例详情页面请求
     *
     * <p>根据案例ID加载特定案例的详细信息，同时加载相关案例</p>
     *
     * @param caseId 案例ID，从URL路径中获取
     * @param model  Spring MVC模型对象
     * @return 案例详情页面模板路径
     * @throws ResponseStatusException 当请求的案例不存在时抛出404错误
     */
    @GetMapping("/case/{caseId}")
    public String caseDetail(@PathVariable String caseId, Model model) {
        // 加载cases页面数据
        Map<String, Object> casesData = pageService.loadPageData("cases");
        model.addAllAttributes(pageService.getSiteData());
        model.addAllAttributes(casesData);
        model.addAttribute("pagePath", "/case/" + caseId);

        // 查找案例详情和相关案例
        Map<String, Object> caseDetails = pageService.findCaseDetails(caseId, casesData);
        model.addAttribute("caseDetail", caseDetails.get("caseDetail"));
        model.addAttribute("relatedCases", caseDetails.get("relatedCases"));

        pageService.generateStructuredData(model, "case-detail", "/case/" + caseId);

        return "pages/case-detail";
    }

    /**
     * 处理新闻详情页面请求
     *
     * <p>根据新闻ID加载特定新闻的详细信息，同时加载相关新闻和生成专门的结构化数据</p>
     *
     * @param newsId 新闻ID，从URL路径中获取
     * @param model  Spring MVC模型对象
     * @return 新闻详情页面模板路径
     * @throws ResponseStatusException 当请求的新闻不存在时抛出404错误
     */
    @GetMapping("/news/{newsId}")
    public String newsDetail(@PathVariable String newsId, Model model) {
        // 加载news页面数据
        Map<String, Object> newsData = pageService.loadPageData("news");
        model.addAllAttributes(pageService.getSiteData());
        model.addAllAttributes(newsData);
        model.addAttribute("pagePath", "/news/" + newsId);

        // 查找新闻详情和相关新闻
        Map<String, Object> newsDetails = pageService.findNewsDetails(newsId, newsData);
        model.addAttribute("news", newsDetails.get("news"));
        model.addAttribute("relatedNews", newsDetails.get("relatedNews"));

        pageService.generateStructuredData(model, "news-detail", "/news/" + newsId);
        return "pages/news-detail";
    }

    /**
     * 处理博客列表页面请求
     *
     * <p>加载博客列表数据，处理分页，并返回博客列表页面</p>
     *
     * @param model      Spring MVC模型对象
     * @param pageNumber 请求的页码 (可选, 默认为0)
     * @return 博客列表页面模板路径
     */
    @GetMapping("/blog")
    public String blogIndex(Model model, @RequestParam(value = "page", defaultValue = "0") int pageNumber) {
        model.addAllAttributes(pageService.getSiteData());
        Map<String, Object> blogPageData = pageService.loadPageData("blog");
        model.addAllAttributes(blogPageData); // Contains sidebar, etc.
        model.addAttribute("pagePath", "/blog");

        // 获取 'page' 节点下的数据，包含 postsPerPage 和 blogPosts
        Map<String, Object> pageContent = (Map<String, Object>) blogPageData.get("page");
        List<Map<String, Object>> allPosts = (List<Map<String, Object>>) pageContent.getOrDefault("blogPosts", Collections.emptyList());
        int postsPerPage = (int) pageContent.getOrDefault("postsPerPage", 5); // Default to 5 if not specified

        // 为每篇文章添加评论数和点赞数
        for (Map<String, Object> post : allPosts) {
            String postId = (String) post.get("id");
            if (postId != null) {
                // 添加评论数
                List<Comment> comments = commentService.findCommentsByPostId(postId);
                post.put("commentCount", comments.size());

                // 添加点赞数
                long likeCount = postLikeService.countLikesByPostId(postId);
                post.put("likeCount", likeCount);
            }
        }

        // 手动分页
        Pageable pageable = PageRequest.of(pageNumber, postsPerPage);
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), allPosts.size());

        List<Map<String, Object>> pagedPosts = Collections.emptyList();
        if (start <= end) {
            pagedPosts = allPosts.subList(start, end);
        }

        Page<Map<String, Object>> postPage = new PageImpl<>(pagedPosts, pageable, allPosts.size());

        // 将分页后的文章列表和分页信息添加到模型
        model.addAttribute("blogPosts", postPage.getContent());
        model.addAttribute("totalPages", postPage.getTotalPages());
        model.addAttribute("currentPage", pageNumber);
        model.addAttribute("pageInfo", postPage); // Add full Page object for more pagination controls if needed

        pageService.generateStructuredData(model, "blog", "/blog");
        return "pages/blog";
    }

    /**
     * 处理博客文章详情页面请求
     *
     * <p>根据文章ID加载特定文章的详细信息，同时加载相关文章</p>
     *
     * @param postId 文章ID，从URL路径中获取
     * @param model  Spring MVC模型对象
     * @return 博客文章详情页面模板路径
     * @throws ResponseStatusException 当请求的文章不存在时抛出404错误
     */
    @GetMapping("/blog/{postId}")
    public String blogPost(@PathVariable String postId, Model model, HttpServletRequest request) {
        logger.info("处理博客文章请求：{}", postId);

        // 先清除缓存，确保获取最新数据
        pageService.clearAllCaches();

        model.addAllAttributes(pageService.getSiteData());
        model.addAllAttributes(pageService.loadPageData("blog"));
        model.addAttribute("pagePath", "/blog/" + postId);

        // 加载文章数据（将使用我们修改过的直接从JSON读取的方法）
        Map<String, Object> postData = pageService.loadBlogPostData(postId);
        logger.info("加载博客文章数据成功：{}", postData.get("title"));

        // 获取评论数据
        List<Comment> comments = commentService.findCommentsByPostId(postId);
        model.addAttribute("comments", comments);
        postData.put("commentCount", comments.size());
        logger.info("评论数据加载成功，共{}条评论", comments.size());

        // 获取点赞数据
        long likeCount = postLikeService.countLikesByPostId(postId);
        postData.put("likeCount", likeCount);
        logger.info("点赞数据加载成功，共{}个点赞", likeCount);

        // 检查当前用户是否已点赞
        boolean userLiked = false; // Default to false
        HttpSession session = request.getSession(false);
        if (session != null) {
            String userIdentifier = session.getId();
            userLiked = postLikeService.hasUserLiked(postId, userIdentifier);
            logger.info("用户 {} 是否点赞: {}", userIdentifier, userLiked);
        }
        // Always set userLiked property to ensure it exists for Thymeleaf
        postData.put("userLiked", userLiked);

        model.addAttribute("post", postData);
        logger.info("博客文章数据设置到模型中");

        // 获取相关文章 - 使用直接从JSON加载的方式，跳过缓存
        Map<String, Object> blogPageData;
        List<Map<String, Object>> allPosts = new ArrayList<>();
        try {
            String resourcePath = "classpath:templates/data/pages/blog.json";
            Resource pageResource = resourceLoader.getResource(resourcePath);
            if (pageResource.exists()) {
                try (InputStream pageJsonStream = pageResource.getInputStream()) {
                    JsonNode pageJson = objectMapper.readTree(pageJsonStream);
                    Map<String, Object> pageMap = objectMapper.convertValue(pageJson, Map.class);

                    if (pageMap.containsKey("blogPosts")) {
                        Object postsObj = pageMap.get("blogPosts");
                        if (postsObj instanceof List) {
                            allPosts = (List<Map<String, Object>>) postsObj;
                            logger.info("直接从JSON读取到{}篇博客文章", allPosts.size());
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.error("直接加载博客文章失败", e);
            // 发生异常时，使用常规方式加载
            Map<String, Object> blogPageDataForRelated = pageService.loadPageData("blog");
            Map<String, Object> pageContent = (Map<String, Object>) blogPageDataForRelated.get("page");
            allPosts = (List<Map<String, Object>>) pageContent.getOrDefault("blogPosts", List.of());
        }

        logger.info("找到{}篇博客文章用于匹配相关文章", allPosts.size());

        // 打印当前文章的标签和分类，用于调试
        List<String> currentTags = (List<String>) postData.getOrDefault("tags", Collections.emptyList());
        Map<String, Object> currentCategory = (Map<String, Object>) postData.get("category");
        String currentCategoryKey = currentCategory != null ? (String) currentCategory.get("key") : null;
        logger.info("当前文章标签: {}, 分类键: {}, 分类名称: {}",
                    currentTags,
                    currentCategoryKey,
                    currentCategory != null ? currentCategory.get("name") : "无");

        // 检查其他文章是否有相关性
        for (Map<String, Object> post : allPosts) {
            if (post.get("id").equals(postData.get("id"))) {
                continue; // 跳过当前文章
            }

            List<String> tags = (List<String>) post.getOrDefault("tags", Collections.emptyList());
            Map<String, Object> category = (Map<String, Object>) post.get("category");
            String categoryKey = category != null ? (String) category.get("key") : null;

            boolean hasTagMatch = false;
            for (String tag : tags) {
                if (currentTags.contains(tag)) {
                    hasTagMatch = true;
                    break;
                }
            }

            boolean hasCategoryMatch = categoryKey != null && categoryKey.equals(currentCategoryKey);

            logger.info("文章 [{}] - 标签匹配: {}, 分类匹配: {}, 标签: {}, 分类: {}",
                       post.get("title"),
                       hasTagMatch,
                       hasCategoryMatch,
                       tags,
                       categoryKey);
        }

        // 最多推荐几篇相关文章
        List<Map<String, Object>> relatedPosts = pageService.findRelatedBlogPosts(postData, allPosts, 5);
        logger.info("找到{}篇相关文章", relatedPosts.size());
        if (!relatedPosts.isEmpty()) {
            StringBuilder sb = new StringBuilder("相关文章标题: ");
            for (Map<String, Object> related : relatedPosts) {
                sb.append("[").append(related.get("title")).append("] ");
            }
            logger.info(sb.toString());
        } else {
            logger.warn("没有找到相关文章！检查标签和分类匹配逻辑。");
        }

        model.addAttribute("relatedPosts", relatedPosts);
        logger.info("相关文章数据设置到模型中，数量: {}", relatedPosts.size());

        pageService.generateStructuredData(model, "blog-post", "/blog/" + postId);
        logger.info("结构化数据生成完成");

        return "pages/blog-post";
    }

    /**
     * 处理博客文章评论提交
     *
     * @param postId 文章ID
     * @param name 评论者昵称
     * @param email 评论者邮箱 (可选)
     * @param content 评论内容
     * @param redirectAttributes 用于添加重定向后的flash消息
     * @return 重定向到博客文章详情页
     */
    @PostMapping("/blog/{postId}/comments")
    public String addComment(@PathVariable String postId,
                             @RequestParam String name,
                             @RequestParam(required = false) String email,
                             @RequestParam String content,
                             RedirectAttributes redirectAttributes) {

        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setName(name);
        comment.setEmail(email); // Can be null
        comment.setContent(content);
        // Date will be set automatically by @PrePersist in the entity

        try {
            commentService.saveComment(comment);
            // Add success message to be displayed after redirect
            redirectAttributes.addFlashAttribute("commentSuccess", "评论提交成功！");
        } catch (Exception e) {
            logger.error("Error saving comment for post {}: {}", postId, e.getMessage());
            // Add error message to be displayed after redirect
            redirectAttributes.addFlashAttribute("commentError", "评论提交失败，请稍后重试。");
            // Optionally add submitted data back to flash attributes to repopulate form
            redirectAttributes.addFlashAttribute("submittedName", name);
            redirectAttributes.addFlashAttribute("submittedEmail", email);
            redirectAttributes.addFlashAttribute("submittedContent", content);
        }

        // Redirect back to the blog post page
        return "redirect:/blog/" + postId;
    }
}




