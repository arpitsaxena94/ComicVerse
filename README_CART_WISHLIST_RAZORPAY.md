# ComicVerse Cart, Wishlist & Razorpay Checkout

## Added
- Wishlist and cart controls on the storefront.
- Cart and wishlist persist in the same browser using localStorage.
- Cart checkout creates one Razorpay order for the combined server-calculated total.
- Server validates customer session, product IDs, digital file availability, already-owned items and price limits.
- Razorpay signature and captured payment/order/amount/currency are verified server-side.
- On successful verification, each purchased comic is recorded as PAID and appears in My Library.

## MySQL
The project uses the existing MySQL `comicverse` database and Hibernate `ddl-auto=update`.
New `checkout_sessions` table is created automatically at startup.

## Razorpay configuration
Set these environment variables on the server (never put live secrets in frontend code):
- `RAZORPAY_KEY_ID`
- `RAZORPAY_KEY_SECRET`
- `RAZORPAY_WEBHOOK_SECRET` (if using the webhook endpoint)

For local Windows PowerShell, for the current terminal:
```powershell
$env:RAZORPAY_KEY_ID="rzp_test_xxxxxxxxxx"
$env:RAZORPAY_KEY_SECRET="your_test_secret"
$env:DB_URL="jdbc:mysql://localhost:3306/comicverse?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
$env:DB_USER="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```

Use Razorpay Test Mode keys first. Configure the same key ID/secret in the server environment. A comic must have a PDF or EPUB uploaded before checkout; purchased books unlock only after server-side payment verification.

## Notes
- Wishlist/cart are currently browser-local (same browser/device), not synchronized across devices.
- Cart is quantity 1 per digital comic because each digital title is a single library entitlement.
- Run `node --check src/main/resources/static/app.js` to validate frontend syntax.
