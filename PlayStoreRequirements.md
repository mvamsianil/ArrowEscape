# Play Store requirements: Skedarrow

What's done and what's left before Skedarrow can be published on Google Play.

**App ID:** `com.skedarrow.game` · **Current version:** 5.2.0 · **Last checked:** 2026-12-26

- `[x]` done, `[ ]` to do
- **You** = only the account owner can do it. **Dev** = work in this project.
- Items marked *(recommended)* don't block publishing.

## Your to-do list

Saved on 2026-12-25. The Play Console account is planned for **15 to 31 January 2027**, and most of the rest waits for it.

**Any time before that**
- [ ] Ask 15 to 18 people to be testers, and collect the Google account email of each
- [ ] In AdMob, under Privacy & messaging, publish the consent message for Europe
- [ ] Search your country's trademark database for Skedarrow

**15 to 31 January: Play Console**
- [ ] Buy the account (US$25) and verify your identity (section 6)
- [ ] Create the app and fill in the store listing and forms (sections 5 and 7)
- [ ] Set the website in the store listing's contact details to `https://mvamsianil.github.io`, so AdMob can find `app-ads.txt`
- [ ] Set the privacy policy link: `https://github.com/mvamsianil/SkedArrow/blob/main/PRIVACY.md`
- [ ] Upload the newest `.aab` from `releases/` and start the closed test: 12 testers for 14 days in a row (section 9)

**After Skedarrow is public on Google Play**
- [ ] In AdMob, open Apps, Skedarrow, App settings, and add the Google Play page. AdMob then reviews the app
- [ ] Wait until the app's status changes from "Requires review" to "Ready", then check both ads
- [ ] Put the Google Play link on the home page in place of "Coming to Google Play"

## The short version

| Area | Status |
|---|---|
| Game and quality | Done |
| Signing | Done, key backed up |
| Android 16 update and AAB | Done |
| Privacy policy | Done, the link has to be entered in Play Console |
| Store listing | Text and images done, the trademark check is left |
| Ads | Real ad units are in. AdMob's app status was "Requires review" on 2026-12-25 (section 8) |
| Play Console account and forms | To do |
| Closed test, 12 testers for 14 days | To do, **takes the longest** |

---

## 1. App and quality

- [x] Final name in the app, launcher and README: Skedarrow
- [x] Unique app ID `com.skedarrow.game` (permanent once published)
- [x] Back button, saved levels, auto-pause and Main menu work
- [x] Screen layout handles notches, tablets, foldables and split screen
- [x] TalkBack support and a colour-blind theme
- [x] Permissions: vibration, notifications and start with the phone for the optional reminder, and for the ads internet access and the advertising ID. No purchases or accounts
- [x] Unit tests pass (levels, saved games, timer, daily puzzle, points, win streak, ad limits, zoom, themes)
- [x] Signed release version tested on a real phone (Galaxy S24 FE)
- [x] **Dev** Privacy policy link or text inside the app (see section 4)
- [ ] **Dev** Test on Android 8, the oldest supported version *(recommended)*

## 2. Android version and build

- [x] **Dev** Target Android 16 (API 36). Google Play has required it for new apps [since 31 August 2026][target]
- [x] **Dev** Update the build tools as needed for API 36, and install the Android 16 SDK platform
- [x] **Dev** Test again with the Android 16 rules: back button, full screen, large screens (on an Android 17 emulator)
- [x] **Dev** Build a signed app bundle (`.aab`), the format Google Play uses: `releases/Skedarrow.v5.2.0-release.aab`
- [x] Version code goes up with every release
- [x] Release build is minified and not debuggable

## 3. Signing

- [x] Release key created (RSA 4096)
- [x] Key kept outside the project and ignored by Git
- [x] Release APK signed with it
- [x] **Dev** Make a backup copy of the key: `FlyArrow-key-backup.zip` in your user folder
- [x] **You** Move that copy off this computer, somewhere private. It contains the password
- [ ] **You** Choose the app signing key in Play Console [before the app reaches open testing or production][signing]:

| Option | Good | Bad |
|---|---|---|
| Google generates the key | Google keeps it safe, and a lost upload key can be reset | The app installed on your phone can't be updated from the Play Store. You'd uninstall it and lose its progress |
| Provide a copy of your own key | The Play Store version updates the app on your phone and keeps your progress | You still need to keep your own copy safe |

## 4. Privacy policy

[Required for every app][privacy], even one that collects nothing.

