/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx,ts,tsx}'],
  theme: {
    extend: {
      colors: {
        mahogany: {
          950: '#120804',
          900: '#1D0E07',
          800: '#2B160C',
          700: '#3E2213',
          600: '#54301B',
        },
        brass: {
          bright: '#E8CA72',
          mid: '#B58C38',
          dark: '#684D19',
          deep: '#3D2C0C',
        },
        paper: {
          light: '#F3EAD4',
          base: '#EBE0C5',
          edge: '#D3C19C',
        },
        enamel: {
          sheen: '#2C2A28',
          black: '#141312',
          deep: '#090909',
        },
        wax: {
          crimson: '#8C1414',
          highlight: '#C9302C',
          deep: '#4D0808',
        },
      },
      fontFamily: {
        typewriter: ['"Special Elite"', '"Courier Prime"', 'monospace'],
        mono: ['"Courier Prime"', 'monospace'],
      },
    },
  },
  plugins: [],
}
