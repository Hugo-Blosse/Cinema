import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  define: {
    global: 'window',
  },
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
  server: {
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      },
      '/cinema-websocket': {
        target: 'ws://127.0.0.1:8080',
        ws: true,
        changeOrigin: true,
        proxyTimeout: 0,
        timeout: 0
      }
    }
  }
})