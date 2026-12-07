import { Page, Locator, expect } from '@playwright/test'

export class DashboardPage {
  readonly page: Page
  readonly title: Locator
  readonly statsCards: Locator
  readonly logoutButton: Locator

  constructor(page: Page) {
    this.page = page
    this.title = page.locator('h1, h2').first()
    this.statsCards = page.locator('[data-testid="stat-card"], .card')
    this.logoutButton = page.locator('button:has-text("Logout"), a:has-text("Logout"), [data-testid="logout"]')
  }

  async goto(path: string = '/') {
    await this.page.goto(path)
    await this.page.waitForLoadState('networkidle')
  }

  async expectLoaded() {
    await expect(this.title).toBeVisible()
  }

  async logout() {
    await this.logoutButton.click()
    await this.page.waitForLoadState('networkidle')
  }
}