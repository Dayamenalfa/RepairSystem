import type { Config } from 'tailwindcss'

// Sistema de diseño de RepairSystem. Referencia: docs/design/DESIGN.md
// REGLAS: los colores viven SOLO aquí (nunca hex en las clases). Esquinas rectas,
// sin sombras de elevación, sin degradados. Ver docs/standards/FRONTEND_STANDARDS.md.
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    // Se REEMPLAZAN (no se extienden) para que solo existan los tokens del diseño.
    colors: {
      transparent: 'transparent',
      current: 'currentColor',
      canvas: '#FFFFFF', // fondo de página y de la cabecera
      carbon: '#262626', // texto principal y franja oscura (footer / menú lateral)
      fog: '#F1F1F1', // franja alterna y fondo sutil
      concrete: '#BBBBBB', // SOLO líneas divisorias y bordes (no sirve como texto)
      ash: '#6B6B6B', // texto secundario / ayudas (contraste AA sobre canvas y fog)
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
    borderRadius: { none: '0px', DEFAULT: '0px', full: '9999px' }, // full: solo avatares y puntos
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
