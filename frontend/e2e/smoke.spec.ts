import { expect, test } from "@playwright/test";

test("home shows the hero and feature cards", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByRole("heading", { name: /Track diseases across the world/i })).toBeVisible();
  await expect(page.getByRole("link", { name: "World map" })).toBeVisible();
});

test("outbreak feed page renders", async ({ page }) => {
  await page.goto("/outbreaks");
  await expect(page.getByRole("heading", { name: "Outbreak feed" })).toBeVisible();
});

test("trends page renders", async ({ page }) => {
  await page.goto("/trends");
  await expect(page.getByRole("heading", { name: "Trends" })).toBeVisible();
});

test("map page renders", async ({ page }) => {
  await page.goto("/map");
  await expect(page.getByRole("heading", { name: "World map" })).toBeVisible();
});
