/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        accent: '#8B5CF6',
        'accent-light': '#EDE9FE',
        'ios-bg': '#F2F2F7',
        'ios-card': '#FFFFFF',
        'ios-text': '#1C1C1E',
        'ios-secondary': '#8E8E93',
        'ios-separator': '#E5E5EA',
      },
      fontFamily: {
        sans: ['-apple-system', 'BlinkMacSystemFont', 'SF Pro Display', 'Segoe UI', 'sans-serif'],
      },
      borderRadius: {
        '2xl': '16px',
        '3xl': '24px',
      },
    },
  },
  plugins: [],
}
