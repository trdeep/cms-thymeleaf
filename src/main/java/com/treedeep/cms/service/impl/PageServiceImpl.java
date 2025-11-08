package com.treedeep.cms.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.treedeep.cms.service.PageService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.util.StopWatch;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 页面数据服务实现类
 */
@Service
public class PageServiceImpl implements PageService {

    private static final Logger logger = LoggerFactory.getLogger(PageServiceImpl.class);
    private static final String SCHEMA_ORG_CONTEXT = "https://schema.org";

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;

    private Map<String, Object> siteData;
    private final Map<String, Map<String, Object>> pageDataCache = new ConcurrentHashMap<>();
    private final Map<String, String> structuredDataCache = new ConcurrentHashMap<>();

    // 有效页面集合，避免处理静态资源请求
    private final Set<String> validPages = new HashSet<>(Arrays.asList(
            "index", "about", "services", "solutions", "cases", "news", "contact", "download", "blog","blog-post"
    ));

    @Autowired
    public PageServiceImpl(ResourceLoader resourceLoader, ObjectMapper objectMapper) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        StopWatch watch = new StopWatch();
        watch.start("loadSiteData");
        loadSiteData();
        watch.stop();
        logger.info("Site data loaded in {} ms", watch.getTotalTimeMillis());
    }

    /**
     * 加载站点数据
     */
    private void loadSiteData() {
        try {
            Resource siteResource = resourceLoader.getResource("classpath:templates/data/site.json");
            if (!siteResource.exists()) {
                throw new RuntimeException("Site data file not found");
            }

            try (InputStream siteJsonStream = siteResource.getInputStream()) {
                JsonNode siteJson = objectMapper.readTree(siteJsonStream);
                // Convert JsonNode to Map for better Thymeleaf compatibility
                Map<String, Object> siteMap = objectMapper.convertValue(siteJson, Map.class);
                this.siteData = Map.of("site", siteMap);

                // 预生成组织结构化数据
                createOrganizationStructuredData((Map<String, Object>) siteMap);
            }
        } catch (IOException e) {
            logger.error("Failed to load site data", e);
            throw new RuntimeException("Failed to load site data", e);
        }
    }

    @Override
    @Cacheable(value = "siteData")
    public Map<String, Object> getSiteData() {
        return siteData;
    }

    @Override
    public boolean isValidPage(String pageName) {
        return validPages.contains(pageName);
    }

    @Override
    @Cacheable(value = "pageData", key = "#pageName")
    public Map<String, Object> loadPageData(String pageName) {
        // 检查是否是有效页面
        if (!validPages.contains(pageName)) {
            logger.warn("Invalid page requested: {}", pageName);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Page not found: " + pageName);
        }

        // 首先检查缓存
        if (pageDataCache.containsKey(pageName)) {
            logger.debug("Page data loaded from cache: {}", pageName);
            return pageDataCache.get(pageName);
        }

        StopWatch watch = new StopWatch();
        watch.start("loadPageData");
        
        logger.info("开始加载页面数据: {}", pageName);

        try {
            String resourcePath = "classpath:templates/data/pages/" + pageName + ".json";
            logger.info("尝试加载资源: {}", resourcePath);
            
            Resource pageResource = resourceLoader.getResource(resourcePath);

            // 检查资源是否存在
            if (!pageResource.exists()) {
                logger.warn("页面数据文件不存在: {}", pageName);
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Page data not found: " + pageName);
            }
            
            logger.info("资源存在，正在读取JSON数据");

            try (InputStream pageJsonStream = pageResource.getInputStream()) {
                JsonNode pageJson = objectMapper.readTree(pageJsonStream);
                
                logger.info("JSON解析成功，路径: {}", resourcePath);

                // Convert JsonNode to Map for better Thymeleaf compatibility
                Map<String, Object> pageMap = objectMapper.convertValue(pageJson, Map.class);
                // Add the page key for easier menu highlighting
                pageMap.put("key", pageName);
                
                if ("blog".equals(pageName)) {
                    // 如果是博客页面，特别记录博客文章数量
                    Object blogPostsObj = pageMap.get("blogPosts");
                    if (blogPostsObj instanceof List) {
                        List<?> blogPosts = (List<?>) blogPostsObj;
                        logger.info("加载了{}篇博客文章", blogPosts.size());
                        
                        // 检查每篇博客文章结构
                        for (int i = 0; i < blogPosts.size(); i++) {
                            Object postObj = blogPosts.get(i);
                            if (postObj instanceof Map) {
                                Map<String, Object> post = (Map<String, Object>) postObj;
                                logger.debug("博客文章 #{}: id={}, title={}, category={}, tags={}",
                                        i + 1,
                                        post.getOrDefault("id", "未知ID"),
                                        post.getOrDefault("title", "未知标题"),
                                        post.containsKey("category") ? post.get("category") : "无分类",
                                        post.containsKey("tags") ? post.get("tags") : "无标签");
                            } else {
                                logger.warn("博客文章 #{} 结构异常: {}", i + 1, postObj);
                            }
                        }
                    } else {
                        logger.warn("博客文章列表不是List类型: {}", blogPostsObj);
                    }
                }

                Map<String, Object> modelData = new HashMap<>();
                modelData.put("page", pageMap);

                // 添加预加载提示以优化性能
                if (pageMap.containsKey("preload")) {
                    modelData.put("preload", pageMap.get("preload"));
                }

                pageDataCache.put(pageName, modelData);

                watch.stop();
                logger.debug("页面数据加载完成，耗时: {} ms, 页面: {}", watch.getTotalTimeMillis(), pageName);

                return modelData;
            }
        } catch (IOException e) {
            logger.error("加载页面数据失败: {}", pageName, e);
            throw new RuntimeException("Failed to load page data for " + pageName, e);
        }
    }

    @Override
    public Map<String, Object> findCaseDetails(String caseId, Map<String, Object> casesData) {
        // 从案例列表中查找指定ID的案例
        Map<String, Object> caseItems = (Map<String, Object>) casesData.get("page");
        List<Map<String, Object>> items = (List<Map<String, Object>>) caseItems.get("caseItems");

        Map<String, Object> caseDetail = null;
        String caseCategory = null;

        // 查找匹配的案例
        for (Map<String, Object> caseItem : items) {
            if (caseId.equals(caseItem.get("id"))) {
                caseDetail = caseItem;
                caseCategory = (String) caseItem.get("category");
                break;
            }
        }

        // 如果找不到指定ID的案例，返回404
        if (caseDetail == null) {
            logger.warn("Case not found: {}", caseId);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Case not found: " + caseId);
        }

        // 查找相关案例（同类别，但不包括当前案例）
        List<Map<String, Object>> relatedCases = new ArrayList<>();
        for (Map<String, Object> caseItem : items) {
            if (!caseId.equals(caseItem.get("id")) && caseCategory.equals(caseItem.get("category"))) {
                relatedCases.add(caseItem);
                // 最多展示3个相关案例
                if (relatedCases.size() >= 3) {
                    break;
                }
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("caseDetail", caseDetail);
        result.put("relatedCases", relatedCases);

        return result;
    }

    @Override
    public Map<String, Object> findNewsDetails(String newsId, Map<String, Object> newsData) {
        // 从新闻列表中查找指定ID的新闻
        Map<String, Object> newsPage = (Map<String, Object>) newsData.get("page");
        List<Map<String, Object>> newsList = (List<Map<String, Object>>) newsPage.get("newsList");

        Map<String, Object> newsDetail = null;
        String newsCategory = null;

        // 查找匹配的新闻
        for (Map<String, Object> news : newsList) {
            if (newsId.equals(news.get("id"))) {
                newsDetail = news;
                newsCategory = (String) news.get("category");
                break;
            }
        }

        // 如果找不到指定ID的新闻，返回404
        if (newsDetail == null) {
            logger.warn("News not found: {}", newsId);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "News not found: " + newsId);
        }

        // 查找相关新闻（同类别，但不包括当前新闻）
        List<Map<String, Object>> relatedNews = new ArrayList<>();
        for (Map<String, Object> news : newsList) {
            if (!newsId.equals(news.get("id")) && newsCategory.equals(news.get("category"))) {
                relatedNews.add(news);
                // 最多展示4个相关新闻
                if (relatedNews.size() >= 4) {
                    break;
                }
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("news", newsDetail);
        result.put("relatedNews", relatedNews);

        return result;
    }

    @Override
    public void generateStructuredData(Model model, String pageKey, String pagePath) {
        StopWatch watch = new StopWatch();
        watch.start("generateStructuredData");

        // 检查缓存
        String cacheKey = pageKey + ":" + pagePath;
        if (structuredDataCache.containsKey(cacheKey)) {
            model.addAttribute("structuredData", structuredDataCache.get(cacheKey));
            watch.stop();
            logger.debug("Structured data loaded from cache in {} ms: {}", watch.getTotalTimeMillis(), cacheKey);
            return;
        }

        // 获取基础数据
        Map<String, Object> site = (Map<String, Object>) model.asMap().get("site");
        Map<String, Object> page = (Map<String, Object>) model.asMap().get("page");

        if (site == null || page == null) {
            logger.warn("Cannot generate structured data: site or page data is missing");
            return;
        }

        // 检查页面是否已有自定义结构化数据
        if (page.containsKey("structuredData")) {
            String structuredData = (String) page.get("structuredData");
            model.addAttribute("structuredData", structuredData);
            structuredDataCache.put(cacheKey, structuredData);
            watch.stop();
            return;
        }

        // 创建组织结构化数据
        Map<String, Object> orgData = createOrganizationStructuredData(site);

        // 创建页面特定结构化数据
        Map<String, Object> pageData = createPageStructuredData(model, site, page, pageKey, pagePath);

        // 合并结构化数据
        String combinedData = combineAndSetStructuredData(model, pageData, orgData);

        // 添加到缓存
        if (combinedData != null) {
            structuredDataCache.put(cacheKey, combinedData);
        }

        watch.stop();
        logger.debug("Structured data generated in {} ms: {}", watch.getTotalTimeMillis(), cacheKey);
    }

    /**
     * 创建组织结构化数据
     *
     * @param site 站点数据
     * @return 组织结构化数据
     */
    private Map<String, Object> createOrganizationStructuredData(Map<String, Object> site) {
        Map<String, Object> orgData = new HashMap<>();
        orgData.put("@context", SCHEMA_ORG_CONTEXT);
        orgData.put("@type", "Organization");
        orgData.put("name", site.get("name"));

        if (site.containsKey("shortName")) {
            orgData.put("alternateName", site.get("shortName"));
        }

        orgData.put("url", site.get("baseUrl"));

        // 添加logo
        if (site.containsKey("logo")) {
            String logoUrl = buildUrl(site.get("baseUrl"), site.get("logo"));
            orgData.put("logo", logoUrl);

            // 为了更好的SEO，添加ImageObject类型的logo
            Map<String, Object> imageObject = new HashMap<>();
            imageObject.put("@type", "ImageObject");
            imageObject.put("url", logoUrl);
            orgData.put("image", imageObject);
        }

        // 联系点信息
        Map<String, Object> contact = (Map<String, Object>) site.get("contact");
        if (contact != null) {
            // 添加联系点
            Map<String, Object> contactPoint = new HashMap<>();
            contactPoint.put("@type", "ContactPoint");

            if (contact.containsKey("phone")) {
                contactPoint.put("telephone", contact.get("phone"));
            }

            contactPoint.put("contactType", "customer service");
            contactPoint.put("availableLanguage", Arrays.asList("Chinese"));
            orgData.put("contactPoint", contactPoint);

            // 添加电话
            if (contact.containsKey("phone")) {
                orgData.put("telephone", contact.get("phone"));
            }

            // 添加电子邮件
            if (contact.containsKey("email")) {
                orgData.put("email", contact.get("email"));
            }

            // 地址信息
            Map<String, Object> address = (Map<String, Object>) contact.get("address");
            if (address != null) {
                Map<String, Object> postalAddress = new HashMap<>();
                postalAddress.put("@type", "PostalAddress");

                if (address.containsKey("street")) {
                    postalAddress.put("streetAddress", address.get("street"));
                }

                if (address.containsKey("city")) {
                    postalAddress.put("addressLocality", address.get("city"));
                }

                if (address.containsKey("region")) {
                    postalAddress.put("addressRegion", address.get("region"));
                }

                if (address.containsKey("postalCode")) {
                    postalAddress.put("postalCode", address.get("postalCode"));
                }

                if (address.containsKey("country")) {
                    postalAddress.put("addressCountry", address.get("country"));
                }

                orgData.put("address", postalAddress);
            }
        }

        // 社交链接
        if (site.containsKey("socialLinks")) {
            orgData.put("sameAs", site.get("socialLinks"));
        }

        // 添加创立日期
        if (site.containsKey("foundingDate")) {
            orgData.put("foundingDate", site.get("foundingDate"));
        }

        // 添加企业描述
        if (site.containsKey("description")) {
            orgData.put("description", site.get("description"));
        }

        // 添加行业信息
        if (site.containsKey("industry")) {
            orgData.put("industry", site.get("industry"));
        }

        return orgData;
    }

    /**
     * 合并结构化数据并添加到模型
     *
     * @param model    模型对象
     * @param pageData 页面结构化数据
     * @param orgData  组织结构化数据
     * @return 合并后的JSON字符串
     */
    private String combineAndSetStructuredData(Model model, Map<String, Object> pageData, Map<String, Object> orgData) {
        try {
            String pageDataJson = objectMapper.writeValueAsString(pageData);
            String orgDataJson = objectMapper.writeValueAsString(orgData);
            String combinedJson = "[" + pageDataJson + "," + orgDataJson + "]";
            model.addAttribute("structuredData", combinedJson);
            return combinedJson;
        } catch (JsonProcessingException e) {
            logger.error("Failed to generate combined structured data", e);
            return null;
        }
    }

    /**
     * 根据页面类型创建页面特定结构化数据
     *
     * @param model    模型对象
     * @param site     站点数据
     * @param page     页面数据
     * @param pageKey  页面键名
     * @param pagePath 页面路径
     * @return 页面结构化数据
     */
    private Map<String, Object> createPageStructuredData(Model model, Map<String, Object> site, Map<String, Object> page,
                                                         String pageKey, String pagePath) {
        // 处理特殊页面类型
        if ("news-detail".equals(pageKey)) {
            return createNewsDetailStructuredData(model, site);
        } else if ("case-detail".equals(pageKey)) {
            return createCaseDetailStructuredData(model, site, pagePath);
        } else if ("blog-post".equals(pageKey)) {
            return createBlogPostStructuredData(model, site, pagePath);
        }

        // 其他页面类型处理
        String schemaType = getSchemaTypeByPageKey(pageKey);
        Map<String, Object> structuredData = new HashMap<>();
        structuredData.put("@context", SCHEMA_ORG_CONTEXT);
        structuredData.put("@type", schemaType);

        // 基本属性
        if (page.containsKey("title")) {
            structuredData.put("name", page.get("title"));
            // 为了更好的SEO，也添加headline属性
            structuredData.put("headline", page.get("title"));
        }

        if (page.containsKey("description")) {
            structuredData.put("description", page.get("description"));
        }

        String fullUrl = site.get("baseUrl") + pagePath;
        structuredData.put("url", fullUrl);

        // 添加面包屑导航
        addBreadcrumbStructuredData(structuredData, site, page, pagePath);

        // 主要图片
        if (page.containsKey("mainImage")) {
            String imageUrl = site.get("baseUrl") + "" + page.get("mainImage");

            // 使用ImageObject类型的图片数据
            Map<String, Object> imageObject = new HashMap<>();
            imageObject.put("@type", "ImageObject");
            imageObject.put("url", imageUrl);

            if (page.containsKey("title")) {
                imageObject.put("caption", page.get("title"));
            }

            structuredData.put("image", imageObject);
        }

        // 首页特别处理，添加搜索功能
        if ("index".equals(pageKey)) {
            addSearchActionToWebSite(structuredData, site);
        }

        // 服务页面特别处理
        if ("services".equals(pageKey) && page.containsKey("services")) {
            addServicesData(structuredData, page, site);
        }

        // 新闻列表页面特别处理
        if ("news".equals(pageKey) && page.containsKey("newsList")) {
            addNewsListData(structuredData, page, site, pagePath);
        } else if ("blog".equals(pageKey) && page.containsKey("blogPosts")) {
            addBlogListData(structuredData, page, site, pagePath);
        }

        // 案例列表页面特别处理
        if ("cases".equals(pageKey) && page.containsKey("caseItems")) {
            addCaseListData(structuredData, page, site, pagePath);
        }

        return structuredData;
    }

    /**
     * 获取页面对应的Schema.org类型
     *
     * @param pageKey 页面键名
     * @return Schema.org类型
     */
    private String getSchemaTypeByPageKey(String pageKey) {
        return switch (pageKey) {
            case "index" -> "WebSite";
            case "news" -> "Blog";
            case "services" -> "Service";
            case "cases" -> "CollectionPage";
            case "download" -> "DownloadAction";
            case "contact" -> "ContactPage";
            case "about" -> "AboutPage";
            default -> "WebPage";
        };
    }

    /**
     * 为网站添加搜索功能结构化数据
     *
     * @param structuredData 结构化数据
     * @param site           站点数据
     */
    private void addSearchActionToWebSite(Map<String, Object> structuredData, Map<String, Object> site) {
        Map<String, Object> potentialAction = new HashMap<>();
        potentialAction.put("@type", "SearchAction");

        Map<String, Object> target = new HashMap<>();
        target.put("@type", "EntryPoint");
        target.put("urlTemplate", site.get("baseUrl") + "/search?q={search_term_string}");

        potentialAction.put("target", target);
        potentialAction.put("query-input", "required name=search_term_string");

        structuredData.put("potentialAction", potentialAction);
    }

    /**
     * 创建新闻详情页结构化数据
     *
     * @param model 模型对象
     * @param site  站点数据
     * @return 新闻详情结构化数据
     */
    private Map<String, Object> createNewsDetailStructuredData(Model model, Map<String, Object> site) {
        Map<String, Object> newsDetail = (Map<String, Object>) model.asMap().get("news");
        if (newsDetail == null) {
            return createDefaultStructuredData(site);
        }

        Map<String, Object> structuredData = new HashMap<>();
        structuredData.put("@context", SCHEMA_ORG_CONTEXT);
        structuredData.put("@type", "NewsArticle");
        structuredData.put("headline", newsDetail.get("title"));
        structuredData.put("description", newsDetail.get("summary"));

        // 添加发布日期
        if (newsDetail.containsKey("date")) {
            structuredData.put("datePublished", newsDetail.get("date"));
            // 为了更好的SEO，也添加最后修改日期
            structuredData.put("dateModified", newsDetail.get("date"));
        }

        // 添加图像
        if (newsDetail.containsKey("image")) {
            String imageUrl = site.get("baseUrl") + "" + newsDetail.get("image");

            // 为了更好的SEO，使用ImageObject结构
            Map<String, Object> imageObject = new HashMap<>();
            imageObject.put("@type", "ImageObject");
            imageObject.put("url", imageUrl);

            if (newsDetail.containsKey("title")) {
                imageObject.put("caption", newsDetail.get("title"));
            }

            structuredData.put("image", imageObject);
        }

        // 添加出版商信息
        Map<String, Object> publisher = new HashMap<>();
        publisher.put("@type", "Organization");
        publisher.put("name", site.get("name"));
        publisher.put("logo", site.get("baseUrl") + "" + site.get("logo"));
        structuredData.put("publisher", publisher);

        // 添加主题和关键字
        if (newsDetail.containsKey("category")) {
            structuredData.put("articleSection", newsDetail.get("category"));
        }

        if (newsDetail.containsKey("keywords")) {
            structuredData.put("keywords", newsDetail.get("keywords"));
        }

        // 添加作者信息（如果有）
        if (newsDetail.containsKey("author")) {
            Map<String, Object> author = new HashMap<>();
            author.put("@type", "Person");
            author.put("name", newsDetail.get("author"));
            structuredData.put("author", author);
        }

        return structuredData;
    }

    /**
     * 创建案例详情页结构化数据
     *
     * @param model    模型对象
     * @param site     站点数据
     * @param pagePath 页面路径
     * @return 案例详情结构化数据
     */
    private Map<String, Object> createCaseDetailStructuredData(Model model, Map<String, Object> site, String pagePath) {
        Map<String, Object> caseDetail = (Map<String, Object>) model.asMap().get("caseDetail");
        if (caseDetail == null) {
            return createDefaultStructuredData(site);
        }

        Map<String, Object> structuredData = new HashMap<>();
        structuredData.put("@context", SCHEMA_ORG_CONTEXT);
        structuredData.put("@type", "Project");
        structuredData.put("name", caseDetail.get("title"));
        structuredData.put("description", caseDetail.get("overview"));
        structuredData.put("url", site.get("baseUrl") + pagePath);

        // 添加服务提供者信息
        Map<String, Object> provider = new HashMap<>();
        provider.put("@type", "Organization");
        provider.put("name", site.get("name"));
        provider.put("url", site.get("baseUrl"));
        structuredData.put("provider", provider);

        // 添加图像（详情图）
        if (caseDetail.containsKey("detailImage")) {
            String imageUrl = site.get("baseUrl") + "" + caseDetail.get("detailImage");

            // 使用ImageObject结构
            Map<String, Object> imageObject = new HashMap<>();
            imageObject.put("@type", "ImageObject");
            imageObject.put("url", imageUrl);
            imageObject.put("caption", caseDetail.get("title"));

            structuredData.put("image", imageObject);
        }

        // 添加分类信息
        if (caseDetail.containsKey("category")) {
            structuredData.put("category", caseDetail.get("category"));
        }

        // 添加客户信息（如果有）
        if (caseDetail.containsKey("client")) {
            Map<String, Object> client = new HashMap<>();
            client.put("@type", "Organization");
            client.put("name", caseDetail.get("client"));
            structuredData.put("client", client);
        }

        return structuredData;
    }

    /**
     * 创建博客文章详情页结构化数据
     *
     * @param model 模型对象
     * @param site 站点数据
     * @param pagePath 页面路径
     * @return 博客文章结构化数据
     */
    private Map<String, Object> createBlogPostStructuredData(Model model, Map<String, Object> site, String pagePath) {
        Map<String, Object> post = (Map<String, Object>) model.asMap().get("post");
        if (post == null) {
            return createDefaultStructuredData(site);
        }

        Map<String, Object> structuredData = new HashMap<>();
        structuredData.put("@context", SCHEMA_ORG_CONTEXT);
        structuredData.put("@type", "BlogPosting");
        structuredData.put("mainEntityOfPage", Map.of("@type", "WebPage", "@id", site.get("baseUrl") + pagePath));
        structuredData.put("headline", post.get("title"));
        structuredData.put("description", post.get("summary"));

        // 添加发布日期和修改日期
        if (post.containsKey("date")) {
            structuredData.put("datePublished", post.get("date"));
            structuredData.put("dateModified", post.get("date"));
        }

        // 添加图像
        if (post.containsKey("image")) {
            String imageUrl = buildUrl(site.get("baseUrl"), post.get("image"));
            Map<String, Object> imageObject = new HashMap<>();
            imageObject.put("@type", "ImageObject");
            imageObject.put("url", imageUrl);
            imageObject.put("caption", post.get("title"));
            structuredData.put("image", imageObject);
        }

        // 添加出版商信息
        Map<String, Object> publisher = new HashMap<>();
        publisher.put("@type", "Organization");
        publisher.put("name", site.get("name"));
        publisher.put("logo", Map.of("@type", "ImageObject", "url", buildUrl(site.get("baseUrl"), site.get("logo"))));
        structuredData.put("publisher", publisher);

        // 添加作者信息
        if (post.containsKey("author")) {
            Map<String, Object> author = new HashMap<>();
            author.put("@type", "Person");
            author.put("name", post.get("author"));
            structuredData.put("author", author);
        }

        // 添加分类和关键字
        if (post.containsKey("category") && ((Map)post.get("category")).containsKey("name")) {
            structuredData.put("articleSection", ((Map)post.get("category")).get("name"));
        }
        if (post.containsKey("tags")) {
            structuredData.put("keywords", String.join(", ", (List<String>)post.get("tags")));
        }

        return structuredData;
    }

    /**
     * 创建默认结构化数据
     *
     * @param site 站点数据
     * @return 默认结构化数据
     */
    private Map<String, Object> createDefaultStructuredData(Map<String, Object> site) {
        Map<String, Object> structuredData = new HashMap<>();
        structuredData.put("@context", SCHEMA_ORG_CONTEXT);
        structuredData.put("@type", "WebPage");
        structuredData.put("name", site.get("name"));
        structuredData.put("url", site.get("baseUrl"));

        if (site.containsKey("description")) {
            structuredData.put("description", site.get("description"));
        }

        return structuredData;
    }

    /**
     * 添加面包屑导航结构化数据
     */
    private void addBreadcrumbStructuredData(Map<String, Object> structuredData, Map<String, Object> site,
                                             Map<String, Object> page, String pagePath) {
        List<Map<String, Object>> breadcrumbList = new ArrayList<>();

        // 首页
        Map<String, Object> homeItem = new HashMap<>();
        homeItem.put("@type", "ListItem");
        homeItem.put("position", 1);
        homeItem.put("name", "首页");
        homeItem.put("item", site.get("baseUrl") + "/");
        breadcrumbList.add(homeItem);

        // 当前页面
        if (page.containsKey("title")) {
            Map<String, Object> currentItem = new HashMap<>();
            currentItem.put("@type", "ListItem");
            currentItem.put("position", 2);
            currentItem.put("name", page.get("title"));
            currentItem.put("item", site.get("baseUrl") + pagePath);
            breadcrumbList.add(currentItem);
        }

        // 添加面包屑到结构化数据
        Map<String, Object> breadcrumb = new HashMap<>();
        breadcrumb.put("@context", SCHEMA_ORG_CONTEXT);
        breadcrumb.put("@type", "BreadcrumbList");
        breadcrumb.put("itemListElement", breadcrumbList);

        structuredData.put("breadcrumb", breadcrumb);
    }

    /**
     * 添加服务列表结构化数据
     */
    private void addServicesData(Map<String, Object> structuredData, Map<String, Object> page, Map<String, Object> site) {
        List<Map<String, Object>> services = (List<Map<String, Object>>) page.get("services");
        List<Map<String, Object>> offers = new ArrayList<>();

        for (Map<String, Object> service : services) {
            Map<String, Object> offer = new HashMap<>();
            offer.put("@type", "Offer");
            offer.put("name", service.get("title"));

            if (service.containsKey("description")) {
                offer.put("description", service.get("description"));
            }

            if (service.containsKey("url")) {
                offer.put("url", site.get("baseUrl") + "" + service.get("url"));
            }

            offers.add(offer);
        }

        structuredData.put("hasOfferCatalog", offers);
    }

    /**
     * 添加新闻列表结构化数据
     */
    private void addNewsListData(Map<String, Object> structuredData, Map<String, Object> page,
                                 Map<String, Object> site, String pagePath) {
        List<Map<String, Object>> newsList = (List<Map<String, Object>>) page.get("newsList");
        List<Map<String, Object>> blogPosts = new ArrayList<>();

        for (Map<String, Object> news : newsList) {
            Map<String, Object> blogPost = new HashMap<>();
            blogPost.put("@type", "BlogPosting");
            blogPost.put("headline", news.get("title"));

            if (news.containsKey("summary")) {
                blogPost.put("description", news.get("summary"));
            }

            if (news.containsKey("date")) {
                blogPost.put("datePublished", news.get("date"));
            }

            if (news.containsKey("id")) {
                blogPost.put("url", site.get("baseUrl") + "/news/" + news.get("id"));
            }

            // 添加图像
            if (news.containsKey("image")) {
                String imageUrl = site.get("baseUrl") + "" + news.get("image");
                Map<String, Object> imageObject = new HashMap<>();
                imageObject.put("@type", "ImageObject");
                imageObject.put("url", imageUrl);
                blogPost.put("image", imageObject);
            }

            blogPosts.add(blogPost);
        }

        structuredData.put("blogPosts", blogPosts);
    }

    /**
     * 添加博客列表结构化数据
     *
     * @param structuredData 结构化数据Map
     * @param page           页面数据
     * @param site           站点数据
     * @param pagePath       页面路径
     */
    private void addBlogListData(Map<String, Object> structuredData, Map<String, Object> page,
                                 Map<String, Object> site, String pagePath) {
        List<Map<String, Object>> blogPosts = (List<Map<String, Object>>) page.get("blogPosts");
        List<Map<String, Object>> itemListElement = new ArrayList<>();

        for (int i = 0; i < blogPosts.size(); i++) {
            Map<String, Object> post = blogPosts.get(i);
            Map<String, Object> listItem = new HashMap<>();
            listItem.put("@type", "ListItem");
            listItem.put("position", i + 1);
            listItem.put("url", buildUrl(site.get("baseUrl"), "/blog/" + post.get("id")));
            listItem.put("name", post.get("title"));
            // Optional: Add image for richer results
            if (post.containsKey("image")) {
                 Map<String, Object> imageObject = new HashMap<>();
                 imageObject.put("@type", "ImageObject");
                 imageObject.put("url", buildUrl(site.get("baseUrl"), post.get("image")));
                 listItem.put("image", imageObject);
            }
             // Optional: Add description
            if (post.containsKey("summary")) {
                listItem.put("description", post.get("summary"));
            }
            itemListElement.add(listItem);
        }

        Map<String, Object> itemList = new HashMap<>();
        itemList.put("@type", "ItemList");
        itemList.put("itemListElement", itemListElement);

        // Since the main type is already 'WebSite' or 'Blog', we add ItemList as a property
        structuredData.put("mainEntity", itemList);
    }

    /**
     * 添加案例列表结构化数据
     */
    private void addCaseListData(Map<String, Object> structuredData, Map<String, Object> page,
                                 Map<String, Object> site, String pagePath) {
        List<Map<String, Object>> caseItems = (List<Map<String, Object>>) page.get("caseItems");
        List<Map<String, Object>> itemListElement = new ArrayList<>();

        int position = 1;
        for (Map<String, Object> caseItem : caseItems) {
            Map<String, Object> listItem = new HashMap<>();
            listItem.put("@type", "ListItem");
            listItem.put("position", position++);

            Map<String, Object> item = new HashMap<>();
            item.put("@type", "Project");
            item.put("name", caseItem.get("title"));

            if (caseItem.containsKey("summary")) {
                item.put("description", caseItem.get("summary"));
            }

            if (caseItem.containsKey("id")) {
                item.put("url", site.get("baseUrl") + "/cases/" + caseItem.get("id"));
            }

            // 添加图像
            if (caseItem.containsKey("image")) {
                String imageUrl = site.get("baseUrl") + "" + caseItem.get("image");
                Map<String, Object> imageObject = new HashMap<>();
                imageObject.put("@type", "ImageObject");
                imageObject.put("url", imageUrl);
                item.put("image", imageObject);
            }

            listItem.put("item", item);
            itemListElement.add(listItem);
        }

        // 添加ItemList结构
        structuredData.put("itemListElement", itemListElement);
    }

    /**
     * 将Object安全地转换为String，处理可能的null值
     *
     * @param obj 需要转换的对象
     * @return 字符串表示
     */
    private String safeToString(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }

    /**
     * 安全地连接URL路径
     *
     * @param baseUrl 基础URL
     * @param path    路径
     * @return 完整URL
     */
    private String buildUrl(Object baseUrl, Object path) {
        String base = safeToString(baseUrl);
        String pathStr = safeToString(path);
        return base + pathStr;
    }

    @Override
    @Cacheable(value = "blogPostData", key = "#postId")
    public Map<String, Object> loadBlogPostData(String postId) {
        StopWatch watch = new StopWatch();
        watch.start("loadBlogPostData: " + postId);

        // 注意：缓存问题可能会导致不获取最新数据，因此这里不使用缓存
        
        // Load the main blog data which now contains all posts
        // 使用非缓存的方式重新加载博客数据
        Map<String, Object> blogPageData;
        try {
            String resourcePath = "classpath:templates/data/pages/blog.json";
            logger.info("直接加载博客数据（不使用缓存）: {}", resourcePath);
            
            Resource pageResource = resourceLoader.getResource(resourcePath);
            if (!pageResource.exists()) {
                logger.error("博客页面数据文件不存在");
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Page data not found: blog");
            }

            try (InputStream pageJsonStream = pageResource.getInputStream()) {
                JsonNode pageJson = objectMapper.readTree(pageJsonStream);
                
                // Convert JsonNode to Map for better Thymeleaf compatibility
                Map<String, Object> pageMap = objectMapper.convertValue(pageJson, Map.class);
                pageMap.put("key", "blog");
                
                blogPageData = new HashMap<>();
                blogPageData.put("page", pageMap);
                logger.info("成功直接加载博客数据（不使用缓存）");
            }
        } catch (IOException e) {
            logger.error("直接加载博客数据失败", e);
            throw new RuntimeException("Failed to load blog page data", e);
        }
        
        if (blogPageData == null) {
            logger.error("博客页面数据为null，无法加载博客文章");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to load blog page data");
        }
        
        // 检查页面结构
        if (!blogPageData.containsKey("page")) {
            logger.error("博客页面数据中不包含'page'节点");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Blog page data is malformed");
        }
        
        Map<String, Object> page = (Map<String, Object>) blogPageData.get("page");
        
        // 检查blogPosts节点
        if (!page.containsKey("blogPosts")) {
            logger.error("博客页面数据中不包含'blogPosts'节点");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Blog posts data not found");
        }
        
        List<Map<String, Object>> allPosts = (List<Map<String, Object>>) page.get("blogPosts");
        
        logger.info("找到{}篇博客文章", allPosts.size());
        
        // 打印每篇文章的ID和标题（以便调试）
        for (Map<String, Object> post : allPosts) {
            logger.debug("博客文章: id={}, title={}, category={}, tags={}", 
                          post.get("id"), 
                          post.get("title"),
                          post.containsKey("category") ? ((Map)post.get("category")).get("key") : "无分类",
                          post.containsKey("tags") ? post.get("tags") : "无标签");
        }

        // Find the specific post by ID
        Optional<Map<String, Object>> foundPost = allPosts.stream()
                .filter(post -> postId.equals(safeToString(post.get("id"))))
                .findFirst();

        if (foundPost.isPresent()) {
            Map<String, Object> postMap = foundPost.get();
            watch.stop();
            logger.debug("Blog post data found in blog.json in {} ms: {}", watch.getTotalTimeMillis(), postId);
            return postMap;
        } else {
            watch.stop();
            logger.warn("Blog post data not found in blog.json: {}", postId);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Blog post not found: " + postId);
        }
    }

    @Override
    public List<Map<String, Object>> findRelatedBlogPosts(Map<String, Object> currentPost, List<Map<String, Object>> allPosts, int count) {
        String currentPostId = (String) currentPost.get("id");
        
        // 调试当前文章信息
        logger.info("查找与文章[{}]({})相关的文章", currentPostId, currentPost.get("title"));
        
        // 检查分类信息
        List<String> currentTags = null;
        if (currentPost.containsKey("tags")) {
            Object tagsObj = currentPost.get("tags");
            if (tagsObj instanceof List) {
                currentTags = (List<String>) tagsObj;
                logger.info("当前文章标签: {}", currentTags);
            } else {
                logger.warn("当前文章标签格式异常: {}", tagsObj);
                currentTags = Collections.emptyList();
            }
        } else {
            logger.warn("当前文章没有标签");
            currentTags = Collections.emptyList();
        }
        
        Map<String, Object> currentCategory = null;
        String currentCategoryKey = null;
        if (currentPost.containsKey("category")) {
            Object categoryObj = currentPost.get("category");
            if (categoryObj instanceof Map) {
                currentCategory = (Map<String, Object>) categoryObj;
                if (currentCategory.containsKey("key")) {
                    currentCategoryKey = (String) currentCategory.get("key");
                    logger.info("当前文章分类: {} ({})", currentCategory.get("name"), currentCategoryKey);
                } else {
                    logger.warn("当前文章分类没有key字段: {}", currentCategory);
                }
            } else {
                logger.warn("当前文章分类格式异常: {}", categoryObj);
            }
        } else {
            logger.warn("当前文章没有分类");
        }

        // 计算每篇文章与当前文章的相似度分数
        Map<Map<String, Object>, Integer> postScores = new HashMap<>();
        
        logger.info("开始评估{}篇文章与当前文章的相关性", allPosts.size());
        
        for (Map<String, Object> post : allPosts) {
            String postId = (String) post.get("id");
            
            // 跳过当前文章
            if (currentPostId.equals(postId)) {
                logger.debug("跳过当前文章: {}", postId);
                continue;
            }

            int score = 0;
            boolean hasMatch = false;
            StringBuilder matchReason = new StringBuilder();
            
            // 匹配标签得分
            List<String> tags = Collections.emptyList();
            if (post.containsKey("tags")) {
                Object tagsObj = post.get("tags");
                if (tagsObj instanceof List) {
                    tags = (List<String>) tagsObj;
                } else {
                    logger.warn("文章[{}]标签格式异常: {}", postId, tagsObj);
                }
            }
            
            for (String tag : tags) {
                if (currentTags.contains(tag)) {
                    score += 2; // 标签匹配得分更高
                    hasMatch = true;
                    matchReason.append("标签匹配[").append(tag).append("] ");
                }
            }

            // 匹配分类得分
            String categoryKey = null;
            if (post.containsKey("category")) {
                Object categoryObj = post.get("category");
                if (categoryObj instanceof Map) {
                    Map<String, Object> category = (Map<String, Object>) categoryObj;
                    if (category.containsKey("key")) {
                        categoryKey = (String) category.get("key");
                    } else {
                        logger.warn("文章[{}]分类没有key字段: {}", postId, category);
                    }
                } else {
                    logger.warn("文章[{}]分类格式异常: {}", postId, categoryObj);
                }
            }
            
            if (categoryKey != null && categoryKey.equals(currentCategoryKey)) {
                score += 1;
                hasMatch = true;
                matchReason.append("分类匹配[").append(categoryKey).append("] ");
            }

            // 只要有标签或分类匹配，就认为是相关文章（"或"的关系）
            if (hasMatch) {
                postScores.put(post, score);
                logger.info("文章[{}]({})与当前文章相关，分数: {}, 原因: {}", 
                            postId, post.get("title"), score, matchReason.toString());
            } else {
                logger.debug("文章[{}]({})与当前文章无关，tags={}, category={}", 
                             postId, post.get("title"), tags, categoryKey);
            }
        }

        // 按分数降序排序
        List<Map.Entry<Map<String, Object>, Integer>> sortedPosts = new ArrayList<>(postScores.entrySet());
        sortedPosts.sort(Map.Entry.<Map<String, Object>, Integer>comparingByValue().reversed());

        // 提取相关文章，优先选择相关度高的
        List<Map<String, Object>> relatedPosts = new ArrayList<>();
        List<Map<String, Object>> weaklyRelatedPosts = new ArrayList<>(); // 存储弱相关文章

        for (Map.Entry<Map<String, Object>, Integer> entry : sortedPosts) {
            Map<String, Object> post = entry.getKey();
            int score = entry.getValue();
            
            // 复制文章对象，确保所有必要字段
            Map<String, Object> relatedPost = prepareRelatedPost(post, currentPost);

            if (score >= 2) {
                // 强相关文章（至少一个标签匹配）
                relatedPosts.add(relatedPost);
                logger.info("添加强相关文章: [{}]({}), 分数: {}", 
                           relatedPost.get("id"), relatedPost.get("title"), score);
            } else if (score == 1) {
                // 弱相关文章（只有分类匹配），先保存起来，如果强相关文章不够才使用
                weaklyRelatedPosts.add(relatedPost);
                logger.debug("发现弱相关文章: [{}]({}), 分数: {}", 
                            relatedPost.get("id"), relatedPost.get("title"), score);
            }
            
            // 如果强相关文章已经足够，就不再继续
            if (relatedPosts.size() >= count) {
                break;
            }
        }
        
        // 如果强相关文章不够，使用弱相关文章补充
        if (relatedPosts.size() < count && !weaklyRelatedPosts.isEmpty()) {
            int neededCount = Math.min(count - relatedPosts.size(), weaklyRelatedPosts.size());
            for (int i = 0; i < neededCount; i++) {
                Map<String, Object> weakPost = weaklyRelatedPosts.get(i);
                relatedPosts.add(weakPost);
                logger.info("添加弱相关文章补充: [{}]({}), 分数: 1", 
                           weakPost.get("id"), weakPost.get("title"));
            }
        }
        
        // 如果没有找到任何相关文章（强相关或弱相关），使用最新文章作为推荐
        if (relatedPosts.isEmpty() && allPosts.size() > 1) {
            logger.info("没有找到任何相关文章，将使用最新的文章作为推荐（最多{}篇）", count);
            
            // 按日期降序排序，选择最新的几篇（除了当前文章）
            List<Map<String, Object>> sortedByDate = new ArrayList<>(allPosts);
            // 按日期降序排序
            sortedByDate.sort((p1, p2) -> {
                String date1 = (String) p1.getOrDefault("date", "");
                String date2 = (String) p2.getOrDefault("date", "");
                return date2.compareTo(date1); // 降序
            });
            
            // 添加不是当前文章的最新文章
            for (Map<String, Object> post : sortedByDate) {
                String postId = (String) post.get("id");
                if (!currentPostId.equals(postId)) {
                    Map<String, Object> relatedPost = prepareRelatedPost(post, currentPost);
                    relatedPosts.add(relatedPost);
                    logger.info("添加最新文章[{}]({})作为推荐", postId, post.get("title"));
                    
                    // 尊重最大数量限制
                    if (relatedPosts.size() >= count) {
                        break;
                    }
                }
            }
        }
        
        // 记录日志方便调试
        logger.info("找到 {} 篇相关文章推荐", relatedPosts.size());
        
        return relatedPosts;
    }
    
    /**
     * 准备相关文章数据，确保所有必要字段存在
     */
    private Map<String, Object> prepareRelatedPost(Map<String, Object> post, Map<String, Object> currentPost) {
        Map<String, Object> relatedPost = new HashMap<>(post); // 复制原始文章对象
        
        // 确保相关文章有图片字段
        if (!relatedPost.containsKey("image") || relatedPost.get("image") == null) {
            // 使用默认图片或从当前文章复制图片
            relatedPost.put("image", currentPost.getOrDefault("image", "/images/default-post-image.jpg"));
        }
        
        // 确保有标题
        if (!relatedPost.containsKey("title") || relatedPost.get("title") == null) {
            relatedPost.put("title", "相关文章");
        }
        
        // 确保有日期
        if (!relatedPost.containsKey("date") || relatedPost.get("date") == null) {
            relatedPost.put("date", "");
        }
        
        return relatedPost;
    }

    @Override
    public void clearAllCaches() {
        logger.info("开始清除所有缓存");
        
        // 清除内部缓存
        pageDataCache.clear();
        structuredDataCache.clear();
        
        logger.info("缓存已清除");
    }
} 