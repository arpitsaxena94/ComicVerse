# ComicVerse Razorpay setup (test first)

The project contains server-created Razorpay Orders, server-side HMAC signature verification,
a server-side payment status/amount/order/currency check, signed webhook processing, and
account-bound paid-library downloads.

## 1. Configure Razorpay test keys

In the Razorpay Dashboard, switch to **Test Mode** and copy the Key ID and Key Secret.
Never put the Key Secret in HTML, JavaScript, GitHub, or a public environment variable.

For local PowerShell (same terminal used to run Spring Boot):

```powershell
$env:RAZORPAY_KEY_ID="rzp_test_your_key_id"
$env:RAZORPAY_KEY_SECRET="your_test_key_secret"
$env:RAZORPAY_WEBHOOK_SECRET="your_webhook_secret"
mvn clean spring-boot:run
```

Use the exact keys from your own Razorpay account. Do not use the sample text above as credentials.

## 2. Configure webhook

For local testing, Razorpay needs a publicly reachable HTTPS URL. Deploy the backend first, then
in Razorpay Dashboard > Account & Settings > Webhooks, add:

`https://YOUR-RENDER-SERVICE.onrender.com/api/webhooks/razorpay`

Set the webhook secret to the same value as `RAZORPAY_WEBHOOK_SECRET`.
Subscribe to at least the `payment.captured` event.

The webhook verifies `X-Razorpay-Signature` and checks that the payment matches the saved
ComicVerse order, expected amount and INR currency before marking a purchase as PAID.

## 3. Render environment variables

Set these in Render > Service > Environment:

- `RAZORPAY_KEY_ID` = your Razorpay Test Mode Key ID
- `RAZORPAY_KEY_SECRET` = your Razorpay Test Mode Key Secret
- `RAZORPAY_WEBHOOK_SECRET` = the webhook secret you created
- `COOKIE_SECURE` = `true`
- `ADMIN_USERNAME` = your chosen admin username
- `ADMIN_PASSWORD` = a long unique password
- `DB_URL` = JDBC URL for your production MySQL database
- `DB_USER` = production database username
- `DB_PASSWORD` = production database password
- `STORAGE_PATH` = mounted persistent disk path, e.g. `/var/data/comicverse-books`

Attach a Render persistent disk at the same path used by `STORAGE_PATH`, otherwise uploaded
PDF/EPUB files may disappear when the service restarts or redeploys.

## 4. Test purchase flow

1. Keep Razorpay in Test Mode.
2. Start the Spring Boot app and sign in using a CUSTOMER account (not the admin account).
3. Make sure a comic has a PDF and/or EPUB uploaded from the admin dashboard.
4. Click **Get digital** / **Buy digital copy**.
5. Complete checkout using a Razorpay test payment method shown in your Razorpay test account/docs.
6. The backend verifies the checkout signature and fetches the payment from Razorpay to confirm
   captured status, exact order ID, amount and INR currency.
7. The book appears in My Library only after the purchase is marked PAID.
8. Verify PDF/EPUB downloads require the same signed-in customer account that purchased the book.

## Important

- The actual payment cannot be run or confirmed until you add your own Razorpay credentials and
  deploy the service with a reachable HTTPS webhook URL.
- Do not share Key Secret or webhook secret in chat or commit them to GitHub.
- Switch to Live Mode only after successful end-to-end Test Mode verification.
- Razorpay account activation, KYC, payment methods and settlement eligibility are controlled by Razorpay.
