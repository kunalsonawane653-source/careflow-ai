/** @type {import('tailwindcss').Config} */
module.exports = {
  darkMode: 'class',
  content: [
    './index.html',
    './src/**/*.{js,ts,jsx,tsx}',
  ],
  theme: {
    extend: {
      colors: {
        // Role accent colors - subtle, professional (healthcare-appropriate)
        admin: 'oklch(0.25 0.02 185)',       // Deep muted teal
        doctor: 'oklch(0.3 0.04 140)',      // Muted sage green
        receptionist: 'oklch(0.35 0.04 45)', // Muted amber
        patient: 'oklch(0.4 0.03 200)',      // Muted sky blue

        // Healthcare-safe grays (neutral base)
        gray: {
          50: 'oklch(0.985 0 0)',
          100: 'oklch(0.96 0 0)',
          200: 'oklch(0.91 0 0)',
          300: 'oklch(0.86 0 0)',
          400: 'oklch(0.79 0 0)',
          500: 'oklch(0.7 0 0)',
          600: 'oklch(0.55 0 0)',
          700: 'oklch(0.45 0 0)',
          800: 'oklch(0.35 0 0)',
          900: 'oklch(0.25 0 0)',
        },

        // role-specific state colors (subtle, not bright)
        state: {
          pending: 'oklch(0.55 0.04 55)',     // muted amber/orange
          confirmed: 'oklch(0.4 0.03 150)',   // muted blue
          completed: 'oklch(0.35 0.02 120)',  // muted teal
          cancelled: 'oklch(0.45 0.03 35)',   // muted rose
          overdue: 'oklch(0.5 0.05 30)',      // muted red-orange
        },
      },

      borderColor: {
        theme: 'gray-300',
      },

      boxShadow: {
        soft: '0 1px 2px 0 rgb(0 0 0 / 0.05)',
        medium: '0 4px 6px -1px rgb(0 0 0 / 0.1), 0 2px 4px -1px rgb(0 0 0 / 0.06)',
      },
    },
  },
  plugins: [],
}