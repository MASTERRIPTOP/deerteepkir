#!/usr/bin/env bash
# Для СТАРОГО сервера MONOLITH. Защита нового хостинга не пускает тех, кого игра переводит сама, поэтому указатель теперь просто пишет новый адрес.
#     bash ukaz.sh
set -euo pipefail
export LC_ALL=C.UTF-8
F=${SIGN:-/opt/monolith-moved/sign.py}
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
[ -f "$F" ] || die "здесь нет указателя. Это точно старый сервер?"
python3 - "$F" <<'P'
import os, sys
p = sys.argv[1]; s = open(p, encoding="utf-8").read()
if "NAME = " not in s:
    a = 'MOVED = "Сервер переехал. Новый адрес: %s" % (HOST if PORT == 25565 else "%s:%d" % (HOST, PORT))\n'
    b = '            if proto != PROTO or len(uuid) != 16 or not 0 < len(name) <= 16: self.wfile.write('
    c = '        return SEEN[1] or {'
    assert s.count(a) == s.count(b) == s.count(c) == 1, "другой указатель"
    s = s.replace(a, 'NAME = "play.monolith-arsenal.com"\nMOVED = "Сервер переехал. Добавь новый адрес: " + NAME\n')
    s = s.replace(b, '            print(name.decode("ascii", "replace"), "увидел новый адрес", flush=True); self.wfile.write(')
    s = s.replace(c, '        if SEEN[1]: SEEN[1] = {**SEEN[1], "description": {"text": MOVED, "color": "gold"}}\n' + c)
    t = p + ".new"; open(t, "w", encoding="utf-8").write(s); compile(s, p, "exec"); os.chmod(t, os.stat(p).st_mode & 0o777); os.replace(t, p)
P
[ -n "${SIGN:-}" ] || { systemctl restart monolith-moved; sleep 2; systemctl is-active -q monolith-moved || die "указатель не запустился. Пришли мне: journalctl -u monolith-moved -n 20"; }
printf '\n\033[1;32mГОТОВО.\033[0m Кто зайдёт по старому адресу, увидит:\n  Сервер переехал. Добавь новый адрес: play.monolith-arsenal.com\n'
