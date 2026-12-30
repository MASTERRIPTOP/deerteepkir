package com.monolith.f35b.client.os;

import com.monolith.f35b.client.voice.Talker;
import net.minecraft.client.Minecraft;

import static com.monolith.f35b.client.os.Os.L;

/** A voice message as on a telephone: one press and it listens, the next one sends it. While it runs nobody near hears him and no radio carries it. */
public final class VoiceNote {
    private static Talker.Tape tape; private static String ch = "";
    public static boolean on() { return tape != null; }
    public static int ms() { return tape == null ? 0 : tape.ms; }
    static boolean full() { return tape != null && tape.full; }
    static void begin(String channel) {
        if (ClipUp.busy()) { Os.note(L("Подожди, прошлый файл ещё уходит", "Wait, the last file is still on its way")); return; }
        Talker.Tape t = Talker.Tape.make(); if (t == null) { Os.note(L("Запись голоса здесь не выходит", "Recording does not work here")); return; }
        Play.stop(); if (Cast.on) Cast.on(false); if (Cast.playing()) Cast.pause();                              // the microphone is not to hear his own radio
        ch = channel; tape = t; Talker.tape = t;
    }
    public static void cancel() { Talker.tape = null; tape = null; }
    static void send() {
        Talker.Tape t = tape; String to = ch; cancel(); if (t == null) return; if (t.ms < 600) { Os.note(Talker.trouble.isEmpty() ? L("Слишком коротко: голосовое не отправлено", "Too short: nothing was sent") : Talker.trouble); return; }
        Store.WORK.execute(() -> { byte[] b = t.end(); Minecraft.getInstance().execute(() -> ClipUp.send(to, "voice", "voice.ogg", b)); });
    }
    /** A little microphone, nine wide and twelve high. */
    static void icon(Ui u, int x, int y, int c) { u.box(x + 3, y, 3, 7, c); u.box(x + 1, y + 4, 1, 4, c); u.box(x + 7, y + 4, 1, 4, c); u.box(x + 2, y + 8, 5, 1, c); u.box(x + 4, y + 9, 1, 2, c); u.box(x + 2, y + 11, 5, 1, c); }
    private VoiceNote() { }
}
