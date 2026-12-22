import { assertEquals, assertStringIncludes } from "jsr:@std/assert@1";
import { findAudio, transcribe, withTranscript } from "./sarvam.ts";
import { toGroqChat } from "./groq.ts";

const spoken = JSON.stringify({
  contents: [{ parts: [{ text: "Read this line." }, { inlineData: { mimeType: "audio/wav", data: btoa("RIFF") } }] }],
  generationConfig: { responseMimeType: "application/json", temperature: 0.1 },
});

Deno.test("a spoken line becomes a typed one Groq can read", () => {
  const audio = findAudio(spoken)!;
  assertEquals(audio.index, 1);
  const chat = toGroqChat(withTranscript(spoken, audio.index, "chai 40 cash"), "m")!;
  assertStringIncludes(JSON.stringify(chat), "chai 40 cash");
});

Deno.test("a typed line has no audio", () => {
  assertEquals(findAudio(JSON.stringify({ contents: [{ parts: [{ text: "chai" }] }] })), null);
  assertEquals(findAudio("not json"), null);
});

Deno.test("Sarvam's words come back; a refusal or silence gives nothing", async () => {
  const answer = (status: number, body: unknown) => (() => Promise.resolve(new Response(JSON.stringify(body), { status }))) as typeof fetch;
  assertEquals(await transcribe("k", "audio/wav", btoa("RIFF"), answer(200, { transcript: " chai 40 " })), "chai 40");
  assertEquals(await transcribe("k", "audio/wav", btoa("RIFF"), answer(402, {})), null);
  assertEquals(await transcribe("k", "audio/wav", btoa("RIFF"), answer(200, { transcript: "  " })), null);
});
