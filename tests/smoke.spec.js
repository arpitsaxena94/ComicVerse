const { test, expect } = require('@playwright/test');

test('homepage opens and renders the ComicVerse store', async ({ page }) => {
  const response = await page.goto('/');
  expect(response, 'homepage should return a response').not.toBeNull();
  expect(response.status(), 'homepage HTTP status').toBe(200);
  await expect(page).toHaveTitle(/ComicVerse/i);
  await expect(page.locator('#products')).toBeVisible();
});

test('products API returns a valid catalogue', async ({ request }) => {
  const response = await request.get('/api/products');
  expect(response.status(), 'GET /api/products should succeed').toBe(200);

  const products = await response.json();
  expect(Array.isArray(products), 'catalogue response should be an array').toBeTruthy();

  for (const product of products) {
    expect(product.id, 'each product should have an id').toBeTruthy();
    expect(product.title, 'each product should have a title').toBeTruthy();
  }
});

test('store finishes loading and matches the catalogue response', async ({ page, request }) => {
  const apiResponse = await request.get('/api/products');
  expect(apiResponse.status()).toBe(200);
  const products = await apiResponse.json();

  await page.goto('/');
  await expect(page.locator('#products')).not.toContainText('Loading comics…');

  if (products.length) {
    await expect(page.locator('#products .comic-card')).toHaveCount(products.length);
  } else {
    await expect(page.locator('#products')).toContainText(/No comics match|No comics/i);
  }
});

test('every catalogue cover URL returns an image', async ({ request }) => {
  const response = await request.get('/api/products');
  expect(response.status()).toBe(200);
  const products = await response.json();
  const covers = products.filter(p => p.coverImageUrl);

  for (const product of covers) {
    const coverResponse = await request.get(product.coverImageUrl);
    expect(
      coverResponse.status(),
      `cover for "${product.title}" should load: ${product.coverImageUrl}`
    ).toBe(200);
    expect(
      coverResponse.headers()['content-type'] || '',
      `cover for "${product.title}" should have an image content-type`
    ).toMatch(/^image\//i);
  }
});
