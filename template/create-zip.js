const fs = require('fs');
const path = require('path');
const archiver = require('archiver');
const { execSync } = require('child_process');

// 确保之前的构建是最新的
console.log('🔄 确保构建是最新的...');
try {
  execSync('npm run build', { stdio: 'inherit' });
} catch (error) {
  console.error('❌ 构建失败，取消打包:', error.message);
  process.exit(1);
}

// 创建时间戳作为版本号
const timestamp = new Date().toISOString().replace(/[-:]/g, '').replace('T', '_').substring(0, 15);
const zipFileName = `cms-thymeleaf_${timestamp}.zip`;

// 创建输出目录
const outputDir = path.resolve(__dirname, './dist-zip');
if (!fs.existsSync(outputDir)) {
  fs.mkdirSync(outputDir, { recursive: true });
}

// 创建文件输出流
const output = fs.createWriteStream(path.join(outputDir, zipFileName));
const archive = archiver('zip', {
  zlib: { level: 9 } // 最大压缩级别
});

// 监听输出流关闭事件 - 这是打包完成的标志
output.on('close', () => {
  const fileSizeInBytes = archive.pointer();
  let fileSize;
  
  if (fileSizeInBytes < 1024) {
    fileSize = `${fileSizeInBytes} bytes`;
  } else if (fileSizeInBytes < 1024 * 1024) {
    fileSize = `${(fileSizeInBytes / 1024).toFixed(2)} KB`;
  } else {
    fileSize = `${(fileSizeInBytes / (1024 * 1024)).toFixed(2)} MB`;
  }
  
  console.log('='.repeat(50));
  console.log(`✅ 打包完成!`);
  console.log(`📁 文件保存在: ${path.join(outputDir, zipFileName)}`);
  console.log(`📊 文件大小: ${fileSize}`);
  console.log('='.repeat(50));
});

// 监听错误事件
archive.on('error', (err) => {
  console.error('❌ 打包过程中发生错误:', err);
  process.exit(1);
});

// 将归档流通过管道输出到文件
archive.pipe(output);

// 将dist目录添加到归档
const distDir = path.resolve(__dirname, './dist');
archive.directory(distDir, false);

// 完成归档
archive.finalize();

console.log(`📦 正在将dist目录打包为 ${zipFileName}...`); 