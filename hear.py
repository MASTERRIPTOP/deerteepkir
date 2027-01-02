import json, os, subprocess, traceback, numpy as np
text = open("words.txt", encoding="utf-8").read() if os.path.exists("words.txt") else ""
x = np.frombuffer(subprocess.run(["ffmpeg", "-v", "error", "-i", "voice.wav", "-ac", "1", "-ar", "16000", "-f", "f32le", "-"], capture_output=True).stdout, dtype=np.float32).copy(); print("seconds", len(x) / 16000, flush=True)
def keep(name, o): json.dump(o, open("out/%s.json" % name, "w"), ensure_ascii=False); print(name, len(o), "pieces", flush=True)
def faster(size):
    from faster_whisper import WhisperModel
    m = WhisperModel(size, device="cpu", compute_type="int8", cpu_threads=os.cpu_count())
    for name, a in (("plain", dict(vad_filter=True, vad_parameters=dict(min_silence_duration_ms=300))), ("led", dict(vad_filter=False, initial_prompt=text[:600], hallucination_silence_threshold=1.5))):
        seg, _ = m.transcribe(x, language="ru", beam_size=5, word_timestamps=True, condition_on_previous_text=False, **a)
        keep(size + "-" + name, [{"from": s.start, "to": s.end, "text": s.text, "logp": s.avg_logprob, "none": s.no_speech_prob, "words": [[w.start, w.end, w.word, w.probability] for w in (s.words or [])]} for s in seg])
def other():
    import whisper
    m = whisper.load_model("turbo"); r = m.transcribe(x, language="ru", word_timestamps=True, condition_on_previous_text=False); keep("openai-turbo", [{"from": s["start"], "to": s["end"], "text": s["text"], "words": [[w["start"], w["end"], w["word"], w["probability"]] for w in s.get("words", [])]} for s in r["segments"]])
def letters():
    """One that writes down what it hears letter by letter, without guessing at sense: piece by piece between the pauses."""
    import onnx_asr
    H = 160; n = len(x) // H; e = 20 * np.log10(np.sqrt((x[:n * H].reshape(n, H) ** 2).mean(1)) + 1e-7); on = e > np.percentile(e, 15) + 14; d = np.diff(np.concatenate([[0], on.astype(int), [0]])); R = list(zip(np.where(d == 1)[0], np.where(d == -1)[0])); m = []
    for a, b in R:
        if m and a - m[-1][1] < 35: m[-1][1] = b
        else: m.append([a, b])
    m = [q for q in m if q[1] - q[0] > 12]
    for name in ("gigaam-v2-ctc", "gigaam-v2-rnnt", "gigaam-v3-e2e-rnnt"):
        try:
            k = onnx_asr.load_model(name).with_timestamps(); o = []
            for a, b in m:
                p = x[max(0, a * H - 2400):b * H + 3200]; r = k.recognize(p, sample_rate=16000); o.append({"from": a * .01, "to": b * .01, "text": r.text, "tokens": list(r.tokens or []), "times": [float(t) + max(0, a * .01 - .15) for t in (r.timestamps or [])]})
            keep(name, o)
        except Exception: print(name, traceback.format_exc()[-600:], flush=True)
import sys
for f in ((letters, lambda: faster("large-v3-turbo")) if sys.argv[1:] == ["quick"] else (lambda: faster("large-v3"),)):
    try: f()
    except Exception: print(traceback.format_exc()[-900:], flush=True)
