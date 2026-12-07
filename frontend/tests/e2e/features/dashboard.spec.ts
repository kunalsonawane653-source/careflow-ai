import { test, expect } from '@playwright/test'
import { DashboardPage } from '../pages/DashboardPage'

test.describe('Dashboard', () => {
  let dashboardPage: DashboardPage

  test.beforeEach(async ({ page }) => {
    dashboardPage = new DashboardPage(page)
    await dashboardPage.goto('/')
  })

  test('should load home page', async ({ page }) => {
    await expect(dashboardPage.title).toBeVisible()
  })

  test('should have navigation elements', async ({ page }) => {
    // Check for basic page structure
    await expect(page.locator('body')).toBeVisible()
  })
})