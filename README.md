# TreeDeep CMS with Thymeleaf

这是一个使用 Spring Boot + Thymeleaf 构建的 CMS 网站模板系统。旨在通过可配置的 JSON 数据和通用的 Thymeleaf 模板，实现多语言站点的快速创建和内容管理。

## 项目特点

- **组件化**: 所有页面组件被分解成独立的 Thymeleaf 片段，方便复用和维护
- **数据驱动**: 所有内容通过 JSON 文件存储，实现内容与展示分离
- **响应式设计**: 使用 Tailwind CSS 构建全响应式界面，适配各种设备
- **多语言支持**: 通过配置不同语言的 JSON 数据文件实现多语言站点

## 项目结构

```
src/main/
├── java/
│   └── com/treedeep/cms/
│       ├── controller/
│       │   └── ThymeleafController.java    # Thymeleaf 控制器
│       └── CmsThymeleafApplication.java    # 应用入口
├── resources/
│   ├── application.properties              # 应用配置
│   ├── static/                             # 静态资源
│   │   ├── css/                            # CSS 样式
│   │   ├── js/                             # JavaScript 文件
│   │   └── images/                         # 图片资源
│   └── templates/                          # Thymeleaf 模板
│       ├── fragments/                      # 公共组件片段
│       │   ├── head.html                   # 头部片段
│       │   ├── header.html                 # 导航栏片段
│       │   ├── footer.html                 # 页脚片段
│       │   ├── page-header.html            # 页面标题片段
│       │   ├── services-grid.html          # 服务网格片段
│       │   ├── cases-grid.html             # 案例网格片段
│       │   ├── contact-section.html        # 联系方式片段
│       │   └── hero-carousel.html          # 首页轮播片段
│       ├── pages/                          # 页面模板
│       │   ├── index.html                  # 首页模板
│       │   ├── about.html                  # 关于我们模板
│       │   └── ...                         # 其他页面模板
│       └── data/                           # 内容数据
│           ├── site.json                   # 站点通用数据
│           └── pages/                      # 页面特定数据
│               ├── index.json              # 首页数据
│               ├── about.json              # 关于我们页面数据
│               └── ...                     # 其他页面数据
```

## 快速开始

### 环境要求

- JDK 17 或更高版本
- Maven 3.6 或更高版本

### 运行步骤

1. 克隆项目到本地
   ```bash
   git clone https://github.com/treedeep/cms-thymeleaf.git
   cd cms-thymeleaf
   ```

2. 构建项目
   ```bash
   mvn clean package
   ```

3. 运行应用
   ```bash
   java -jar target/cms-thymeleaf-0.0.1.jar
   ```

4. 访问网站
   ```
   http://localhost:8080
   ```

## 自定义内容

要自定义网站内容，只需修改 `src/main/resources/templates/data/` 目录下的 JSON 文件：

1. 修改 `site.json` 更新站点通用数据（如站点名称、菜单、联系信息等）
2. 修改 `pages/` 目录下对应页面的 JSON 文件更新特定页面内容

更改后，应用会自动重新加载内容。

## 多语言支持

要添加新的语言支持：

1. 复制 `src/main/resources/templates/data/` 目录到 `src/main/resources/templates/data_<语言代码>/`
2. 翻译新目录下的所有 JSON 文件
3. 在应用中配置语言切换（可通过URL参数、Cookies或用户设置）

## 添加新页面

要添加新页面：

1. 在 `src/main/resources/templates/pages/` 创建新的 Thymeleaf 模板
2. 在 `src/main/resources/templates/data/pages/` 添加对应的 JSON 数据文件
3. 在 `site.json` 的菜单配置中添加新页面链接

## 技术栈

- Spring Boot 3.x
- Thymeleaf
- Tailwind CSS
- Jackson (JSON 处理)

## 许可证

MIT License 
