package com.monolith.f35b.test;

import com.monolith.f35b.guard.GuardCrypto;

import java.io.BufferedOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.KeyPair;
import java.util.Arrays;
import java.util.Collections;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Locks a built jar the way it is locked when it goes out, so that the tests fly and serve the very thing a player gets:
 * shapes, skins and cabins sealed, the mark of a sealed jar set.
 *
 * <p>The key and the owner are made up on the spot and are gone with the test machine. The real ones never come near it:
 * that is why the owner's public half inside the jar is changed for the made-up one. Nothing else in the jar differs
 * from what the owner hands out.</p>
 *
 * <p>Arguments: the jar (rewritten in place), a folder for the owner's permit, a folder for a server's permit and key.</p>
 */
public final class SealJar {
    private static final String HOME = "assets/monolith_f35b/", MARK = HOME + "guard/sealed", OWNER = HOME + "guard/owner.pub";

    /** What the lock covers. The same list as in the owner's own tool. */
    static boolean target(String name) {
        if (!name.startsWith(HOME)) return false;
        String p = name.substring(HOME.length());
        return p.startsWith("meshes/") && p.endsWith(".obj") || p.startsWith("cabins/") && p.endsWith(".bin")
                || p.startsWith("textures/entity/") && (p.endsWith("_mesh.skin") || p.endsWith("_mesh.png"));
    }
    /** assets/monolith_f35b/meshes/a.obj is monolith_f35b:meshes/a.obj to the game, and that name is sealed in with it. */
    static String id(String name) { String r = name.substring("assets/".length()); int s = r.indexOf('/'); return r.substring(0, s) + ":" + r.substring(s + 1); }

    public static void main(String[] a) throws Exception {
        Path jar = Paths.get(a[0]), tmp = jar.resolveSibling(jar.getFileName() + ".sealing"), mine = Paths.get(a[1]), servers = Paths.get(a[2]);
        byte[] k = GuardCrypto.freshKey();
        KeyPair owner = GuardCrypto.signingPair();
        int sealed = 0; boolean pub = false;
        try (ZipFile in = new ZipFile(jar.toFile()); ZipOutputStream out = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            for (ZipEntry e : Collections.list(in.entries())) {
                String name = e.getName();
                if (e.isDirectory() || name.equals(MARK)) continue;
                byte[] data = in.getInputStream(e).readAllBytes();
                if (name.equals(OWNER)) { data = owner.getPublic().getEncoded(); pub = true; }
                else if (target(name) && !GuardCrypto.sealed(data)) {
                    byte[] blob = GuardCrypto.seal(id(name), data, k);
                    if (!Arrays.equals(data, GuardCrypto.unseal(id(name), blob, k))) throw new IllegalStateException("does not open again: " + name);
                    data = blob; sealed++;
                }
                put(out, name, data, GuardCrypto.sealed(data) || e.getMethod() == ZipEntry.STORED);      // sealed bytes do not pack, and a jar inside the jar must stay as it was
            }
            put(out, MARK, new byte[]{'1'}, true);
        }
        if (!pub || sealed == 0) throw new IllegalStateException("this is not our jar: owner's half " + pub + ", sealed " + sealed);
        Files.move(tmp, jar, StandardCopyOption.REPLACE_EXISTING);
        Files.createDirectories(mine); Files.createDirectories(servers);
        Files.write(mine.resolve("owner_permit.dat"), GuardCrypto.ownerPermit(k, owner.getPrivate()));
        KeyPair kex = GuardCrypto.kexPair();
        Files.write(servers.resolve("server_permit.dat"), GuardCrypto.serverPermit(k, kex.getPublic(), owner.getPrivate()));
        Files.write(servers.resolve("server_key.dat"), kex.getPrivate().getEncoded());
        System.out.println("SEALJAR " + sealed + " files sealed in " + jar.getFileName() + ", " + Files.size(jar) / 1000000 + " MB");
    }

    private static void put(ZipOutputStream out, String name, byte[] data, boolean store) throws Exception {
        ZipEntry e = new ZipEntry(name);
        if (store) { CRC32 c = new CRC32(); c.update(data); e.setMethod(ZipEntry.STORED); e.setSize(data.length); e.setCompressedSize(data.length); e.setCrc(c.getValue()); }
        out.putNextEntry(e); out.write(data); out.closeEntry();
    }
    private SealJar() { }
}
