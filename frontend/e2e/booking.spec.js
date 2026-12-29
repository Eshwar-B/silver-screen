import { expect, test } from '@playwright/test';

test('a new visitor books a seat, pays, gets the ticket and cancels', async ({ page }) => {
  const email = `browser-test-${Date.now()}@example.com`;

  await test.step('choose a movie and a time without an account', async () => {
    await page.goto('/shows');
    await page.locator('.show-item .showtime').first().click();
    await expect(page).toHaveURL(/\/login/);
  });

  await test.step('create an account and come back to the seats', async () => {
    await page.getByRole('link', { name: 'Create an account' }).click();
    await page.getByLabel('Full name').fill('Browser Test');
    await page.getByLabel('Email').fill(email);
    await page.getByLabel('Password').fill('only-for-this-test');
    await page.getByRole('main').getByRole('button', { name: 'Create account' }).click();
    await expect(page).toHaveURL(/\/shows\/\d+\/seats/);
  });

  const seat = page.getByRole('button', { name: /^Seat / }).last(); // the last row is the cheapest
  const name = (await seat.getAttribute('aria-label')).match(/^Seat (\w+)/)[1];

  await test.step('hold a seat', async () => {
    await seat.click();
    await page.getByRole('button', { name: 'Continue to payment' }).click();
    await expect(page.getByRole('timer')).toHaveText(/^(10:00|9:\d\d)$/);
  });

  await test.step('pay and download the ticket', async () => {
    await page.getByRole('radio', { name: 'Card' }).check();
    await page.getByRole('button', { name: /^Pay ₹/ }).click();
    await expect(page.getByRole('heading', { name: "You're booked" })).toBeVisible();
    await expect(page.getByLabel('Your ticket')).toContainText(name);
    const download = page.waitForEvent('download');
    await page.getByRole('button', { name: 'Download PDF' }).click();
    expect((await download).suggestedFilename()).toMatch(/^ticket-.+\.pdf$/);
  });

  await test.step('the seat is sold for everyone else', async () => {
    await page.goBack();
    await expect(page.getByRole('img', { name: `Seat ${name}, sold` })).toBeVisible();
  });

  await test.step('cancel the booking', async () => {
    await page.goto('/my-bookings');
    await page.getByRole('button', { name: 'Cancel booking' }).click();
    await page.getByRole('button', { name: 'Yes, cancel it' }).click();
    await expect(page.getByText('Cancelled', { exact: true })).toBeVisible();
    await expect(page.getByText(/Your money is on its way back|Refunded/)).toBeVisible();
  });
});
