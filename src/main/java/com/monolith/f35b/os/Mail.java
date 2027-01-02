package com.monolith.f35b.os;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Sends in the background. Every place it sends to has a queue and a pace of its own, so that a slow one does not hold up the others and nobody is sent more than he takes. */
abstract class Mail extends Thread {
    /** Something to send. */
    static class Job { int tries; }
    /** The other side says no: with what number, why, and how long to wait if it was too much at once. */
    static final class Refused extends IOException { final int code; final String why; final long wait; Refused(int code, String why, long wait) { super(code + " " + why); this.code = code; this.why = why; this.wait = wait; } }
    /** How many of the first ones have gone out, and how long this place now wants to rest. */
    record Sent(int n, long rest) { }
    private static final class Lane { final ArrayDeque<Job> q = new ArrayDeque<>(); long next; }
    private final Map<String, Lane> lanes = new LinkedHashMap<>(); private boolean ending; private long till;

    /** The way out, by a proxy if the owner has named one. */
    static HttpClient net(Bridge.Settings s) { return net(s, HttpClient.Redirect.NORMAL); }
    static HttpClient net(Bridge.Settings s, HttpClient.Redirect r) {
        HttpClient.Builder b = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).followRedirects(r); String p = s.proxy.replaceFirst("^https?://", "").replaceAll("/+$", "").trim(); int i = p.lastIndexOf(':');
        if (i > 0) try { b.proxy(ProxySelector.of(new InetSocketAddress(p.substring(0, i), Integer.parseInt(p.substring(i + 1))))); } catch (NumberFormatException e) { System.err.println("[monolith_f35b] bridge.json: a proxy looks like 10.0.0.1:3128"); } return b.build();
    }

    Mail(String name) { super(name); setDaemon(true); setPriority(NORM_PRIORITY - 2); }
    final void put(String to, Job j) { synchronized (lanes) { if (ending) return; Lane l = lanes.computeIfAbsent(to, k -> new Lane()); if (l.q.size() >= 200) l.q.pollFirst(); l.q.addLast(j); lanes.notifyAll(); } }
    /** Nothing new is taken; what waits may still go out for so long. */
    final void end(long ms) { synchronized (lanes) { ending = true; till = System.currentTimeMillis() + ms; lanes.notifyAll(); } }
    final int waiting() { synchronized (lanes) { int n = 0; for (Lane l : lanes.values()) n += l.q.size(); return n; } }

    /** Sends one or, together, several of those that wait in one queue. */
    abstract Sent send(List<Job> q) throws IOException, InterruptedException;
    /** A refusal that waiting does not cure: how many of the first ones to give up. */
    abstract int refused(List<Job> q, Refused e);

    @Override
    public final void run() {
        while (true) {
            Lane l = null; List<Job> q = null;
            synchronized (lanes) {
                long now = System.currentTimeMillis(), next = now + 60_000; lanes.values().removeIf(x -> x.q.isEmpty() && x.next <= now); String at = null;
                for (var e : lanes.entrySet()) { Lane x = e.getValue(); if (x.q.isEmpty()) continue; if (x.next <= now) { l = x; at = e.getKey(); break; } next = Math.min(next, x.next); }
                if (ending && (now > till || lanes.values().stream().allMatch(x -> x.q.isEmpty()))) return;
                if (l == null) { try { lanes.wait(Math.max(5, Math.min(next - now, ending ? 50 : 60_000))); } catch (InterruptedException e) { return; } continue; }
                q = new ArrayList<>(l.q); lanes.remove(at); lanes.put(at, l);                                       // it is the turn of the others now
            }
            int done = 0; long rest = 0;
            try { Sent s = send(q); done = s.n; rest = s.rest; }
            catch (Refused e) { if (e.wait > 0) rest = Math.min(e.wait, 300_000); else if (e.code >= 500 && ++q.get(0).tries < 5) rest = 2000L * q.get(0).tries; else { done = Math.max(1, refused(q, e)); System.err.println("[monolith_f35b] " + getName() + ": " + e.getMessage()); } }
            catch (IOException e) { if (++q.get(0).tries > 6) { done = 1; System.err.println("[monolith_f35b] " + getName() + ": " + e.getClass().getSimpleName()); } else rest = 1500L * q.get(0).tries; }
            catch (InterruptedException e) { return; }
            catch (RuntimeException e) { done = 1; System.err.println("[monolith_f35b] " + getName() + ": " + e); }
            synchronized (lanes) { l.q.removeAll(Set.copyOf(q.subList(0, Math.min(done, q.size())))); l.next = System.currentTimeMillis() + rest; }
        }
    }
}
