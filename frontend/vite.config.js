import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

// 通道 8：后端 8087，前端 5177（见 pipeline/RUN_PROMPT.md 第 0 节通道表）
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: { '@': path.resolve(__dirname, 'src') }
  },
  server: {
    host: '0.0.0.0',
    port: 5177,
    strictPort: true,
    proxy: {
      '/api': { target: 'http://127.0.0.1:8087', changeOrigin: true },
      '/uploads': { target: 'http://127.0.0.1:8087', changeOrigin: true }
    }
  },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1800
  }
})
