/** @type {import('tailwindcss').Config} */

module.exports = {
  content: ['./src/**/*.{html,ts}'],
  theme: {
    extend: {
      colors: {
        brand: {
          navy: {
            DEFAULT: '#0F172A',
            light: '#1E293B',
            dark: '#0B1329',
          },
          indigo: {
            DEFAULT: '#4F46E5',
            hover: '#4338CA',
            light: '#EEF2FF',
            dark: '#3730A3',
          },
          emerald: {
            DEFAULT: '#059669',
            light: '#ECFDF5',
            text: '#065F46',
          },
          amber: {
            DEFAULT: '#D97706',
            light: '#FEF3C7',
            text: '#92400E',
          },
          slate: {
            bg: '#F8FAFC',
            card: '#FFFFFF',
            border: '#E2E8F0',
            text: {
              primary: '#0F172A',
              secondary: '#64748B',
              muted: '#94A3B8',
            },
          },
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'sans-serif'],
      },
      boxShadow: {
        card: '0 1px 3px 0 rgba(0, 0, 0, 0.05), 0 1px 2px -1px rgba(0, 0, 0, 0.04)',
        'card-hover': '0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -2px rgba(0, 0, 0, 0.04)',
      },
      borderRadius: {
        card: '0.75rem',
        input: '0.5rem',
      },
    },
  },
  plugins: [],
}
