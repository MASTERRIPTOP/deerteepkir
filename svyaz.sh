#!/usr/bin/env bash
# MONOLITH «Связь»: музыка, видео, голосовые, гифки и стикеры между КПК, Telegram и Discord, в обе стороны.
# Одна команда на оба сервера, она сама понимает, где её запустили:
#     bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/svyaz.sh)
#   1. на сервере сайта: ставит дополнение к боту общего чата. Файлы бота не меняются, при любой ошибке он остаётся таким, каким был
#   2. на сервере игры:  смотрит мод и линию к боту, ставит ffmpeg, если его нет. Сервер игры не перезапускает
#     Убрать дополнение (на сервере сайта):  та же команда и в конце  --undo
set -euo pipefail
export LC_ALL=C.UTF-8
V=1.0; SUM=10fcbfc696ca6420cf6d60b91ae980f34c6638184531ca74e1fcae20b47da3e0
SRC=${SV_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/3a9590918f49224be90d0d1da2b6adc0faa20698}
APP=${SV_APP:-/opt/monolith-discord}; HERE=${SV_HOME:-/opt/monolith-svyaz}; SYS=${SV_SYS:-/etc/systemd/system}; DATA=${SV_DATA:-/var/lib/monolith-discord}
GAME=${MONOLITH_DIR:-/opt/monolith}; UNIT=monolith-discord; DROP=$SYS/$UNIT.service.d/91-svyaz.conf
ONE='bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/svyaz.sh)'
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
good(){ printf '  \033[1;32mесть\033[0m  %s\n' "$*"; }
bad(){ printf '  \033[1;33mнет\033[0m   %s\n' "$*"; }
W=; die(){ printf '\nСТОП: %s\n' "$*"; [ -z "$W" ] || rm -rf "${W:?}"; exit 1; }
sum(){ sha256sum < "$1" | cut -c1-64; }
[ "$(id -u)" = 0 ] || die "нужен root"
case "$HERE" in /*/?*) ;; *) die "странная папка для дополнения: $HERE";; esac
case "${1:-}" in ""|--undo) ;; *) die "не понимаю $1";; esac

# ================================================================= сервер сайта: бот общего чата
healthy(){   # служба работает и не перезапускается по кругу
  sleep "${SV_WAIT:-5}"; systemctl is-active -q "$UNIT" || return 1
  local r; r=$(systemctl show -p NRestarts --value "$UNIT"); sleep "${SV_WAIT:-7}"
  systemctl is-active -q "$UNIT" && [ "$(systemctl show -p NRestarts --value "$UNIT")" = "$r" ]
}
state(){ "$py" - "$DATA/status.json" "$1" "$2" <<'P' 2>/dev/null || true
import json, sys
d = json.load(open(sys.argv[1], encoding="utf-8"))
if d["time"] >= int(sys.argv[3]):
    v = {"line": d["line"], "game": (d.get("game") or {}).get("on"), "trouble": "; ".join(d.get("trouble") or [])}[sys.argv[2]]
    print(v if v and v is not True else "yes" if v else "")
P
}
wait_for(){ local i; for i in $(seq 1 "$3"); do [ -z "$(state "$1" "$2")" ] || return 0; systemctl is-active -q "$UNIT" || return 1; sleep "${SV_STEP:-2}"; done; return 1; }
plain(){ rm -f "$DROP"; systemctl daemon-reload; }

site(){
  if [ "${1:-}" = --undo ]; then
    [ -f "$DROP" ] || [ -d "$HERE" ] || die "дополнения здесь нет, убирать нечего"
    plain; rm -rf "${HERE:?}" "${HERE:?}.old" "${HERE:?}.new"; systemctl restart "$UNIT"; healthy || die "бот не поднялся. Покажи мне: journalctl -u $UNIT -n 30 --no-pager"
    echo; echo "Убрал. Бот общего чата работает как раньше: слова и фото носит, файлы нет."; return 0
  fi
  say "Сервер сайта: бот общего чата"
  was=no; note=; local line cmd conf t0 since re='^([^ ]*python[0-9.]*) -m monolith_discord\.main( [^ ;"$]+)?$'
  line=$(systemctl cat "$UNIT" 2>/dev/null | awk -v a="$DROP" '/^# \//{f=$2} /^ExecStart=./{ if (f != a) l=$0 } END{print l}'); cmd=${line#ExecStart=}
  [[ "$cmd" =~ $re ]] || die "служба $UNIT запускает бота не так, как я жду. Ничего не менял. Покажи мне эту строку: $cmd"
  py=${BASH_REMATCH[1]}; conf=${BASH_REMATCH[2]}
  echo "  нашёл: $APP"
  command -v openssl >/dev/null || die "нет openssl: apt install -y openssl"
  W=$(mktemp -d /var/tmp/monolith-svyaz.XXXXXX); chmod 700 "$W"
  if [ ! -f "$HERE/version" ] || [ "$(cat "$HERE/version")" != "$V $SUM" ]; then
    curl -fsSL --retry 5 --retry-delay 3 -o "$W/a.bin" "$SRC/svyaz-$V.bin" || die "не скачалось, попробуй ещё раз"
    local i pw
    for i in 1 2 3; do
      read -rsp "Пароль (тот же, что от мода; вставь, его не видно): " pw || pw=; echo; pw=${pw//[[:space:]]/}
      if SV_PW="$pw" openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -pass env:SV_PW -in "$W/a.bin" -out "$W/a.tar" 2>/dev/null && [ "$(sum "$W/a.tar")" = "$SUM" ]; then break; fi
      rm -f "$W/a.tar"; [ "$i" != 3 ] || die "пароль не подошёл три раза. На сервере ничего не изменилось. Запусти меня ещё раз"; echo "Не подошёл, попробуй ещё."
    done
    rm -rf "${HERE:?}.new"; mkdir -p "$HERE.new"; tar -C "$HERE.new" -xf "$W/a.tar"; printf '%s %s\n' "$V" "$SUM" > "$HERE.new/version"; chmod -R go-w "$HERE.new"
  else rm -rf "${HERE:?}.new"; cp -r "$HERE" "$HERE.new"; fi
  rm -rf "${W:?}"; W=

  say "Проверяю, что дополнение подойдёт к этому боту"
  (cd / && PYTHONPATH="$APP" PYTHONDONTWRITEBYTECODE=1 timeout 60 "$py" "$HERE.new/svyaz_check.py") || { rm -rf "${HERE:?}.new"; die "бот здесь другой версии. Ничего не менял. Пришли мне этот экран"; }

  say "Ставлю"
  [ ! -d "$HERE" ] || { was=yes; rm -rf "${HERE:?}.old"; mv "$HERE" "$HERE.old"; }
  mv "$HERE.new" "$HERE"
  back(){
    printf '\nНе получилось, возвращаю как было\n'; journalctl -u "$UNIT" -n 15 --no-pager -o cat 2>/dev/null || true; rm -rf "${HERE:?}"
    if [ "$was" = yes ] && [ -f "$DROP" ]; then mv "$HERE.old" "$HERE"; else plain; rm -rf "${HERE:?}.old"; fi
    systemctl restart "$UNIT" || true; echo "Бот общего чата запущен так, как был до этой команды. Пришли мне этот экран."
  }
  trap 'r=$?; [ $r = 0 ] || back' EXIT
  mkdir -p "$SYS/$UNIT.service.d"
  printf '# «Связь»: svyaz_boot.py запускает бота как обычно и подключает к нему svyaz.py. Убрать: svyaz.sh --undo\n[Service]\nExecStart=\nExecStart=%s %s%s\n' "$py" "$HERE/svyaz_boot.py" "$conf" > "$DROP"
  systemctl daemon-reload; t0=$(date +%s); since=$(date '+%Y-%m-%d %H:%M:%S'); systemctl restart "$UNIT"
  healthy || exit 1
  note=; for _ in $(seq 1 10); do note=$(journalctl -u "$UNIT" --since "$since" --no-pager -o cat 2>/dev/null | grep '^svyaz: ' | tail -1 || true); [ -z "$note" ] || break; sleep "${SV_STEP:-2}"; done
  case "$note" in "svyaz: файлы ходят"*) echo "  бот: ${note#svyaz: }";; *) echo "  ${note:-в журнале бота нет строки дополнения}"; exit 1;; esac
  wait_for line "$t0" 45 || { note=$(state trouble "$t0"); echo "  бот не вышел на связь с Discord. ${note}"; exit 1; }
  trap - EXIT; rm -rf "${HERE:?}.old"; echo "  бот на связи с Discord"
  if wait_for game "$t0" "${SV_GAME:-60}"; then echo "  и с игрой тоже"; else echo "  игра пока не отозвалась. Если её сервер выключен, это нормально: соединится сама"; fi
  note=$(state trouble "$t0"); [ -z "$note" ] || echo "  бот говорит: $note"
  say "Готово"
  printf '  Осталось запустить эту же команду на сервере игры: там она проверит мод и ffmpeg.\n\n  %s\n\n  Вернуть как было: эта же команда здесь, в конце  --undo\n' "$ONE"
}

# ================================================================= сервер игры
game(){
  say "Сервер игры"
  command -v python3 >/dev/null || die "нет python3: apt install -y python3"
  local k v mod= line= files= own= ready=
  while IFS='=' read -r k v; do case "$k" in mod) mod=$v;; line) line=$v;; files) files=$v;; own) own=$v;; esac; done < <(python3 -I - "$GAME" <<'P'
import glob, json, sys, urllib.request, zipfile
home, mod = sys.argv[1], ""
for f in glob.glob(home + "/mods/*.jar"):
    try:
        with zipfile.ZipFile(f) as z:
            d = json.loads(z.read("fabric.mod.json"), strict=False)
        if d.get("id") == "monolith_f35b":
            mod = str(d.get("version") or "")
    except (OSError, ValueError, KeyError, zipfile.BadZipFile):
        pass
print("mod=" + mod)
try:
    b = json.load(open(home + "/monolith/bridge.json", encoding="utf-8-sig"))
except FileNotFoundError:
    b = {}
except (OSError, ValueError):
    print("line=broken")
    sys.exit()
word, api = str(b.get("telegram_token") or "").strip(), str(b.get("telegram_api") or "https://api.telegram.org").strip().rstrip("/")
print("files=" + ("off" if b.get("files") is False else "on"))
print("own=" + " и ".join(n for n, k in (("Telegram", "telegram_token"), ("Discord", "discord_token")) if str(b.get(k) or "").strip()))
if not word:
    print("line=none")
    sys.exit()
gate, proxy = word.startswith("7770001:"), str(b.get("proxy") or "").strip()
net = urllib.request.build_opener(urllib.request.ProxyHandler({} if gate or not proxy else {"http": "http://" + proxy, "https": "http://" + proxy}))
try:
    with net.open(api + "/bot" + word + "/getMe", timeout=12) as r:
        me = json.load(r)["result"]
except (OSError, ValueError, KeyError):
    me = None
print("line=" + (("gate-new" if (me.get("monolith") or {}).get("files") else "gate-old") if gate and me else "gate-silent" if gate else "bot" if me else "bot-silent"))
P
  )
  if [ -z "$mod" ]; then bad "мода MONOLITH в $GAME/mods нет"
  elif [ "$(printf '%s\n9.17.0\n' "$mod" | sort -V | head -1)" = 9.17.0 ]; then good "мод $mod"
  else bad "мод $mod, а музыка и видео в КПК идут с 9.17.0. Обнови его: bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/mod.sh)"; fi
  if ! command -v "${SV_FFMPEG:-ffmpeg}" >/dev/null 2>&1; then
    echo "  ffmpeg здесь нет, без него в КПК не идут видео, гифки и стикеры. Ставлю, это минута-две"
    if command -v apt-get >/dev/null 2>&1 && (apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq ffmpeg) >/dev/null 2>&1; then :; fi
  fi
  if command -v "${SV_FFMPEG:-ffmpeg}" >/dev/null 2>&1; then good "ffmpeg. Сервер перезапускать не нужно, мод заметит его сам за минуту"; else bad "ffmpeg не поставился. Набери сам: apt-get update && apt-get install -y ffmpeg"; fi
  case "$line" in
    gate-new) good "линия к боту общего чата, и файлы он носит"; ready=yes;;
    gate-old) bad "бот общего чата на связи, но файлы ещё не носит: запусти эту же команду на сервере сайта";;
    gate-silent) bad "бот общего чата не отвечает. Запусти эту же команду на сервере сайта: она покажет, что с ним";;
    bot) good "в игре свои боты ($own), файлы они носят сами"; ready=yes;;
    bot-silent) bad "бот Telegram, который стоит в игре, не отвечает: смотри КПК → «Связь», там написано почему";;
    broken) bad "файл $GAME/monolith/bridge.json не читается: в нём ошибка. Пришли мне этот экран";;
    *) if [ -n "$own" ]; then good "в игре свой бот ($own), файлы он носит сам"; ready=yes; else bad "игра не соединена ни с Telegram, ни с Discord"; fi;;
  esac
  [ "$files" != off ] || { bad "в $GAME/monolith/bridge.json файлы выключены: поставь \"files\": true и набери в консоли  monolith reload"; ready=; }
  if [ -n "$ready" ]; then say "Готово"; printf '  Кинь в группу голосовое и песню: через минуту они в КПК, «Чат» и «Музыка».\n  И наоборот: микрофон и «Файл» в чате КПК уходят в Telegram и Discord.\n'; else say "Осталось то, что выше отмечено словом «нет»"; fi
}

there=
if [ -d "$APP/monolith_discord" ] && systemctl cat "$UNIT" >/dev/null 2>&1; then there=yes; site "${1:-}"; fi
if [ -d "$GAME/mods" ] && [ "${1:-}" != --undo ]; then there=yes; game; fi
[ -n "$there" ] || die "здесь нет ни бота общего чата ($APP), ни сервера игры ($GAME). Запусти меня на сервере сайта, потом на сервере игры"
