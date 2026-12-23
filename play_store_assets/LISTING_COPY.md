# QuickBill — Google Play Launch Kit

**App Name (max 30 chars):** `QuickBill`
**Package Name:** `com.aistudio.quickbill.krmvtz`
**Category:** Business
**Tags / Keywords:** handyman, estimates, invoices, contractor, quotes, receipts, mileage

---

## Store Listing Copy

### Short Description (79 / 80 chars)
Fast handyman bids, homeowner e-signatures, job photos, receipts & tax exports.

### Full Description
QuickBill helps independent handymen and small home remodelers win more bids on site, look like a pro, and keep clean tax records—all without cluttered contractor software or ads.

**Quote & Close Before Leaving the Driveway**
- Build itemized repair and small reno bids in seconds with built-in service packs (Drywall, Bath/Plumbing, TV & Installs, Flooring, Carpentry, Kitchen & Exterior).
- Dial in profit margins with the live Bid Calculator (hourly rate, hours, trip fee, materials & buffer).
- Suggest 30–50% materials deposits automatically so you never fund supplies out of pocket.

**Look Sharp with Branded PDFs & E-Signatures**
- Add your custom business logo, phone, email, and payment handle (Venmo, PayPal, Zelle, Check).
- Capture homeowner approval right on screen with touch e-signature embedded directly on your quote PDF.
- Attach organized Before & After jobsite photos cleanly onto Page 2 of your PDFs.

**Turn Leads Into Booked Work**
- Track homeowner inquiries across New → Quoted → Won/Lost.
- One-tap follow-up message scripts and instant Lead-to-Quote conversion.

**Know Your Real Profit at Tax Time**
- Log material receipts, fuel, tools, and business mileage trips linked to jobs.
- Export clean, tax-year CSV reports combining quotes, invoices, receipts, mileage, and totals.

**QuickBill Pro (Optional Subscription)**
- Start free with up to 3 active documents.
- Upgrade to **QuickBill Pro** (`$12.99/mo` or `$99/yr`, localized by Google Play) for unlimited active quotes & invoices and full business workflows.
- Subscriptions renew automatically unless canceled at least 24 hours before renewal in Google Play Store settings.

**Private & Zero Ads**
- Synced privately to your Google account with strict owner-only cloud security.
- Zero third-party ads, zero tracking IDs, and instant in-app account deletion.

### Initial Release Notes (`v1.0`)
Welcome to QuickBill! Create itemized handyman & small reno bids, collect deposit schedules and homeowner e-signatures, attach Before/After job photos on PDFs, track leads, log receipts and business mileage, and export tax-year CSV reports.

---

## Google Play Subscriptions to Create

Under **Monetize → Subscriptions**, create two active subscriptions:

| Product ID | Suggested Price | Base Plan Billing Period |
|---|---|---|
| `quickbill_pro_monthly` | `$12.99 USD` | Monthly (auto-renewing) |
| `quickbill_pro_annual` | `$99.00 USD` | Yearly (auto-renewing) |

*(Exact product IDs must match `PlayBillingManager.kt` character-for-character.)*

---

## Data Safety Form Answers (Exact Match to App Behavior)

- **Does your app collect or share any of the required user data types?** `Yes`
- **Is all user data encrypted in transit?** `Yes` (HTTPS / Firebase TLS)
- **Do you provide a way for users to request that their data is deleted?** `Yes`
  - **Delete account URL:** `https://helpful-heliotrope-c5a630.netlify.app/delete-account.html`
- **Privacy policy URL:** `https://helpful-heliotrope-c5a630.netlify.app/privacy-policy.html`
- **Terms of service URL:** `https://helpful-heliotrope-c5a630.netlify.app/terms-of-service.html`
- **Data types collected (all NOT shared with third parties, NOT used for ads):**
  - **Personal info → Name & Email address:** Collected, Required (App functionality, Account management; Google Sign-In)
  - **Personal info → User IDs:** Collected, Required (App functionality, Account management)
  - **Financial info → Other financial info:** Collected, Optional (Quotes, invoices, job receipts & mileage logs entered by the user; App functionality)
  - **Photos and videos → Photos:** **Not collected off-device** (selected via Android Photo Picker and stored locally in private app storage only until user chooses to share/export)
- **Contains ads?** `No`
- **Target audience:** `18+` (business utility app)

---

## Ready-to-Use Graphics in This Folder
- `play_store_icon_512x512.png` — Exact 512×512 opaque PNG for Play Console App Icon
- `feature_graphic_1024x500.png` — Exact 1024×500 PNG for Play Console Feature Graphic
- `privacy-policy.html` — Ready to host publicly on GitHub Pages / Netlify / Google Sites
- `terms-of-service.html` — Ready to host publicly
- `delete-account.html` — Ready to host publicly (required URL for Data Safety form)

## Final Manual Steps You Need to Do in Play Console & Firebase
1. Upload `privacy-policy.html`, `terms-of-service.html`, and `delete-account.html` to free HTTPS hosting (e.g., GitHub Pages or Netlify Drop).
2. Paste those live `https://` URLs into **Play Console** AND into `app/src/main/res/values/strings.xml` (`privacy_policy_url` and `terms_of_service_url`).
3. Use the **Publish** panel in AI Studio to export your signed `.aab` bundle for `com.aistudio.quickbill.krmvtz`.
4. Upload the `.aab` to **Internal Testing**, upload the graphics above, paste the copy & Data Safety answers above, and activate `quickbill_pro_monthly` & `quickbill_pro_annual`.
5. Copy **SHA-1** and **SHA-256** from **Play Console → Setup → App Integrity → Play App Signing** and add them to your Firebase project (`gen-lang-client-0098182491`) Android app settings so Google Sign-In works in the Play Store build.
6. Take 4–6 phone screenshots from your running app (Home, Bids/PDF, Leads, Costs, Toolbox), upload them to the Store Listing, test via Internal Testing + License Tester, then roll out to Production.
