# ComicVerse — Render + Neon + Razorpay

## Included
- Existing storefront retained; customer account registration/login and My Library added.
- Neon PostgreSQL configuration (PostgreSQL driver replaces MySQL driver).
- Razorpay Orders API on server, HMAC-SHA256 signature verification before unlocking a book.
- Paid account library with authenticated PDF/EPUB downloads.
- Admin session login; admin product/order APIs protected; admin upload endpoint for PDF/EPUB.
- Dockerfile and Render Blueprint.

## Important production notes
1. Create a Neon PostgreSQL database. Copy its pooled or direct connection details and set:
   - `DB_URL=jdbc:postgresql://HOST/DB?sslmode=require`
   - `DB_USER=...`
   - `DB_PASSWORD=...`
2. Render Blueprint creates a web service with a persistent disk for digital book files. The persistent disk requires a paid Render service plan. Do not remove the disk unless book storage is moved to private object storage.
3. Set strong secrets in Render Environment:
   - `ADMIN_USERNAME` (e.g. admin)
   - `ADMIN_PASSWORD` (long unique password; never commit it)
   - `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`
   - `RAZORPAY_WEBHOOK_SECRET` (reserve for webhook setup)
   - `APP_BASE_URL=https://YOUR-SERVICE.onrender.com`
   - `STORAGE_PATH=/var/data`
4. Razorpay: activate your merchant account and use Test Mode keys first. Enable webhook events `payment.captured` and `order.paid`. The checkout flow verifies the payment signature server-side before access is granted. Set the Razorpay webhook URL to `https://YOUR-SERVICE.onrender.com/api/webhooks/razorpay`, use the same secret in `RAZORPAY_WEBHOOK_SECRET`, and subscribe to `payment.captured`. The webhook signature is verified before processing.
5. Push this project folder to a GitHub repository. In Render choose New > Blueprint and connect the repo. Review the service/disk and environment settings, then deploy.
6. Use `mvn -DskipTests package` locally or Render Docker build to build. The service listens on Render's `PORT`.

## API outline
- `POST /api/auth/register` `{name,email,password}`
- `POST /api/auth/login` `{email,password}`
- `GET /api/auth/me`; `POST /api/auth/logout`
- `POST /api/payments/create-order` `{productId}` (customer session required)
- `POST /api/payments/verify` Razorpay callback payload (customer session required)
- `GET /api/payments/my-library` (customer session required)
- `GET /api/downloads/{productId}/pdf|epub` (paid customer session required)
- `POST /api/admin/books/{productId}/files` multipart fields `pdf` and/or `epub` (admin session required)

## Admin usage
1. Login using the admin username/password from Render environment variables.
2. Add a comic using the existing admin dashboard.
3. Upload its PDF and/or EPUB in the Add Comic form. The files are stored on the Render persistent disk and are only downloadable by customers with a verified paid purchase.

## Migration from MySQL
This version switches the app's active database to PostgreSQL. Hibernate creates/updates the PostgreSQL schema; it does **not** copy old MySQL rows. If your MySQL database contains products/orders that must be retained, export/import those records separately after matching the PostgreSQL schema. Back up MySQL before any migration.

## Verification limitations
This package was source-edited in the current environment. Maven is not installed here, so a fresh compile and live Razorpay/Neon/Render test have not been performed. No credentials or cloud accounts were supplied; deployment and real payment activation still require your own account actions and secrets.
