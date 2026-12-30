import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

const backend = 'http://localhost:8080'

// Dev traffic is proxied to Spring Boot so the browser sees a single origin.
// In production nginx performs the same job (see nginx.conf).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/auth': backend,
      '/account': backend,
      '/bank': backend,
      '/address': backend,
      '/transactions': backend,
      '/beneficiaries': backend,
      '/dashboard': backend,
      '/admin': backend,
      '/actuator': backend,
      '/swagger-ui': backend,
      '/v3/api-docs': backend,
    },
  },
  build: {
    sourcemap: false,
    chunkSizeWarningLimit: 900,
  },
  test: {
    environment: 'jsdom',
    globals: false,
    setupFiles: ['./src/test/setup.ts'],
    css: false,
    restoreMocks: true,
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['src/**/*.{ts,tsx}'],
      exclude: ['src/main.tsx', 'src/**/*.test.{ts,tsx}', 'src/test/**'],
    },
  },
})
