/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        studio: {
          bg: '#0B101B',
          panel: '#121928',
          border: '#1E293B',
          accent: '#6366F1',
        },
      },
    },
  },
  plugins: [],
};
