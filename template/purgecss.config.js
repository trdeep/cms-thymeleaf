module.exports = {
  content: [
    './src/**/*.html',
    './public/js/**/*.js'
  ],
  css: ['./public/css/awesome-pro-6.0.0.css'],
  output: './dist/static/css/awesome-pro.min.css',
  // Font Awesome specific safelist
  safelist: {
    standard: ['fa', /^fa-/, /^fas$/, /^far$/, /^fal$/, /^fad$/, /^fab$/],
    deep: [/^fa-(?!$)/], // Match anything that starts with fa- followed by anything
    greedy: [
      /^fa-/,
      /^fas-/,
      /^far-/,
      /^fal-/,
      /^fad-/,
      /^fab-/
    ],
    keyframes: true,
    variables: true
  },
  // Specific extractor for Font Awesome classes that might be used in a template
  defaultExtractor: content => {
    // This regex matches all class names in content
    const broadMatch = content.match(/[A-Za-z0-9-_:/]+/g) || [];
    
    // This regex finds classes dynamically created with JavaScript
    const dynamicClassMatch = content.match(/['"](fa[srldb]?[\s-][^'"]*)['"]/g) || [];
    const processedDynamicMatches = dynamicClassMatch.map(match => 
      match.replace(/['"]/g, '').split(' ')
    ).flat();
    
    return [...broadMatch, ...processedDynamicMatches];
  }
} 