# Kharcha Paani privacy policy

Last updated 19 November 2026.

Kharcha Paani is an app for tracking what you spend and splitting it with friends. It's made and
run by Vaibhav Chauhan ("we", "us"). This page says what the app collects, why, who else handles it,
and what you can do about it. It's written to be read, not skimmed past. If anything here is unclear,
write to **vaibhav.alt.chauhan@gmail.com**.

Kharcha Paani is for people who are **18 or older**. Please don't use it if you're younger.

## What the app collects, and why

**Using Kharcha Paani without an account.** You can use the app without signing in. Everything you log
stays on your phone only; nothing is sent to our servers, and shared groups are unavailable. You can
export a backup of your local records at any time. If you later sign in with Google, your offline data
remains stored locally in its own separate offline profile on this device.

**Your account.** When you sign in with Google, we receive your name, your email address and the link to
your Google profile picture, and keep them with your account so you can sign in again and so your
friends in shared groups can see who you are. We never see your Google password.

**Your profile.** The name, emoji and colour you choose, and your UPI ID if you add one. People you
share a group with can see these, so they know who paid and can pay you back by UPI.

**What you log.** Expenses and income (amount, category, merchant or title, payment method, date,
note), splits, IOUs, settlements and the groups you create or join. These are stored on your phone
and, so they're safe if you lose it and so your groups stay in step, in your account in the cloud.

**Bill photos.** When you attach a photo of a bill, the app re-encodes it on your phone, removing all
EXIF metadata (such as GPS location, camera model and timestamps). When you are signed in, new cloud
copies are compressed to at most 200 KB and backed up to your account, up to 50 cloud photos. If your
account is full, new photos stay on your phone until there is room. On a split in a shared group,
members of that split can see the backed-up bill photo
unless you turn off "Share bill photos" in Settings. Deleting the expense, replacing or removing the
photo, or deleting your account deletes the cloud copy.

**Friends who aren't on the app.** When you split with someone who doesn't use Kharcha Paani, the
name you gave them and what you split with them are stored in your account, visible only to you.

**Splitting a bill by items.** When you split a bill by who had what and share its link, the bill's
items and prices, its total, your first name and the first name each person types are kept on our
server, so everyone picks from the same bill. Anyone who has the link can see that bill and tick
items on it, so send it only to the people who were there. No photo of the bill, phone number or
account is part of it. The link works for 24 hours. The bill is deleted from our server when you save
or close the expense, and otherwise after the link has stopped working, the next time anyone shares
a bill. If you open such a link yourself, the name you type and what you tick are kept the same way,
and your browser alone remembers which name was yours.

**What stays on your phone only.** When you use the app without an account, everything stays on your
phone only. When signed in, your subscriptions list, custom categories, daily reminder settings and
notification choices remain on your phone only. A backup file you export ("Export everything") contains
your complete ledger, settings and bill photos saved directly to your device; where you store or share
that file is up to you.

**Signing out and removing data.** When you sign out of an account, you can choose whether to keep your
synced data on the phone or remove it (its ledger, downloaded bill photos, and settings). The app offers
data removal only after all pending local changes have finished syncing, so nothing in your cloud
account is lost.

**The microphone.** Only when you tap the mic button to say an entry, and only while the listening
bar is on screen. If you've accepted the AI notice and you're online, the app records what you say
(up to 30 seconds) in the phone's memory and sends that audio, once, through our
server to Sarvam AI, which turns it into text (or to Google Gemini if Sarvam cannot), and hands back the entry. The recording is not saved on your phone, and we
don't keep it. Otherwise (offline, or before you've accepted the notice) your phone's own speech
service turns your words into text and the app receives only the text. You can always type instead,
and you can refuse the microphone permission: the mic button then asks you to type instead. Before the first request the app explains why it needs the
microphone. The app never listens in the background.

**The camera.** Only when you tap Scan (to read a group invite QR code) or Bill photo (to photograph a bill),
and after the app explains why. A scanned code is read on your phone and the picture is discarded; only the invite
code is used. A bill photo is handled as described under Bill photos. The app never uses the camera in the
background.

**Android backups.** If you use Android's own backup (Google backup or a phone-to-phone transfer),
your offline records may be included in it, so they can come back when you set up a new phone. It never includes your
sign-in or your bill photos. You control Android backup in your phone's settings.

**Things we don't collect.** We don't read your SMS, contacts, location or device files, and the app
asks for no permission to do so. Photos and PDFs reach the app only when you explicitly pick or share
them. There are no ads and no ad tracking.

