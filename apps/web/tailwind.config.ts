import type { Config } from 'tailwindcss'

export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    colors: {
      transparent: 'transparent',
      current: 'currentColor',
      canvas: '#FFFFFF',
      carbon: '#262626',
      fog: '#F1F1F1',
      concrete: '#BBBBBB',
      ash: '#6B6B6B',
      accent: {
        DEFAULT: '#0f766e', // teal-700 (texto/botones)
        hover: '#0d9488', // teal-600 (hover/bordes)
        light: '#f0fdfa', // teal-50 (fondos suaves)
        medium: '#ccfbf1', // teal-100 (bordes suaves)
      },
      status: {
        success: '#1F7A3D',
        'success-bg': '#E8F3EC',
        warning: '#8A5A00',
        'warning-bg': '#FBF1DC',
        danger: '#B3261E',
        'danger-bg': '#FBE9E7',
        info: '#1F5F8B',
        'info-bg': '#E6F0F7',
      },
    },
    borderRadius: { none: '0px', DEFAULT: '0px', full: '9999px' },
    boxShadow: { none: 'none', DEFAULT: 'none' },
    fontFamily: {
      sans: ['"Inter Variable"', 'Inter', 'ui-sans-serif', 'system-ui', 'sans-serif'],
      mono: ['"JetBrains Mono"', 'ui-monospace', 'monospace'],
    },
    fontSize: {
      xs: ['12px', { lineHeight: '1.5' }],
      'body-sm': ['16px', { lineHeight: '1.6' }],
      body: ['18px', { lineHeight: '1.63' }],
      heading: ['28px', { lineHeight: '1.3', fontWeight: '700' }],
      'display-sm': ['40px', { lineHeight: '1.3', fontWeight: '300' }],
      display: ['60px', { lineHeight: '1.3', fontWeight: '300', letterSpacing: '0em' }],
    },
    extend: {
      spacing: { section: '56px', hero: '100px' },
      maxWidth: { page: '1200px' },
    },
  },
  plugins: [],
} satisfies Config
