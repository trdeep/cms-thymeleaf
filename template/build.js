const { execSync } = require('child_process');
const fs = require('fs');
const path = require('path');

// 删除dist目录的函数
const cleanDist = () => {
  const distPath = path.resolve(__dirname, './dist');
  
  if (fs.existsSync(distPath)) {
    console.log('删除旧的dist目录...');
    try {
      // 在macOS/Linux上使用rm -rf命令
      execSync('rm -rf ./dist', { stdio: 'inherit' });
      console.log('旧的dist目录已删除');
    } catch (error) {
      console.error('无法删除dist目录:', error.message);
      process.exit(1);
    }
  }
};

// Ensure output directories exist
const directories = [
  './dist',
  './dist/static',
  './dist/static/css', 
  './dist/static/js',
  './dist/static/images',
  './dist/static/webfonts',
  './dist/templates',
  './dist/templates/data'
];

const createDirectories = () => {
  console.log('创建必要的目录结构...');
  directories.forEach(dir => {
    if (!fs.existsSync(dir)) {
      fs.mkdirSync(dir, { recursive: true });
      console.log(`创建目录: ${dir}`);
    }
  });
};

// Copy only specific static assets from public to dist/static
const copyPublicToStatic = () => {
  if (fs.existsSync('./public')) {
    try {
      // Copy only images and webfonts, not CSS or JS files
      if (fs.existsSync('./public/images')) {
        execSync('cp -R ./public/images/* ./dist/static/images/ 2>/dev/null || :', { stdio: 'inherit' });
        console.log('已复制图片到 dist/static/images');
      }
      
      if (fs.existsSync('./public/webfonts')) {
        execSync('cp -R ./public/webfonts/* ./dist/static/webfonts/ 2>/dev/null || :', { stdio: 'inherit' });
        console.log('已复制字体文件到 dist/static/webfonts');
      }
      
      // Copy any other necessary static assets (excluding css and js)
      const otherDirs = fs.readdirSync('./public', { withFileTypes: true })
        .filter(dirent => dirent.isDirectory() && !['css', 'js', 'images', 'webfonts'].includes(dirent.name));
      
      otherDirs.forEach(dir => {
        const dirName = dir.name;
        if (!fs.existsSync(`./dist/static/${dirName}`)) {
          fs.mkdirSync(`./dist/static/${dirName}`, { recursive: true });
        }
        execSync(`cp -R ./public/${dirName}/* ./dist/static/${dirName}/ 2>/dev/null || :`, { stdio: 'inherit' });
        console.log(`已复制 ${dirName} 到 dist/static/${dirName}`);
      });
    } catch (error) {
      console.log('复制静态资源时出错:', error.message);
    }
  } else {
    console.log('未找到public目录');
  }
};

// Copy data folder from src to dist/templates
const copyDataFolder = () => {
  if (fs.existsSync('./src/data')) {
    try {
      execSync('cp -R ./src/data/* ./dist/templates/data/ 2>/dev/null || :', { stdio: 'inherit' });
      console.log('已复制data文件夹到 dist/templates/data');
    } catch (error) {
      console.log('复制data文件夹时出错:', error.message);
    }
  } else {
    console.log('未找到源data目录');
  }
};

// Build process with error handling
try {
  // 首先删除dist目录
  cleanDist();
  
  // 设置生产环境
  process.env.NODE_ENV = 'production';
  
  // 创建必要的目录结构
  createDirectories();
  
  // 复制必要的静态资源到dist/static
  copyPublicToStatic();
  
  console.log('使用Tailwind编译和压缩CSS...');
  execSync('npx tailwindcss -i ./public/css/main.css -o ./dist/static/css/styles.css --minify', { stdio: 'inherit' });

  // 处理awesome-pro CSS (PurgeCSS)
  console.log('处理awesome-pro-6.0.0.css...');
  if (fs.existsSync('./public/css/awesome-pro-6.0.0.css')) {
    execSync('npx purgecss --config ./purgecss.config.js', { stdio: 'inherit' });
    console.log('Awesome Pro CSS优化成功!');
  } else {
    console.log('未找到awesome-pro-6.0.0.css，跳过优化');
  }

  console.log('压缩JavaScript文件...');
  if (fs.existsSync('./public/js/main.js')) {
    execSync('npx terser ./public/js/main.js -o ./dist/static/js/bundle.min.js', { stdio: 'inherit' });
    console.log('JavaScript文件压缩成功!');
  } else {
    console.log('未找到JavaScript文件，创建空的bundle文件');
    // 仍然创建一个空的bundle文件
    fs.writeFileSync('./dist/static/js/bundle.min.js', '');
  }

  console.log('压缩HTML模板...');
  execSync('npx html-minifier-terser --input-dir ./src --output-dir ./dist/templates --file-ext html ' + 
    // Maximum minification while preserving Thymeleaf functionality
    '--collapse-whitespace ' +
    '--remove-comments ' +
    '--minify-css true ' +
    '--minify-js true ' +
    '--keep-closing-slash ' +
    '--quote-character "\\"" ' +
    '--prevent-attributes-escaping ' +
    '--collapse-inline-tag-whitespace ' +  // Collapse whitespace in inline tags
    '--ignore-custom-fragments "\\{\\{.*?\\}\\}" ' + // Preserve Thymeleaf expressions
    '--trim-custom-fragments',  // Trim whitespace around custom fragments
    { stdio: 'inherit' });

  // 在HTML压缩后复制data文件夹
  copyDataFolder();

  console.log('✨ 构建成功完成! ✨');
  console.log('输出文件位于 ./dist 目录');
  console.log('- ./dist/static: 包含所有压缩的资源 (CSS, JS, 图片, 字体)');
  console.log('- ./dist/templates: 包含压缩的HTML模板和数据文件');
} catch (error) {
  console.error('构建失败:', error.message);
  process.exit(1);
} 