import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    // The browser only talks to this origin, so session cookies work without CORS.
    proxy: { '/api': { target: process.env.BACKEND_URL ?? 'http://localhost:8080' } },
  },
  preview: {
    port: 5173,
    proxy: { '/api': { target: process.env.BACKEND_URL ?? 'http://localhost:8080' } },
  },
  // Monaco is large by nature. It is loaded only on the pages that have an editor.
  build: { chunkSizeWarningLimit: 4500 },
  test: { include: ['src/**/*.test.ts'] },
})