## Who else handles your data

We use a small number of services to run the app. Each one handles your data only to do its job for
us.

- **Supabase** stores your account, database records (profile, entries, groups, settlements), and
  cloud bill photo backups. Our Supabase project is hosted in **Tokyo, Japan** (AWS region ap-northeast-1).
  Data is sent over encrypted connections, and access rules ensure each person reads only their own
  data and the groups and shared splits they belong to.
- **Groq** processes typed quick-add lines through our proxy to quickly extract amounts and details.
  By default Groq does not keep what it processes for inference. It may keep logs of requests for up to 30 days, in
  the United States, only to troubleshoot failures or investigate abuse (see Groq's data documentation at
  console.groq.com/docs/your-data).
- **Sarvam AI** (India) turns a spoken entry into text: the short voice clip is sent through our proxy
  and Sarvam returns the words, which are then read like a typed line. See Sarvam's privacy policy at
  sarvam.ai for how long it keeps what it receives. If Sarvam cannot answer, Gemini hears the clip instead.
- **Google Gemini** reads what you choose to have read: a spoken voice clip when Sarvam cannot, a bill photo, a bank or UPI statement, or spending summaries behind an
  Insights question or trip read. That's how the app fills in amounts for you. **While Kharcha Paani
  is free it uses Gemini's free tier, so Google may use what's sent to improve its products, and
  Google's reviewers may see it.** The app tells you this once, before the first time anything is sent,
  and you can always type entries yourself instead: everything else works the same. You can also turn
  off AI entirely in Settings. What Gemini reads is never shown to other users.
- **Friends by QR.** If you add someone by their QR code or friend link, our server records that the two of
  you are friends, so either of you can add the other to a group you are in. Either of you can unlink, and
  it is deleted with your account.
- **Google Sign-In** confirms who you are when you sign in.
- **Firebase Crashlytics** (Google) receives a report when the app crashes or hits a serious error:
  what went wrong in the code, the app version and the phone model and Android version. It never
  includes your amounts, names, notes or documents. You can turn crash reports off in the app under
  Help & about.

**Your friends.** In a shared group, the other members see your profile (name, emoji, colour, UPI ID
if you added one), group expenses, splits, payments, and bill photos (unless photo sharing is turned
off). When you send an "ask to pay" message, you send it yourself, through WhatsApp or whichever app
you pick; we don't send anything to your friends on your behalf.

**We never sell your data**, and we don't share it with anyone for advertising.

## How long we keep it

Your data stays in your account while you have one. When you delete your account, everything of
yours is removed from our systems straight away (including personal entries, private splits, and cloud
bill photos), except what's needed to keep your groups' history correct for the other members (see
below), and copies in Supabase's backups, which are overwritten within 30 days.

## Deleting your account

You can delete your account in the app (account sheet → Delete my account) or, if you no longer have
the app, by following the steps at the account deletion page linked from the app's store listing.

When you delete your account:
- Your personal entries, private splits, friends who aren't on the app, cloud bill photos, and your
  profile details (email, UPI ID, picture, emoji, colour) are deleted, and you can't sign in to that
  account again.
- Shared expenses and payments stay in your groups, because your groupmates' balances depend on
  them. On those, you choose how you appear: **under your name as it is now**, or as **"Former
  member"**. If you don't choose, it's "Former member". A kept name is only the name, nothing else
  about you.
- Groups you created pass to the member who has been in them longest; a group with nobody left is
  deleted.
- Data on your phone is deleted when the app is removed, when you choose to remove data at sign-out,
  or when you delete the account from it.

## Your choices and rights

Under India's Digital Personal Data Protection Act, 2023, you can ask us what personal data we hold
about you, ask us to correct or delete it, and withdraw your consent. In the app you can:
- correct your profile at any time;
- type entries yourself instead of having them read by Gemini;
- turn off crash reports, and choose which notifications you get;
- delete your account and its data.

For anything else, including a complaint (a grievance), write to our grievance contact:

**Vaibhav Chauhan**, vaibhav.alt.chauhan@gmail.com

We reply within **90 days**, and usually much sooner. If you're not satisfied with our answer, you
can complain to the Data Protection Board of India.

## Security

Your data travels over encrypted connections and is stored with the access rules described above.
No system is perfectly secure; if something happens that puts your data at risk, we'll tell you and
the Data Protection Board as the law requires.

## Changes to this policy

If we change how the app uses your data, we'll update this page and its date, and tell you in the app
before the change takes effect when it matters to you.
