import { defineConfig } from '@playwright/test'
import { existsSync } from 'node:fs'

const baseURL = 'http://127.0.0.1:4179'
const edge = process.platform === 'win32' && existsSync('C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe')

export default defineConfig({
  testDir: './e2e',
  forbidOnly: true,
  workers: 1,
  use: {
    baseURL,
    channel: edge && !process.env.CI ? 'msedge' : undefined,
    serviceWorkers: 'block',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure'
  },
  webServer: {
    command: 'node e2e/serve.mjs',
    url: baseURL,
    reuseExistingServer: false
  }
})
