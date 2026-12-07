import { defineConfig } from 'vitest/config'
import path from 'path'

export default defineConfig({
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src'),
    },
  },
  test: {
    environment: 'jsdom',
    cache: 'fs',
    globals: true,
    reporters: ['default'],
    setupFiles: ['./vitest.setup.ts'],
    coverage: {
      reporter: ['text', 'json', 'html'],
      thresholds: {
        global: 80,
      },
    },
    exclude: ['**/tests/e2e/**', '**/playwright-report/**', '**/test-results/**', '**/node_modules/**'],
  },
})
