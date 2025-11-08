// 公司坐标（注意：高德地图和谷歌地图使用的坐标系不同，需要进行转换）
// WGS84坐标系 (谷歌地图)
const companyAddress = "深圳市龙岗区吉华路268号 268度园林式文化创意产业园 C302";
const companyLatWGS = 22.61994;
const companyLngWGS = 114.1083155;

// GCJ-02坐标系 (高德地图)
const companyLatGCJ = 22.630321;
const companyLngGCJ = 114.144973;


// 检测用户是否在中国
function isUserInChina() {
  // 使用简化的检测方法：根据浏览器语言判断
  // 获取浏览器语言
  const userLanguage = (navigator.language || navigator.userLanguage || '').toLowerCase();

  // 如果语言以zh开头，则认为用户在中国
  return userLanguage.startsWith('zh');
}

// 检测是否为移动设备
function isMobileDevice() {
  return (window.innerWidth <= 768) ||
      (navigator.userAgent.match(/Android/i) ||
          navigator.userAgent.match(/webOS/i) ||
          navigator.userAgent.match(/iPhone/i) ||
          navigator.userAgent.match(/iPad/i) ||
          navigator.userAgent.match(/iPod/i) ||
          navigator.userAgent.match(/BlackBerry/i) ||
          navigator.userAgent.match(/Windows Phone/i));
} // End Map



// 移动端菜单切换
const menuToggle = document.getElementById('menu-toggle');
const mobileMenu = document.getElementById('mobile-menu');

menuToggle.addEventListener('click', () => {
  mobileMenu.classList.toggle('hidden');
});

// 点击其他区域关闭移动端菜单
document.addEventListener('click', (e) => {
  if (!menuToggle.contains(e.target) && !mobileMenu.contains(e.target) && !mobileMenu.classList.contains('hidden')) {
    mobileMenu.classList.add('hidden');
  }
});

// 返回顶部按钮
const backToTopBtn = document.getElementById('backToTop');

window.addEventListener('scroll', () => {
  if (window.scrollY > 400) {
    backToTopBtn.classList.remove('opacity-0', 'invisible');
    backToTopBtn.classList.add('opacity-100', 'visible');
  } else {
    backToTopBtn.classList.remove('opacity-100', 'visible');
    backToTopBtn.classList.add('opacity-0', 'invisible');
  }
});

backToTopBtn.addEventListener('click', () => {
  window.scrollTo({
    top: 0,
    behavior: 'smooth'
  });
});

// 平滑滚动
document.querySelectorAll('a[href^="#"]').forEach(anchor => {
  anchor.addEventListener('click', function (e) {
    e.preventDefault();

    document.querySelector(this.getAttribute('href')).scrollIntoView({
      behavior: 'smooth'
    });
  });
});

// 底部地址导航
const footerMapDirectionsLink = document.getElementById('footer-map-directions');

// 根据用户位置选择合适的地图
if (isUserInChina()) {
  // 高德
  footerMapDirectionsLink.href = `https://uri.amap.com/navigation?to=${companyLngGCJ},${companyLatGCJ},${encodeURIComponent(companyAddress)}&mode=car`;
} else {
  // 设置导航链接为谷歌地图导航 (Use coordinates for directions)
  footerMapDirectionsLink.href = `https://www.google.com/maps/dir/?api=1&destination=${companyLatWGS},${companyLngWGS}/${companyAddress}`;

  // 在移动设备上添加特定的导航选项
  if (isMobileDevice() && navigator.userAgent.match(/iPhone|iPad|iPod/i)) {
    // iOS设备使用Apple Maps
    footerMapDirectionsLink.href = `https://maps.apple.com/?daddr=${companyLatWGS},${companyLngWGS}/${companyAddress}&dirflg=d`;
  }
} // End 底部地址导航