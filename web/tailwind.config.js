/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx,ts,tsx}'],
  theme: {
    extend: {
      colors: {
        espresso: {
          950: '#0C0806',
          900: '#150E0A',
          800: '#21150E',
          700: '#312016',
          600: '#452E20',
        },
        brass: {
          light: '#F5DC8E',
          bright: '#E8C567',
          mid: '#C29638',
          dark: '#75561B',
          deep: '#3D2B0B',
        },
        emeraldLamp: {
          900: '#0D2F24',
          700: '#17543F',
          500: '#2A8263',
          300: '#64C7A2',
        },
        ivory: {
          light: '#FAF5E8',
          base: '#EFE4CA',
          muted: '#C8B99B',
        },
        enamel: {
          sheen: '#2B2825',
          black: '#131210',
          deep: '#080807',
        },
        wax: {
          crimson: '#961A18',
          highlight: '#D13B34',
          deep: '#4F0A0A',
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
