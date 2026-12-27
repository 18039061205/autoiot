import { preview } from 'vite'

// Never inherit the development proxy to localhost:8080.
await preview({
  configFile: false,
  envFile: false,
  preview: { host: '127.0.0.1', port: 4179, strictPort: true }
})
