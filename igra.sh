#!/usr/bin/env bash
# MONOLITH: чат игры в одном чате с Discord и Telegram, и новая ссылка на Discord в КПК. Запускать на сервере игры, когда на сервере сайта уже стоит бот (ds.sh).
#     bash igra.sh           соединить
#     bash igra.sh --undo    вернуть прежние настройки
# Токенов и паролей не спрашивает: серверы узнают друг друга по своему общему секрету. Игру не перезапускает.
set -euo pipefail
export LC_ALL=C.UTF-8
export DIR=${MONOLITH_DIR:-/opt/monolith} SECRET=${MONOLITH_SECRET:-/etc/monolith/agent.secret}
PIPE=${MONOLITH_PIPE:-/run/monolith.stdin}; F=$DIR/monolith/bridge.json; KEEP=/root/monolith-bridge-old.json; export F
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -d "$DIR/mods" ] && [ -s "$SECRET" ] || die "здесь нет сервера MONOLITH. Запусти меня на сервере игры"
on(){ systemctl is-active -q monolith; }
reload(){ if on; then [ -p "$PIPE" ] || die "консоль сервера не найдена ($PIPE)"; timeout 10 bash -c 'printf "monolith reload\n" > "$1"' _ "$PIPE" || die "консоль сервера не отвечает"; fi; }
if [ "${1:-}" = --undo ]; then
  [ -f "$KEEP" ] || die "прежних настроек нет, возвращать нечего"
  if [ -s "$KEEP" ]; then cat "$KEEP" > "$F"; else rm -f "$F"; fi; rm -f "$KEEP"; reload; echo "Готово: настройки чата в игре прежние."; exit 0
elif [ -n "${1:-}" ]; then die "не понимаю $1"; fi

# найти сервер сайта среди своих и спросить его; второй раз: на связи ли уже игра
ask(){ python3 -I - "$@" <<'P'
import concurrent.futures as cf, hashlib, hmac, json, os, subprocess, sys, urllib.request
word = "7770001:" + hmac.new(open(os.environ["SECRET"]).read().strip().encode(), b"monolith game chat", hashlib.sha256).hexdigest()[:40]
net = urllib.request.build_opener(urllib.request.ProxyHandler({}))
F, NEW = os.environ["F"], "https://discord.gg/monolitharsenal"


def me(ip):
    try:
        with net.open("http://%s:25590/bot%s/getMe" % (ip, word), timeout=8) as r:
            return ip, json.load(r)["result"]
    except (OSError, ValueError, KeyError, TypeError):
        return None


def old():
    try:
        d = json.load(open(F, encoding="utf-8-sig"))
        return d if isinstance(d, dict) else None
    except FileNotFoundError:
        return {}
    except (OSError, ValueError):
        return None


what = sys.argv[1]
if what == "find":
    d = json.loads(subprocess.run(["tailscale", "status", "--json"], capture_output=True, text=True, timeout=20).stdout or "{}")
    ips = [ip for p in (d.get("Peer") or {}).values() for ip in p.get("TailscaleIPs") or [] if ":" not in ip]
    if not ips:
        print("none")
        sys.exit()
    with cf.ThreadPoolExecutor(16) as x:
        found = [r for r in x.map(me, ips) if r]
    print(found[0][0] if found else "silent")
elif what == "on":
    r = me(sys.argv[2])
    print("yes" if r and (r[1].get("monolith") or {}).get("on") else "no")
elif what == "own":                         # свои боты в самой игре: кто
    d = old()
    print("broken" if d is None else " ".join(n for n, k in (("Telegram", "telegram_token"), ("Discord", "discord_token")) if d.get(k) and d[k] != word))
elif what in ("link", "all"):
    d = old() or {}
    d["discord_invite"] = NEW
    if what == "all":
        r = me(sys.argv[2])
        d.update(telegram_token=word, telegram_api="http://%s:25590" % sys.argv[2], discord_token="", proxy="")
        d["telegram_invite"] = d.get("telegram_invite") or (r and (r[1].get("monolith") or {}).get("telegram")) or ""
    print(json.dumps(d, ensure_ascii=False, indent=2))
P
}
put(){   # чем заменить bridge.json; самое первое прежнее лежит в копии
  local new; new=$(ask "$@"); [ -n "$new" ] || die "настройки не записаны"
  if [ ! -f "$KEEP" ]; then (umask 077; if [ -f "$F" ]; then cat "$F" > "$KEEP"; else : > "$KEEP"; fi); fi
  if [ ! -f "$F" ]; then mkdir -p "$(dirname "$F")"; (umask 077; : > "$F"); chown --reference="$DIR/mods" "$(dirname "$F")" "$F"; fi
  printf '%s\n' "$new" > "$F"
}

say "Ищу бота на сервере сайта"
ip=$(ask find) || ip=none
case $ip in
  none) die "нет связи с частной сетью Tailscale. Пришли мне: tailscale status";;
  silent) die "бот на сервере сайта не отвечает. Сначала поставь его там (ds.sh), потом запусти меня ещё раз";;
esac
echo "  нашёл"
own=$(ask own); what=all
if [ "$own" = broken ]; then echo "  bridge.json не читался, пишу новый, прежний лежит в $KEEP"
elif [ -n "$own" ]; then
  echo "  В игре уже стоят свои боты: $own. Теперь чат ведёт один общий бот, и со своими каждое сообщение пришло бы дважды."
  read -rp "  Убрать свои токены из игры? Копия останется. Напиши да: " a || a=; [ "$a" = да ] || what=link
fi
say "Меняю ссылку на Discord в КПК"
if [ "$what" = link ]; then put link; reload; echo "  готово. Боты в игре остались прежние"; exit 0; fi
put all "$ip"; reload
on || { echo "Сервер игры сейчас выключен. Чат соединится сам, когда он запустится."; exit 0; }
say "Соединяю чат игры"
for i in $(seq 1 40); do
  if [ "$(ask on "$ip")" = yes ]; then
    printf '\n\033[1;32mГОТОВО.\033[0m Игра, Discord и Telegram теперь в одном чате.\nВ КПК у игроков: «Связь», там же кнопка вступить в Discord.\nВернуть как было: bash igra.sh --undo\n'; exit 0
  fi; sleep 3
done
echo "Ссылка в КПК уже новая, а чат игры пока не отозвался."
echo "Мод на сервере: $(find "$DIR/mods" -maxdepth 1 -name 'monolith-aviation*' -printf '%f ' 2>/dev/null)"
echo "Пришли мне этот экран и ответ команды: journalctl -u monolith -n 60 -o cat | grep -i telegram"; exit 1
