import { configDefaults, defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import path from 'node:path'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      '@': path.resolve(import.meta.dirname, './src'),
    },
  },
  server: {
    port: 5173,
    strictPort: false,
  },
  test: {
    globals: true,
    environment: 'jsdom',
    // Pages under test chain several mocked fetches plus user-event typing;
    // under parallel load that can exceed the 5s default per-test budget and
    // abort mid-assertion. 20s keeps genuinely stuck tests failing (later)
    // while removing load-induced flakes.
    testTimeout: 20_000,
    hookTimeout: 20_000,
    setupFiles: ['./src/test/setup.ts'],
    css: false,
    // The Playwright specs live under e2e/ and run through their own runner.
    exclude: [...configDefaults.exclude, 'e2e/**'],
  },
})