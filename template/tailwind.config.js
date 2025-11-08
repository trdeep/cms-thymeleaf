/** @type {import('tailwindcss').Config} */
module.exports = {
    content: [
        "./src/**/*.html",
        "./public/js/**/*.js"
    ],
    theme: {
        extend: {
            colors: {
                primary:  '#28a99e',
                secondary: '#0F172A',
                accent: '#4ecdc4'
            }
        },
    },
    plugins: [],
}