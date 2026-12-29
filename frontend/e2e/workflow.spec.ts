import { expect, type Page, test } from '@playwright/test'

const WRONG_IDEA = 'read n and the list\nbest = 0\nfor each number x\n    if x > best then best = x\nprint best'
const RIGHT_IDEA = WRONG_IDEA.replace('best = 0', 'best = first number of the list')
const CODE = 'n = int(input())\na = list(map(int, input().split()))\nprint(max(a))\n'

test.beforeEach(({ page }) => {
  // A page that throws is broken, even when the test would still pass.
  page.on('pageerror', (error) => { throw error })
})

async function register(page: Page) {
  await page.goto('/register')
  await page.getByLabel('Name').fill('Asha')
  await page.getByLabel('Email').fill(`b${Date.now()}${Math.floor(Math.random() * 1000)}@example.com`)
  await page.getByLabel('Password').fill('correct-horse')
  await page.getByRole('button', { name: 'Create account' }).click()
  await page.getByLabel('Preferred language').selectOption('PYTHON')
  await page.getByText('Arrays', { exact: true }).click()
  await page.getByRole('button', { name: 'Save and continue' }).click()
  await expect(page.getByRole('heading', { name: 'Hello, Asha' })).toBeVisible()
}

async function openProblem(page: Page, title: string) {
  await page.goto('/problems')
  await page.getByPlaceholder('Search by title').fill(title)
  await page.getByRole('link', { name: title }).click()
  await expect(page.getByRole('heading', { name: 'Before you plan' })).toBeVisible()
}

async function type(page: Page, label: string, text: string) {
  const editor = page.getByRole('textbox', { name: label })
  await editor.focus()
  await page.keyboard.press('ControlOrMeta+A')
  // Pasting avoids the automatic indentation, which would change the text.
  await page.evaluate((value) => {
    const data = new DataTransfer()
    data.setData('text/plain', value)
    document.activeElement!.dispatchEvent(new ClipboardEvent('paste', { clipboardData: data, bubbles: true, cancelable: true }))
  }, text)
}

test('a student goes from a wrong idea to a solved problem', async ({ page }) => {
  await register(page)
  await openProblem(page, 'Peak Reading')
  await page.getByRole('link', { name: 'Write my approach' }).first().click()

  await type(page, 'Pseudocode editor', WRONG_IDEA)
  await page.getByRole('button', { name: 'Check my approach' }).click()
  await expect(page.getByText('Verified', { exact: true })).toBeVisible()
  await expect(page.getByText('Needs revision')).toBeVisible()
  await expect(page.locator('.line-flagged').first()).toBeVisible()

  await page.getByRole('tab', { name: 'Hints' }).click()
  await page.getByRole('button', { name: 'Ask for a hint' }).click()
  await expect(page.getByText('Chosen because of: beginner level')).toBeVisible()

  await page.getByRole('tab', { name: 'Mentor' }).click()
  await page.getByLabel('Message to the mentor').fill('Why is zero a bad start?')
  await page.getByRole('button', { name: 'Send' }).click()
  await expect(page.getByLabel('Message to the mentor')).toHaveValue('')

  await type(page, 'Pseudocode editor', RIGHT_IDEA)
  await page.getByRole('button', { name: 'Check my revision' }).click()
  await page.getByRole('link', { name: 'Open the code editor' }).click()

  await type(page, 'Python code editor', CODE)
  await page.keyboard.press('ControlOrMeta+Enter')
  await expect(page.getByText('(examples only)')).toBeVisible()
  await page.getByRole('button', { name: 'Submit' }).click()
  await page.getByRole('link', { name: 'See my evaluation' }).click()

  await expect(page.getByRole('heading', { name: 'Your evaluation' })).toBeVisible()
  await expect(page.getByText('Revision 1')).toBeVisible()
  await page.goto('/dashboard')
  await expect(page.getByText('1 started')).toBeVisible()
  await page.goto('/mistakes')
  await expect(page.getByText('1 corrected')).toBeVisible()
})

test('typed work survives a reload', async ({ page }) => {
  await register(page)
  await openProblem(page, 'Peak Reading')
  await page.getByRole('link', { name: 'Write my approach' }).first().click()
  await type(page, 'Pseudocode editor', RIGHT_IDEA)
  await expect(page.getByText('Saved', { exact: true })).toBeVisible()
  await page.waitForTimeout(1500)
  await page.reload()
  await expect(page.locator('.view-lines')).toContainText('first number of the list')
})

test('the code stage stays closed until the reasoning is checked', async ({ page }) => {
  await register(page)
  await openProblem(page, 'Peak Reading')
  await page.goto(page.url().replace('understand', 'code'))
  await expect(page).toHaveURL(/understand$/)
})

test('visitors are sent to the sign-in page', async ({ page }) => {
  await page.goto('/analytics')
  await expect(page).toHaveURL(/login$/)
})

test('the visualizer plays and steps', async ({ page }) => {
  await register(page)
  await page.goto('/visualizer?algorithm=binary-search')
  await page.getByLabel('Numbers').fill('9 1 5')
  await page.getByLabel('Target').fill('9')
  await page.getByRole('button', { name: 'Use these numbers' }).click()
  await expect(page.getByText('Your numbers were sorted first')).toBeVisible()
  await page.getByRole('button', { name: 'Next step' }).click()
  await expect(page.getByText(/Step 2 of/)).toBeVisible()
  await page.getByRole('button', { name: 'Play' }).click()
  await expect(page.getByText('Found at position 2.')).toBeVisible()
})
