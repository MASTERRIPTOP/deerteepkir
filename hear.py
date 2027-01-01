import json, glob, os
from faster_whisper import WhisperModel
text = open("words.txt", encoding="utf-8").read() if os.path.exists("words.txt") else ""
for size in ("large-v3", "large-v3-turbo"):
    try:
        m = WhisperModel(size, device="cpu", compute_type="int8", cpu_threads=os.cpu_count())
        seg, info = m.transcribe("voice.wav", language="ru", beam_size=5, word_timestamps=True, condition_on_previous_text=False, vad_filter=False, initial_prompt=text[:800], hallucination_silence_threshold=1.5)
        o = [{"from": s.start, "to": s.end, "text": s.text, "logp": s.avg_logprob, "none": s.no_speech_prob, "words": [[w.start, w.end, w.word, w.probability] for w in (s.words or [])]} for s in seg]
        json.dump(o, open("out/%s.json" % size, "w"), ensure_ascii=False); print(size, len(o), "pieces", flush=True)
        seg, info = m.transcribe("voice.wav", language="ru", beam_size=5, word_timestamps=True, condition_on_previous_text=False, vad_filter=True, vad_parameters=dict(min_silence_duration_ms=300))
        o = [{"from": s.start, "to": s.end, "text": s.text, "logp": s.avg_logprob, "none": s.no_speech_prob, "words": [[w.start, w.end, w.word, w.probability] for w in (s.words or [])]} for s in seg]
        json.dump(o, open("out/%s-plain.json" % size, "w"), ensure_ascii=False); print(size, "plain", len(o), "pieces", flush=True)
    except Exception as e: print(size, repr(e), flush=True)
