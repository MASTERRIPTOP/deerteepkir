package com.monolith.f35b.guard;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

/**
 * The lock, with no game in it.
 *
 * <p>Nothing here touches Minecraft, so the very same file compiles on its own with plain {@code javac}
 * for the tools that make the keys, write the permits and seal the finished jar. That is on purpose: the
 * shape of a sealed blob and of a permit must be the one and only shape, the game's side and the owner's
 * side agreeing to the byte. Change this file and you change both at once.</p>
 *
 * <p>The idea in one breath: the heavy, valuable things in the jar (the shapes of the vehicles, their
 * skins, the cabins) are kept locked with one secret {@code K}. {@code K} is never in the jar. It reaches
 * a player's game only from a permit the owner signed: the owner's own permit for his own game, or, on a
 * server, handed down by a server that the owner let in. A stolen jar without a permit is a box of noise.</p>
 */
public final class GuardCrypto {
    private GuardCrypto() { }

    /** Marks a file inside the jar that has been locked. */
    public static final byte[] SEAL = {'M', 'S', 'E', 'A', 'L', 1};
    /** Marks a permit. */
    public static final byte[] PERMIT = {'M', 'P', 'R', 'M', 'T', 1};
    public static final byte OWNER = 0, SERVER = 1;

    private static final SecureRandom RND = new SecureRandom();

    // ---------------------------------------------------------------- the lock itself (AES-256-GCM)

    /** Is this blob one we locked? */
    public static boolean sealed(byte[] b) {
        return b != null && b.length >= SEAL.length && Arrays.equals(Arrays.copyOf(b, SEAL.length), SEAL);
    }

    /**
     * Lock {@code plain} with {@code k}, tied to {@code path} so a blob can't be moved to another name.
     * The bytes are packed down before they are locked, so a sealed text shape or cabin is no larger than
     * the plain one was in the jar, and what is left is pure noise.
     */
    public static byte[] seal(String path, byte[] plain, byte[] k) {
        try {
            byte[] iv = new byte[12];
            RND.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(k, "AES"), new GCMParameterSpec(128, iv));
            c.updateAAD(path.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            byte[] ct = c.doFinal(pack(plain));
            ByteArrayOutputStream out = new ByteArrayOutputStream(SEAL.length + 12 + ct.length);
            out.write(SEAL);
            out.write(iv);
            out.write(ct);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("seal " + path, e);
        }
    }

    /** Open a blob we locked. Throws if {@code k} is wrong or the blob was tampered with. */
    public static byte[] unseal(String path, byte[] blob, byte[] k) throws GeneralSecurityException {
        if (!sealed(blob)) throw new GeneralSecurityException("not sealed");
        byte[] iv = Arrays.copyOfRange(blob, SEAL.length, SEAL.length + 12);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(k, "AES"), new GCMParameterSpec(128, iv));
        c.updateAAD(path.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return unpack(c.doFinal(blob, SEAL.length + 12, blob.length - SEAL.length - 12));
    }

