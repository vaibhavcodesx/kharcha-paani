// Spoken quick adds: Sarvam writes down what was said (Hindi, English and Hinglish), then the typed-line
// reader takes it from there. About a second for a short clip (tools/ai-bench/voice.py).
//
// The app sends the same generateContent request with one audio part. Here that part is swapped for a
// text part holding the words, so the rest of the request (and the app's parsing) stays as it is.
// Nothing here logs the audio or the words.

export const SARVAM_URL = "https://api.sarvam.ai/speech-to-text";
export const SARVAM_MODEL = "saaras:v4";
/** Past this the request goes to Gemini with the audio instead. */
export const SARVAM_TIMEOUT_MS = 8_000;

type Json = Record<string, unknown>;

const isObject = (value: unknown): value is Json => typeof value === "object" && value !== null && !Array.isArray(value);

/** The audio part of a checked request, and where it sits. Null when there is none. */
export function findAudio(body: string): { index: number; mimeType: string; data: string } | null {
  let request: unknown;
  try {
    request = JSON.parse(body);
  } catch {
    return null;
  }
  if (!isObject(request) || !Array.isArray(request.contents) || !isObject(request.contents[0])) return null;
  const parts = request.contents[0].parts;
  if (!Array.isArray(parts)) return null;
  for (let index = 0; index < parts.length; index++) {
    const part = parts[index];
    if (!isObject(part) || !isObject(part.inlineData)) continue;
    const { mimeType, data } = part.inlineData;
    if (typeof mimeType === "string" && mimeType.startsWith("audio/") && typeof data === "string") {
      return { index, mimeType, data };
    }
  }
  return null;
}

/** [body] with the audio part at [index] replaced by the words. */
export function withTranscript(body: string, index: number, transcript: string): string {
  const request = JSON.parse(body);
  request.contents[0].parts[index] = {
    text: "The words heard in the attached audio, already written down. Use them as the line, " +
      "and repeat them unchanged as the transcript:\n" + JSON.stringify(transcript),
  };
  return JSON.stringify(request);
}

/** What was said, or null when Sarvam can't say (no key, down, slow, silence). */
export async function transcribe(
  key: string,
  mimeType: string,
  data: string,
  send: typeof fetch = fetch,
): Promise<string | null> {
  try {
    const bytes = Uint8Array.from(atob(data), (c) => c.charCodeAt(0));
    const form = new FormData();
    form.append("file", new Blob([bytes], { type: mimeType }), "line.wav");
    form.append("model", SARVAM_MODEL);
    // Keeps English words in English and Hindi words in Hindi, as people actually speak.
    form.append("mode", "codemix");
    form.append("language_code", "unknown");
    const reply = await send(SARVAM_URL, {
      method: "POST",
      headers: { "api-subscription-key": key },
      body: form,
      signal: AbortSignal.timeout(SARVAM_TIMEOUT_MS),
    });
    if (!reply.ok) {
      console.warn(`Sarvam answered HTTP ${reply.status}; voice goes to Gemini`);
      return null;
    }
    const transcript = (await reply.json())?.transcript;
    return typeof transcript === "string" && transcript.trim() ? transcript.trim() : null;
  } catch (e) {
    console.warn(`Sarvam didn't answer (${e instanceof Error ? e.name : "error"}); voice goes to Gemini`);
    return null;
  }
}
