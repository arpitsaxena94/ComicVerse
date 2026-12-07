# ComicVerse: Expanded Categories + PWA

## Catalogue categories
The storefront category filter, Admin catalogue filter and Add/Edit Comic form now support:
- Comic
- Short Story
- Novel
- Manga
- Graphic Novel
- Light Novel
- Webtoon
- Children's Book
- Poetry
- Superhero
- Fantasy
- Classic
- Other

Existing catalogue records keep their existing category values. New entries default to `Comic`.
Category is stored in the existing `products.category` string field, so no database migration is required.

## PWA files
- `manifest.webmanifest`: install metadata, app name, theme and icons
- `sw.js`: app-shell cache and offline navigation fallback
- `icons/icon-192.png` and `icons/icon-512.png`: install icons
- `app.js`: service-worker registration and install prompt handling

The service worker deliberately does not cache `/api/` responses, so login, customer data, admin data, purchases and payments are not stored in the offline cache. The PWA shell can open offline, but catalogue loading, sign-in, Razorpay checkout and digital downloads require an internet connection.

## Run locally
```powershell
mvn clean spring-boot:run
```
Open `http://localhost:8080` in Chrome. Service workers are supported on localhost.

## Install
- Android / desktop Chrome: open ComicVerse over HTTPS, then use the browser's Install app option or the in-page Install App button when Chrome offers it.
- iPhone / iPad Safari: Share > Add to Home Screen.

## Render deployment
PWA installation requires HTTPS. Render's standard public service URL uses HTTPS. Ensure the static files are included in the deployed Spring Boot artifact and redeploy after pushing the update. After deployment, open the site once online so the service worker can cache the app shell.

## Updating cached frontend files
The service worker cache name is versioned (`comicverse-shell-v2`). Increment the version in `sw.js` whenever you make a later static frontend release.
