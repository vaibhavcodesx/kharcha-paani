# Design: a fast mic

Written 2026-12-22 by Claude (Lead).
Status: proposed. Waiting for the owner's clip test (step 1) before any provider is switched on.

## Problem

Logging an expense is slow enough that people skip it. Speaking is the fastest way in, if the words
(Hindi, English or both) are right and the answer comes back at once.

## Today

Online, with the AI accepted, the app records the clip and sends the audio to Gemini, which hears and
reads it in one step. Offline or with AI off, Android's recogniser shows the words live and the typed
path takes over.

## Choices (prices and limits read from the providers' own pages on 2026-12-22)

| Option | Cost | Note |
|---|---|---|
| Sarvam `saaras:v4` | ₹0.49 a minute, ₹100 free at signup | Built for Indian languages and code-mixing; takes up to 50 names to listen for; 30 s clips |
| Groq `whisper-large-v3-turbo` | $0.04 an hour, billed 10 s minimum | Very cheap and fast; the published base limit is 10 a minute and 100 a day for the whole account |
| Gemini audio (today) | Free tier | One call; Google may use what is sent while it is free |
| Android recogniser | Free | Words appear while you speak; accuracy on Hinglish varies by phone |
| Wispr Flow API | Not published | A third-party report says new API customers are not being taken; not pursued |

No independent benchmark ranks these on Hinglish, and nobody's numbers are about this app's sentences.

## Measured once

2026-12-22, from the owner's laptop, 8 synthetic English clips (not Hinglish, not a phone, not through
the proxy):

- Groq Whisper turbo: 1.1 to 1.5 s for a transcript. It wrote "six forty" as `6.40` and "Ankit" as
  "Unket" (Ankit wasn't in the name hint). A money app can't take the first.
- Gemini flash-lite: 2.4 to 3.2 s for a transcript, all eight right.
- Sarvam: not measured, no key yet.

So Whisper is out as the default, and the open question is whether Sarvam is fast and right enough.

## Decision proposed

1. **Test on real speech first:** `tools/ai-bench/voice.py` runs the owner's own clips through the
   three services and prints what each heard and how long it took.
2. **If Sarvam clearly wins:** the proxy transcribes with Sarvam, then the fast text model reads the
   transcript into entries, falling back to today's Gemini audio read on any failure. The app does not
   change how it records.
3. **Separately, offer an instant mode:** a setting that uses Android's recogniser even when online, so
   words appear as they are said.

## Before step 2 can ship

- A Sarvam account and `SARVAM_API_KEY` in Supabase secrets (owner).
- Sarvam's training and retention settings checked in that account. Public sources disagree on whether
  API audio is used for training by default.
- The AI notice, privacy policy and Play data safety answers name Sarvam. Voice goes to Sarvam only
  from app versions whose notice says so, so the proxy must check what the app declares.
- Server cap: the daily AI read limit already covers voice; no new table.

## Not doing

Streaming recognition. It needs a live connection through the proxy and only saves the last second.
