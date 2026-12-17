# Feed port: iOS → Android checklist

Reference = iOS `Shoktuk Keyboard/Feed/*.swift` (branch `feature/feed`). Android = `project/feed/*.kt` (branch `feature/feed-android`).
`[x]` done and looked at on the emulator · `[~]` done, not tried · `[ ]` not done.

## Features (behaviour)
- [x] Read the feed (For you / Following), post page, replies, replies to replies, thread parts
- [x] Sign in with Google; Apple (Custom Tab); choose a name; sign out; delete account
- [x] Post, reply, photos (up to 4), thread parts, like, copy link/text, edit (15 min), delete
- [x] Follow / unfollow, follower and following lists, follower faces on a profile
- [x] Block / unblock, blocked list, report (reasons + note + also block)
- [x] Search (live, recent searches), profile (Bitmes / Replies / Media), replies show their parent
- [x] Activity list and the new-activity dot
- [x] Profile photo (choose, remove, letters + colour)
- [x] Push notifications (FCM) and the Feed settings page (script, reading style, notifications switch)
- [x] Photo upload from the system gallery picker (posted, shows in Media tab, deleted), notification tap (follow → profile; fixed a bug when the Feed was already open), a second account liking / following (tested emulator `samhereis` ↔ iOS `shoktuk_bitik`). reply notification tap (opens the post with the new reply; test reply deleted afterwards), and a cold start (app closed) from a reply notification opens the post
- [x] Beta badge on the Feed tab and side-menu entry like iOS (red capsule; translated `beta` key, Zamanchak in Bitik) · [x] Every Old Turkic letter anywhere in the Feed is drawn in Zamanchak (the Feed's own `Text` wrapper, `FeedOldTurkicText.kt`), other letters use the normal font · [x] In Bitik mode the top-bar title, Feed tab label and badge are Zamanchak too
- [x] Dark mode on the emulator (Home, profile, Activity look right) · [ ] Tested on the real phone (POCO X3), still yours to try

## Look (page by page)
- [x] Header (round buttons, title, back), tab strip and underline, For you / Following pill
- [x] Search, Activity (title, empty state), Profile, Edit profile, Profile picture sheet, Account sheet, Compose sheet
- [x] Post page (header, Follow pill, Top / Newest row, reply pill)
- [x] Post `…` menu as a bottom sheet (grouped rows, title left + icon right, red group), with Copy link
- [x] Report as a sheet (reason card, details, also block, Send) · [x] Edit post as a sheet (opened on a fresh post, not saved)
- [x] Reply bar expand button: opens the Reply composer with the parent above and the typed text
- [~] Activity grouping: New / Today / Yesterday / Earlier, "@a and 3 more" lines, coloured badges, Follow back, chips All / Replies / Follows / Mentions (tried with real data: sections, badges, Follow back, heart + like push, Follows chip). "@a and 3 more" not tried (needs 2+ other accounts)
- [x] Pull to refresh: Home, post page, profile, Activity, follower / blocked lists
- [x] Full-size profile picture viewer (tap the picture on a profile)
- [x] Follow list rows (avatar, bold name, bio line) and Blocked list rows (Unblock with undo icon)
- [x] Sign-in card like iOS (icon, bold centred title, Apple button with the logo, Google button with the four-colour G on a white / dark fill with a thin outline, centred terms with · between links); looked at in light and dark (forced, then removed)
- [x] Choose-a-name as a full page with a card and Save pill (kept a small Sign out link as a way out)
- [x] Empty states with an icon above the words (Home, lists, search, load errors)
- [x] Dividers between posts inset 12dp each side like iOS (settings / sheet rows already inset)
- [x] Profile picture studio like iOS `FeedAvatarEditor`: the big circle is the text field (2 symbols, no spaces), 12 colours in two rows with a ring, Letters / Photo / Remove round buttons, ✓ saves at once and closes (a picked or removed photo closes it too). Typing and colour tried; not saved on the test account
- [x] Back button label is a translated string (`back` in feed.csv; the Orkhon form 𐰀𐰺𐱅𐰴𐰀 needs your review)

## Before release
- [x] Second Android Google OAuth client with the Play app-signing SHA-1 (Google Cloud project bitik-feed, "Shoktuk Bitik Android (Play app signing)", created Dec 17; SHA-1 ends …1E:17; the first Android client is the debug key; may take a few hours to take effect; test with a Play internal/closed build)
- [x] Play data-safety form filled in and saved (Dec 17): collects User IDs, Photos, App interactions, Other user-generated content, Device IDs (push token); nothing shared; encrypted in transit; delete-account and delete-data link = the privacy policy page. Shows "Ready to send for review" — goes out with the Feed release
- [~] Play content rating: new questionnaire filled in (All Other App Types, users share content, block + report + moderation, rest no) → 3+ / Everyone / PEGI 3 with "Users Interact"; the final Save on its Summary page is the owner's
- [ ] Play: public web page for account deletion (the privacy policy has the steps; Play may want a dedicated page)
- [ ] Play: send the Data safety + content rating changes for review together with the Feed build
- [ ] Push `feature/feed-android` and open the PR (needs working GitHub SSH key / `gh`)
- [ ] Test report left in D1 (post `27e6b967…`, note "android port test") — delete after OK
- [ ] Sign the emulator out of the real `shoktuk_bitik` account

## Not sure what Threads does (decide before copying)
Media tab layout · follow lists · blocked list · report reasons · edit-post · Activity grouping · empty states · Feed settings · sign-in card · choose-a-name dialog · profile picture viewer

### Looked at on the real Threads app (via Device Hub, user's iPhone)
- Media tab: a plain list of the person's posts with images, image full width under the text — same as our Media tab. Nothing to change.
- Follow lists: one sheet with two tabs, Followers and Following (each tab shows its count under the name), a search box, a Sort button on Following, rows of avatar + username + display name + a pill on the right (Follow back / Following / Unfollow / Message) + a ⋯ menu. Ours (both apps) is one page per list, rows of avatar + username + bio, no pill, no search. **Done on both apps** (Worker with `followedByMe` on the follow lists deployed, version `0cd347d9`; pill and unfollow/follow checked on iOS).
- Activity: rows are grouped ("name and N others", time, text snippet) under day headers like "Today"; filter chips All / Follows / Conversations / Mentions.
- Own-post menu (Threads): Ask Meta AI, Copy link, Save, Pin to profile, Archive, Hide like and share counts, Post options, Delete. Ours (Edit, Copy link, Copy text, Delete) already covers what the Feed has; nothing to add.
- Other people's post menu (Threads): translation, Copy link, Save, Interested / Not interested, Mute, Restrict, Block, Report. Ours has Copy link, Report, Block (no mute/restrict/save in the Feed).
- Report reasons (Threads): don't like it, bullying, self-harm, violence/hate, restricted items, nudity, scam/spam, fake account, false information. Ours (spam, harassment, hate, violence, self-harm, impersonation, other) covers the same ground; nothing to change.
- Activity (Threads): a "New" section above the day sections; ours should show the same split if it doesn't already.
