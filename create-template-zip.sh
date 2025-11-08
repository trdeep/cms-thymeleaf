#!/bin/bash

# 确保脚本在出错时退出
set -e

echo "正在创建 Thymeleaf 模板包..."

# 创建临时目录
TEMP_DIR="temp_template"
mkdir -p $TEMP_DIR

# 复制 Thymeleaf 模板和数据文件
echo "复制 Thymeleaf 模板和数据文件..."
mkdir -p $TEMP_DIR/templates
cp -R src/main/resources/templates/fragments $TEMP_DIR/templates/
cp -R src/main/resources/templates/pages $TEMP_DIR/templates/
cp -R src/main/resources/templates/data $TEMP_DIR/templates/

# 复制静态资源
echo "复制静态资源..."
mkdir -p $TEMP_DIR/static/css
mkdir -p $TEMP_DIR/static/js
mkdir -p $TEMP_DIR/static/images
mkdir -p $TEMP_DIR/static/webfonts

# 如果有静态资源，则复制过去
if [ -d "src/main/resources/static/css" ] && [ "$(ls -A src/main/resources/static/css 2>/dev/null)" ]; then
  cp -R src/main/resources/static/css/* $TEMP_DIR/static/css/
fi

if [ -d "src/main/resources/static/js" ] && [ "$(ls -A src/main/resources/static/js 2>/dev/null)" ]; then
  cp -R src/main/resources/static/js/* $TEMP_DIR/static/js/
fi

if [ -d "src/main/resources/static/images" ] && [ "$(ls -A src/main/resources/static/images 2>/dev/null)" ]; then
  cp -R src/main/resources/static/images/* $TEMP_DIR/static/images/
fi

if [ -d "src/main/resources/static/webfonts" ] && [ "$(ls -A src/main/resources/static/webfonts 2>/dev/null)" ]; then
  cp -R src/main/resources/static/webfonts/* $TEMP_DIR/static/webfonts/
fi

# 如果有HTML里的资源，也复制
if [ -d "src/main/resources/html/css" ] && [ "$(ls -A src/main/resources/html/css 2>/dev/null)" ]; then
  cp -R src/main/resources/html/css/* $TEMP_DIR/static/css/
fi

if [ -d "src/main/resources/html/js" ] && [ "$(ls -A src/main/resources/html/js 2>/dev/null)" ]; then
  cp -R src/main/resources/html/js/* $TEMP_DIR/static/js/
fi

if [ -d "src/main/resources/html/images" ] && [ "$(ls -A src/main/resources/html/images 2>/dev/null)" ]; then
  cp -R src/main/resources/html/images/* $TEMP_DIR/static/images/
fi

if [ -d "src/main/resources/html/webfonts" ] && [ "$(ls -A src/main/resources/html/webfonts 2>/dev/null)" ]; then
  cp -R src/main/resources/html/webfonts/* $TEMP_DIR/static/webfonts/
fi

# 创建 README.txt 文件
cat > $TEMP_DIR/README.txt << EOF
# TreeDeep CMS 模板包

本模板包包含以下内容：

1. templates/ - Thymeleaf 模板文件
   - fragments/ - 通用组件片段
   - pages/ - 页面模板
   - data/ - JSON 数据文件

2. static/ - 静态资源
   - css/ - 样式文件
   - js/ - JavaScript 文件
   - images/ - 图片资源
   - webfonts/ - 字体文件

使用说明：
1. 将 templates/ 目录下的文件复制到您 Spring Boot 项目的 resources/templates/ 目录中
2. 将 static/ 目录下的文件复制到您 Spring Boot 项目的 resources/static/ 目录中
3. 根据您的需求修改 JSON 数据文件中的内容

若需要多语言支持，请复制 templates/data/ 目录，并按照您的需求进行翻译。
EOF

# 创建 ZIP 文件
echo "创建 ZIP 文件..."
zip -r template.zip $TEMP_DIR/*

# 清理临时目录
echo "清理临时文件..."
rm -rf $TEMP_DIR

echo "模板包创建完成: template.zip" 