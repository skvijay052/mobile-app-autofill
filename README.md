# QuickFill — unofficial TTD booking assistant (prototype)
Android 8+ (API 26). Not affiliated with TTD. This application saves pilgrim details locally using Android Keystore AES-GCM encryption and fills supported empty fields only after explicit user confirmation. It does not automate login, OTP, CAPTCHA, queue, booking or payment. Use autofill only if the portal permits it.

## Download the APK
Open [GitHub Actions](https://github.com/skvijay052/mobile-app-autofill/actions), select the latest successful **Build Android APK** run for this version, then download the **mobile-autofill-debug-apk** artifact. Sign into GitHub, extract the ZIP, and open app-debug.apk on your Android phone. This is a debug build for testing only.

## Build
JDK 17, Gradle 8.9, Android SDK 35. Run gradle assembleDebug. Output: app/build/outputs/apk/debug/app-debug.apk.

## Use
Save one or more pilgrim profiles, open the official TTD website, manually navigate to the correct form, check that visible row count and order match saved profiles, tap AUTO FILL, then confirm. Review all fields before manually submitting. Delete local details when no longer needed. ID numbers are optional. No backend or exposed JavaScript bridge. External navigation is blocked; use official Chrome portal if external authentication/payment is required.

## Sri PAT form mapping (v0.2)
Based on user-provided Sri PAT HTML: fname, age, gender, photoIdType, idProofNumber. Exact labels and row counts are checked. Version 0.5 opens the Gender and Photo ID Proof menus and selects a unique matching saved choice. The ID number is filled only after the site enables it and the selected proof matches. Other booking forms may not match. Simulated tests are not live tests.

## Darshan and Seva support (v0.3)
Supports the supplied Sri PAT form and Laksha Kumkumarchana Seva HTML. Seva adds optional locally saved Gothram, Email Address, City, State, Country, Pincode, used only when the matching General Details and Gruhastha Details form is detected. One Seva ticket can show two people. Saved profiles fill the first rows in order. Enter any remaining people manually. Old encrypted profile arrays migrate on next save; package ID is unchanged from v0.2. QuickFill waits for dependent dropdowns to become available. Select any unavailable or unrecognized choice on the website. Other forms need verification.
 
## v0.7 — exact supplied Seva dropdowns
Saved Gender choices: Male, Female, Transgender. Saved Photo ID Proof choices: Aadhaar Card, Passport (older Aadhaar values migrate in the editor). Select only a uniquely matching visible list item in the current field's own dropdown_scroll menu. Never alter disabled or read-only fields directly. The form-not-found diagnostic includes recognized field names/counts only, not values. Live mobile testing still required. Other Darshan variants may have different ID options.

## v0.8 — dropdown regression correction
Prioritize the local TTD dropdown_scroll list, retaining the previous linked/role-menu behavior for compatible layouts. The Chrome regression now exercises both menu structures without weakening its assertions. No live TTD test is claimed.

## v0.9 — nested dropdown diagnosis
Recognizes single-field nested wrappers, tries normal click without pre-focusing the read-only input, and retains the existing tested menu compatibility path. Diagnostics show menu option counts and selection confirmation. The regression covers legacy, local and nested dropdown layouts. If the actual site does not expose or accept a choice, select manually; no restriction is bypassed.

## v0.10 — live menu diagnostic
Use Check dropdown on the browser toolbar, then manually open a Gender or Photo ID Proof menu. The diagnostic samples visible menus, option counts and single-field wrapper association; it reads no personal values and does not click or modify the site. Existing autofill logic remains unchanged. This is a diagnostic version, not a confirmed live selection fix.

## v0.11 — guided manual dropdown mode
The Android app now uses guided manual selection for Gender and Photo ID Proof, because repeated live mobile tests did not expose their options. The Show saved dropdown choices panel displays the saved choices for each person without displaying ID numbers. AUTO FILL TEXT / ID fills supported editable fields only if the portal permits it; after manual ID proof selection it can fill the enabled matching ID number. No menu click is attempted in this mode. The existing simulated regressions are retained and guided mode is covered by additional assertions. This is a fallback workflow, not a fix for automatic dropdown selection.

## Limitations
Authenticated live TTD form selectors and WebView login/payment have not been verified. Custom dropdowns may require manual input. Do not attempt to circumvent restrictions. This is a prototype, not audited production software. Compared with the previous Kotlin app, the package ID changes and previous saved data is not migrated; system-wide autofill and general address/email fields are not included in this safer version. Uninstall the old app if no longer needed.

## Firefox Edition v0.12 (experimental branch)
Uses Mozilla GeckoView 161 and a first-party bundled WebExtension with native messaging scoped to the active top-level official TTD session. No third-party extension code is included. Same profile editor and encrypted local storage design; separate application ID means re-enter profiles once. User must affirmatively enable ordinary dropdown selection only where allowed. If not permitted or a menu rejects the interaction, leave it manual. No queue, OTP, CAPTCHA, booking confirmation or payment automation. Build on firefox-edition with JDK17, Gradle 9.3.1, AGP 9.1.1, SDK37.0. Chrome fixture regression is not a GeckoView runtime test; authenticated portal behavior and device install remain unverified.
