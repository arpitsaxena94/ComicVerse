# ComicVerse — Modern Admin Dashboard Update

## What changed
- Replaced the old admin prompt flow with an in-page admin sign-in modal.
- Explicitly disabled HTTP Basic and form-login authentication in Spring Security.
- Added a responsive admin sidebar with Overview, Comics, Orders, and Sales & Purchases.
- Added analytics cards and category breakdown based on persisted database records.
- Added comic create, edit, delete, search, category filtering, and PDF/EPUB upload UI.
- Kept the storefront, customer account, Razorpay checkout, and paid library/download flows.
- Added `/api/admin/analytics` and `/api/admin/purchases` endpoints.
- Product deletion is blocked if the product has purchase history, to protect paid customer entitlements.
- Product API now exposes `pdfAvailable` and `epubAvailable` booleans without exposing storage paths.

## Local run
1. Configure MySQL credentials in `src/main/resources/application.properties`.
2. Set the admin credentials using environment variables if desired:
   - `ADMIN_USERNAME`
   - `ADMIN_PASSWORD`
3. Run:
   ```powershell
   mvn clean spring-boot:run
   ```
4. Open `http://localhost:8080`.
5. Select **Admin dashboard** in the top navigation and sign in in the page modal.

## Notes
- HTTP Basic authentication is disabled. Admin APIs use the existing server-side HTTP session established by `/api/auth/login`.
- The browser must keep cookies enabled. Frontend requests send same-origin session cookies.
- Analytics are calculated from the existing products, store orders, and digital purchases tables; they are not sample numbers.
- The existing database schema is updated by Hibernate (`spring.jpa.hibernate.ddl-auto=update`).
- Razorpay requires valid server environment variables and an active Razorpay account. Use test keys for testing.
- Digital files remain stored at `app.storage.path`; configure a persistent Render disk for production.
- The project package was not compiled or live-payment-tested in this environment.
