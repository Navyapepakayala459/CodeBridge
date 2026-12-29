import { defineConfig, devices } from '@playwright/test'

/**
 * Browser tests of the whole app. Start the database, tests/e2e/fake_services.py and the backend first,
 * as described in documentation/testing.md.
 * Set BROWSER_CHANNEL=chrome to use an installed Chrome instead of Playwright's own browser.
 */
export default defineConfig({
  testDir: './e2e',
  timeout: 90_000,
  expect: { timeout: 20_000 },
  retries: 0,
  reporter: 'list',
  use: { baseURL: process.env.BASE_URL ?? 'http://localhost:5173', trace: 'retain-on-failure', channel: process.env.BROWSER_CHANNEL },
  webServer: process.env.BASE_URL ? undefined : { command: 'npm run preview', url: 'http://localhost:5173', reuseExistingServer: true },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'], viewport: { width: 1440, height: 900 } } }],
})
