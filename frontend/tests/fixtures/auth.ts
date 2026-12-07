import { test as base, Page } from '@playwright/test'
import { LoginPage } from '../e2e/pages/LoginPage'

type AuthFixtures = {
  loginPage: LoginPage
  authenticatedPage: Page
}

export const test = base.extend<AuthFixtures>({
  loginPage: async ({ page }, use) => {
    const loginPage = new LoginPage(page)
    await loginPage.goto()
    await use(loginPage)
  },

  authenticatedPage: async ({ page }, use) => {
    // This would be used for tests that require authentication
    // For now, just provide the page
    await use(page)
  },
})

export { expect } from '@playwright/test'