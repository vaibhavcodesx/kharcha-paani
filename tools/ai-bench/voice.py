"""Which speech-to-text understands *your* Hinglish, and how fast?

    python tools/ai-bench/voice.py C:/path/to/your/clips

Record 5 to 10 short clips (under 30 seconds) the way you would really say an expense, put them in one
folder, and run this. Each clip goes to every service whose key is set; the transcripts and the time
each took are printed and written to results/voice-compare.md.

Keys come only from %USERPROFILE%/.kharcha-paani/ai-keys.env (SARVAM_API_KEY, GROQ_API_KEY,
GEMINI_API_KEY). They are sent as headers, never in a URL, and never printed. The clips are sent to
those services, so say nothing in them you wouldn't want a provider to keep.
"""
import base64
import json
import os
import sys
import time

import requests

from bench import GEMINI, GROQ, HERE, TIMEOUT, keys

SARVAM = "https://api.sarvam.ai/speech-to-text"
# Names the recogniser should expect. Put your own friends' first names here.
NAMES = ["Aryan", "Meena", "Rohan", "Neha"]
MIME = {".wav": "audio/wav", ".mp3": "audio/mpeg", ".m4a": "audio/mp4", ".aac": "audio/aac",
        ".ogg": "audio/ogg", ".opus": "audio/ogg", ".flac": "audio/flac"}


def sarvam(key, path, mime):
    with open(path, "rb") as clip:
        reply = requests.post(SARVAM, headers={"api-subscription-key": key},
                              files={"file": (os.path.basename(path), clip, mime)},
                              data={"model": "saaras:v4", "mode": "codemix", "language_code": "unknown",
                                    "keyterms": json.dumps(NAMES)},
                              timeout=TIMEOUT)
    reply.raise_for_status()
    return reply.json()["transcript"]


def groq(key, path, mime):
    with open(path, "rb") as clip:
        reply = requests.post(f"{GROQ}/audio/transcriptions", headers={"Authorization": f"Bearer {key}"},
                              files={"file": (os.path.basename(path), clip, mime)},
                              data={"model": "whisper-large-v3-turbo",
                                    "prompt": "An expense in Hinglish. Friends: " + ", ".join(NAMES) + "."},
                              timeout=TIMEOUT)
    reply.raise_for_status()
    return reply.json()["text"]


def gemini(key, path, mime):
    with open(path, "rb") as clip:
        data = base64.b64encode(clip.read()).decode()
    body = {"contents": [{"parts": [
        {"text": "Write down exactly what is said, in Latin script. Friends: " + ", ".join(NAMES) + "."},
        {"inlineData": {"mimeType": mime, "data": data}},
    ]}]}
    reply = requests.post(f"{GEMINI}/models/gemini-3.1-flash-lite:generateContent",
                          headers={"x-goog-api-key": key}, json=body, timeout=TIMEOUT)
    reply.raise_for_status()
    return reply.json()["candidates"][0]["content"]["parts"][0]["text"]


SERVICES = [("Sarvam saaras:v4", "SARVAM_API_KEY", sarvam),
            ("Groq whisper turbo", "GROQ_API_KEY", groq),
            ("Gemini flash-lite", "GEMINI_API_KEY", gemini)]


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) != 2 or not os.path.isdir(sys.argv[1]):
        sys.exit("Usage: python tools/ai-bench/voice.py <folder with your clips>")
    folder = sys.argv[1]
    clips = sorted(f for f in os.listdir(folder) if os.path.splitext(f)[1].lower() in MIME)
    if not clips:
        sys.exit(f"No audio in {folder}. Use one of: {', '.join(MIME)}")
    found = keys()
    services = [(name, found[key], call) for name, key, call in SERVICES if key in found]
    if not services:
        sys.exit("No keys found. Add SARVAM_API_KEY, GROQ_API_KEY or GEMINI_API_KEY to "
                 "%USERPROFILE%/.kharcha-paani/ai-keys.env")

    rows = ["| Clip | Service | Seconds | Heard |", "|---|---|---|---|"]
    for clip in clips:
        path = os.path.join(folder, clip)
        mime = MIME[os.path.splitext(clip)[1].lower()]
        for name, key, call in services:
            start = time.perf_counter()
            try:
                heard = " ".join(call(key, path, mime).split())
            except requests.HTTPError as e:
                heard = f"failed: HTTP {e.response.status_code}"
            except (requests.RequestException, KeyError, IndexError, ValueError) as e:
                heard = f"failed: {type(e).__name__}"
            rows.append(f"| {clip} | {name} | {time.perf_counter() - start:.2f} | {heard.replace('|', '/')} |")
            print(rows[-1])

    results = os.path.join(HERE, "results")
    os.makedirs(results, exist_ok=True)
    with open(os.path.join(results, "voice-compare.md"), "w", encoding="utf-8") as out:
        out.write("\n".join(rows) + "\n")
    print(f"\nSaved to {os.path.join(results, 'voice-compare.md')}")


if __name__ == "__main__":
    main()
