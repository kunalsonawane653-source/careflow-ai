import { test, expect } from '@playwright/test'
import { LoginPage } from '../pages/LoginPage'

test.describe('Authentication - Login', () => {
  let loginPage: LoginPage

  test.beforeEach(async ({ page }) => {
    loginPage = new LoginPage(page)
    await loginPage.goto()
  })

  test('should display login form', async ({ page }) => {
    await expect(loginPage.usernameInput).toBeVisible()
    await expect(loginPage.passwordInput).toBeVisible()
    await expect(loginPage.submitButton).toBeVisible()
  })

  test('should show error for invalid credentials', async ({ page }) => {
    await loginPage.login('invalid@user.com', 'wrongpassword')
    await loginPage.expectError()
  })

  test('should accept username and password input', async ({ page }) => {
    await loginPage.usernameInput.fill('testuser')
    await loginPage.passwordInput.fill('testpass')
    await expect(loginPage.usernameInput).toHaveValue('testuser')
    await expect(loginPage.passwordInput).toHaveValue('testpass')
  })
})