"""Builds the pack for a player with the agent's own code, from the folder the server runs."""
import importlib.util, os, pathlib, sys, zipfile
os.environ["MONOLITH_DIR"] = "/opt/monolith"; pathlib.Path("/tmp/s").write_text("x" * 32); os.environ["MONOLITH_SECRET"] = "/tmp/s"
sp = importlib.util.spec_from_file_location("agent", "/opt/monolith/agent.py"); a = importlib.util.module_from_spec(sp); sp.loader.exec_module(a)
parts = a.pack("zip", "0123456789abcdef" * 2, "localhost", "Tester")
with open("pack.zip", "wb") as f:
    for b in a.pack_stream(parts): f.write(b)
with zipfile.ZipFile("pack.zip") as z: z.extractall("pack"); print("pack:", sum(i.file_size for i in z.infolist()) >> 20, "MB,", len([n for n in z.namelist() if n.endswith(".jar")]), "mods")
