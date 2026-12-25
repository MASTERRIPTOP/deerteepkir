package com.monolith.f35b.client.os;

import net.minecraft.client.input.KeyEvent;

/** One program. It is made when its window opens and forgotten when it closes. */
public abstract class App {
    String id;
    /** The window it would like on a desk. */
    public int wide = 300, high = 190;
    public abstract void frame(Ui u);
    /** Keys nobody is writing with. */
    public boolean key(KeyEvent e) { return false; }
    public void tick() { }
    public void closed() { }
    /** What stands on the window. */
    public String title() { return Apps.name(id); }
}