- [x] **Dev** Write the policy. It must name the app or developer, give a contact, and mention that progress is stored on the device and may be included in Android's own backup
- [ ] **You** Confirm the contact email. The policy uses the one already shown in the app
- [x] **Dev** Put it on a public web page: [PRIVACY.md](https://github.com/mvamsianil/SkedArrow/blob/main/PRIVACY.md) on GitHub
- [x] **Dev** Add the link or the text inside the app
- [ ] **You** Enter the link in Play Console

## 5. Store listing

Sizes are from [Google's asset rules][assets].

- [x] App icon: 512×512 PNG (`docs/icon-512.png`). Three other designs are in `docs/icons`
- [x] **Dev** Feature graphic: 1024×500 (`docs/store`)
- [x] **Dev** Phone screenshots: 8, without transparency (`docs/store`)
- [x] **Dev** At least three screenshots at 1080×1920 showing the game, so Google can recommend it *(recommended)*
- [x] **Dev** Tablet screenshots: 4 *(recommended)*
- [ ] **You** Short gameplay video on YouTube *(recommended)*
- [x] **Dev** App title, up to 30 characters. `Skedarrow: Arrow Puzzle` (all the text is in `docs/store/listing.md`)
- [x] **Dev** Short description, up to 80 characters
- [x] **Dev** Full description, up to 4,000 characters
- [ ] **You** Category: Game, Puzzle
- [x] **Dev** Search Google Play and the App Store (US) for the name. No app called Skedarrow turned up on 2026-12-23. Fly Arrow was dropped because of *Arrow Fly*, a very similar puzzle
- [ ] **You** Search your country's trademark database for Skedarrow

## 6. Play Console account

From [Google's sign-up page][account]:

- [ ] **You** Create a developer account: 18 or older, one-time fee of US$25, no prepaid cards
- [ ] **You** Verify your identity. Google may ask for a government ID and a credit card, both in your legal name
- [ ] **You** Verify an Android device with the Play Console mobile app (personal accounts)
- [ ] **You** Create the app and register `com.skedarrow.game`

## 7. Forms in Play Console

Suggested answers for the app as it is now. Check them again if you add purchases or online features.

- [ ] **You** Data safety: data is collected and shared by Google's ad library: approximate location (from the IP address), app interactions, crash logs and diagnostics, device or other IDs. For advertising, analytics and fraud prevention, encrypted in transit. Check it against [Google's list][addata]
- [ ] **You** Ads: yes
- [ ] **You** Advertising ID: yes, for advertising
- [ ] **You** App access: everything is available without signing in
- [ ] **You** Content rating questionnaire: a puzzle game with no violence, gambling, chat or user content
- [ ] **You** Target audience: choose 13 and over. The privacy policy says the game isn't directed at children under 13, and ads for children have extra rules
- [ ] **You** Any other declarations Play Console lists
- [ ] **You** Countries, and free or paid

## 8. Ads

The game shows an ad after every 3 finished games, and one when a player asks for a new life. Since 3.9.1 release builds use the real ad units.

**Status on 2026-12-26:** the ad between games loads. The ad for a new life failed up to 4.1.0, because the game asked for the format "Rewarded" and the ad unit is a "Rewarded interstitial". 4.1.1 asks for the right format, from the new unit "New Life". Phones registered as test devices get test ads from the real units, which is intended. AdMob still has to review the app through its store page, so ads for other players may be limited until the launch.

- [x] **You** Create an AdMob account, add the app, and create two ad units: a **rewarded interstitial** one (new life) and an **interstitial** one (between games)
- [x] **You** Send the app ID and both ad unit IDs to put in `gradle.properties` (see "Ads" in the README)
- [ ] **You** In AdMob, under Privacy & messaging, create the consent message for Europe
- [x] **You** Register your phone as a test device in AdMob (Settings, Test devices). Resetting the advertising ID or opting out of ads personalisation on the phone changes the ID, and it has to be entered again
- [ ] **You** Never tap real ads in your own game
- [x] **You** Publish [app-ads.txt](https://mvamsianil.github.io/app-ads.txt), in the `mvamsianil.github.io` repository
- [ ] **You** Link the app in AdMob to its Google Play page once it's published

## 9. Testing and launch

[New personal accounts][testing] (created after 13 November 2023) must run a closed test before they can publish.

- [ ] **You** Find testers. You need at least 12, so aim for 15 to 18 in case some drop out
- [ ] **You** Upload the AAB to internal testing and try it on your phone
- [ ] **You** Fix anything in Google's pre-launch report
- [ ] **You** Run the closed test with at least 12 testers opted in for **14 days in a row**
- [ ] **You** Ask testers to actually play, and note their feedback. Google asks about it
- [ ] **You** Apply for production access. The review usually takes 7 days or less
- [ ] **You** Release to production

## 10. Rules coming later

- [ ] **By April 2027:** apps must meet [Google's quality level for foldables][adaptive] and include 3 foldable screenshots, or they can't be published or updated. Games have a separate requirements page that still needs checking
- [ ] **By August 2027:** new apps and updates must target Android 17 (API 37)

---

## Suggested order

1. ~~Move the key backup off this computer.~~ Done on 2026-12-23.
2. Open the Play Console account and start finding testers, as both take time.
3. ~~Update to Android 16, add the privacy policy and build the AAB.~~ Done in 3.2.0.
4. ~~Prepare the store listing.~~ Done in 3.2.0.
5. Fill in the forms and start the closed test.
6. Apply for production and launch.

Because of the 14-day test and the review, allow **at least 3 to 4 weeks** from starting the closed test to launch.

[target]: https://support.google.com/googleplay/android-developer/answer/11926878?hl=en
[signing]: https://support.google.com/googleplay/android-developer/answer/9842756?hl=en
[privacy]: https://support.google.com/googleplay/android-developer/answer/10144311?hl=en
[assets]: https://support.google.com/googleplay/android-developer/answer/9866151?hl=en
[account]: https://support.google.com/googleplay/android-developer/answer/6112435?hl=en
[addata]: https://developers.google.com/admob/android/privacy/play-data-disclosure
[testing]: https://support.google.com/googleplay/android-developer/answer/14151465?hl=en
[adaptive]: https://developer.android.com/blog/posts/google-play-adaptive-quality-standards