    private static byte[] pack(byte[] raw) throws java.io.IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (java.util.zip.DeflaterOutputStream z = new java.util.zip.DeflaterOutputStream(b, new java.util.zip.Deflater(java.util.zip.Deflater.BEST_COMPRESSION))) {
            z.write(raw);
        }
        return b.toByteArray();
    }

    private static byte[] unpack(byte[] packed) throws GeneralSecurityException {
        try (java.util.zip.InflaterInputStream z = new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(packed))) {
            return z.readAllBytes();
        } catch (java.io.IOException e) {
            throw new GeneralSecurityException("unpack", e);
        }
    }

    public static byte[] freshKey() {
        byte[] k = new byte[32];
        RND.nextBytes(k);
        return k;
    }

    // ---------------------------------------------------------------- owner's signature (Ed25519)

    public static KeyPair signingPair() throws GeneralSecurityException {
        return KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
    }

    public static PublicKey readSigningPub(byte[] x509) throws GeneralSecurityException {
        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(x509));
    }

    private static byte[] sign(PrivateKey sk, byte[] msg) throws GeneralSecurityException {
        Signature s = Signature.getInstance("Ed25519");
        s.initSign(sk);
        s.update(msg);
        return s.sign();
    }

    private static boolean check(PublicKey pk, byte[] msg, byte[] sig) throws GeneralSecurityException {
        Signature s = Signature.getInstance("Ed25519");
        s.initVerify(pk);
        s.update(msg);
        return s.verify(sig);
    }

    // ---------------------------------------------------------------- handing the key over (X25519)

    public static KeyPair kexPair() throws GeneralSecurityException {
        return KeyPairGenerator.getInstance("X25519").generateKeyPair();
    }

    public static PublicKey readKexPub(byte[] x509) throws GeneralSecurityException {
        return KeyFactory.getInstance("X25519").generatePublic(new X509EncodedKeySpec(x509));
    }

    /** The shared secret two X25519 halves agree on, folded down to a 32-byte AES key. */
    private static byte[] shared(PrivateKey mine, PublicKey theirs) throws GeneralSecurityException {
        KeyAgreement ka = KeyAgreement.getInstance("X25519");
        ka.init(mine);
        ka.doPhase(theirs, true);
        return MessageDigest.getInstance("SHA-256").digest(ka.generateSecret());
    }

    /** Wrap {@code k} so that only the holder of {@code toKexPub}'s private half can read it. Returns eph||box. */
    public static byte[][] wrapKey(byte[] k, PublicKey toKexPub) throws GeneralSecurityException {
        KeyPair eph = kexPair();
        byte[] aes = shared(eph.getPrivate(), toKexPub);
        byte[] box = aesSeal(aes, k);
        return new byte[][]{eph.getPublic().getEncoded(), box};
    }

    /** Undo {@link #wrapKey}: our private kex half plus the sender's ephemeral public half. */
    public static byte[] unwrapKey(byte[] ephX509, byte[] box, PrivateKey myKexPriv) throws GeneralSecurityException {
        byte[] aes = shared(myKexPriv, readKexPub(ephX509));
        return aesOpen(aes, box);
    }

    private static byte[] aesSeal(byte[] aes, byte[] plain) throws GeneralSecurityException {
        byte[] iv = new byte[12];
        RND.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(aes, "AES"), new GCMParameterSpec(128, iv));
        byte[] ct = c.doFinal(plain);
        byte[] out = new byte[12 + ct.length];
        System.arraycopy(iv, 0, out, 0, 12);
        System.arraycopy(ct, 0, out, 12, ct.length);
        return out;
    }

    private static byte[] aesOpen(byte[] aes, byte[] box) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aes, "AES"), new GCMParameterSpec(128, Arrays.copyOf(box, 12)));
        return c.doFinal(box, 12, box.length - 12);
    }

    // ---------------------------------------------------------------- permits

    /** A permit, once it has been read and its signature found good. */
    public record Permit(byte type, byte[] ownerKey, byte[] serverKexPub, byte[] wrapEph, byte[] wrapBox) {
        public boolean owner() { return type == OWNER; }
        public boolean server() { return type == SERVER; }
    }

    /** The owner's permit for his own game: it carries {@code k} in the clear, so keep the file to yourself. */
    public static byte[] ownerPermit(byte[] k, PrivateKey ownerSk) throws GeneralSecurityException {
        Blob b = new Blob();
        b.raw(PERMIT);
        b.u8(OWNER);
        b.bytes(k);
        return b.signedWith(ownerSk);
    }

    /**
     * A server's permit. {@code k} is wrapped to the server's kex key, so the permit file alone is useless;
     * the server also needs its private key file to open {@code k}.
     */
    public static byte[] serverPermit(byte[] k, PublicKey serverKexPub, PrivateKey ownerSk) throws GeneralSecurityException {
        byte[][] w = wrapKey(k, serverKexPub);
        Blob b = new Blob();
        b.raw(PERMIT);
        b.u8(SERVER);
        b.bytes(serverKexPub.getEncoded());
        b.bytes(w[0]);
        b.bytes(w[1]);
        return b.signedWith(ownerSk);
    }

    /** Read a permit and prove the owner signed it. Returns null if the signature is not the owner's. */
    public static Permit openPermit(byte[] file, PublicKey ownerPk) {
        try {
            Read r = new Read(file);
            if (!Arrays.equals(r.raw(SEAL.length), PERMIT)) return null;
            byte type = r.u8();
            Permit out;
            if (type == OWNER) {
                byte[] k = r.bytes();
                out = new Permit(OWNER, k, null, null, null);
            } else if (type == SERVER) {
                byte[] kex = r.bytes(), eph = r.bytes(), box = r.bytes();
                out = new Permit(SERVER, null, kex, eph, box);
            } else {
                return null;
            }
            int bodyEnd = r.at;
            byte[] sig = r.bytes();
            if (!check(ownerPk, Arrays.copyOf(file, bodyEnd), sig)) return null;
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- the join handshake

    /** Client's opening word: its throw-away public half. The matching private half stays on the client. */
    public static byte[][] hello() throws GeneralSecurityException {
        KeyPair eph = kexPair();
        return new byte[][]{eph.getPublic().getEncoded(), eph.getPrivate().getEncoded()};
    }

    /**
     * Server's answer to a client's hello: the server permit (so the client sees the owner let this server in),
     * and {@code k} wrapped to the client's throw-away half so only this one client can read it.
     */
    public static byte[] grant(byte[] k, byte[] serverPermit, byte[] clientEphX509) throws GeneralSecurityException {
        byte[][] w = wrapKey(k, readKexPub(clientEphX509));
        Blob b = new Blob();
        b.bytes(serverPermit);
        b.bytes(w[0]);
        b.bytes(w[1]);
        return b.done();
    }

    /** What a client gets out of a grant: {@code k} if the server was owner-approved and the key opened, else null. */
    public static byte[] takeGrant(byte[] grant, byte[] myEphPrivX509, PublicKey ownerPk) {
        try {
            Read r = new Read(grant);
            byte[] permit = r.bytes(), eph = r.bytes(), box = r.bytes();
            if (openPermit(permit, ownerPk) == null) return null;                 // server not approved by the owner
            PrivateKey mine = KeyFactory.getInstance("X25519")
                    .generatePrivate(new java.security.spec.PKCS8EncodedKeySpec(myEphPrivX509));
            return unwrapKey(eph, box, mine);
        } catch (Exception e) {
            return null;
        }
    }

    /** The server opens {@code k} out of its own permit, once, at start-up, using its private key file. */
    public static byte[] serverKey(byte[] serverPermit, byte[] serverKexPrivX509, PublicKey ownerPk) {
        try {
            Permit p = openPermit(serverPermit, ownerPk);
            if (p == null || !p.server()) return null;
            PrivateKey priv = KeyFactory.getInstance("X25519")
                    .generatePrivate(new java.security.spec.PKCS8EncodedKeySpec(serverKexPrivX509));
            return unwrapKey(p.wrapEph(), p.wrapBox(), priv);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- little writers and readers

    private static final class Blob {
        final ByteArrayOutputStream b = new ByteArrayOutputStream();
        void raw(byte[] x) { b.write(x, 0, x.length); }
        void u8(int x) { b.write(x); }
        void bytes(byte[] x) {
            b.write(x.length >>> 24); b.write(x.length >>> 16); b.write(x.length >>> 8); b.write(x.length);
            b.write(x, 0, x.length);
        }
        byte[] done() { return b.toByteArray(); }
        byte[] signedWith(PrivateKey sk) throws GeneralSecurityException {
            byte[] body = b.toByteArray();
            bytes(sign(sk, body));
            return b.toByteArray();
        }
    }

    private static final class Read {
        final byte[] b;
        int at;
        Read(byte[] b) { this.b = b; }
        byte[] raw(int n) { byte[] o = Arrays.copyOfRange(b, at, at + n); at += n; return o; }
        byte u8() { return b[at++]; }
        byte[] bytes() {
            int n = (b[at] & 255) << 24 | (b[at + 1] & 255) << 16 | (b[at + 2] & 255) << 8 | (b[at + 3] & 255);
            at += 4;
            return raw(n);
        }
    }
}
