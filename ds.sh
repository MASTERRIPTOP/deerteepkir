#!/usr/bin/env bash
# MONOLITH: бот для Discord. Кнопка «Играть» для игроков со всего мира и общий чат Discord с Telegram. Запускать на сервере сайта (VPS 1).
#     bash ds.sh             поставить или обновить
#     bash ds.sh --tokens    ввести токены заново
#     bash ds.sh --status    что с ботом
#     bash ds.sh --undo      убрать бота и вернуть всё, как было
# Базу, пароли и бота заявок не трогает. Перед заменой файлов делает копию, при ошибке возвращает прежнее.
set -euo pipefail
export LC_ALL=C.UTF-8
V=1.0.0; SUM=cb186145da84618a1265a7f861495625a8954d3b50a0a8cd15067686f1e4dbbe
SRC=${DS_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/c30c06b6bc718cab1184e6feeab638bda087677a}
NETS="enru.bin:184cb5cda528eeefc0f75f5d0035d787b71d74af135e3c5608d01ae02ecfb920 enru.spm:56ee63e14e8cb926c394242adc3ed7cc602644c3d33058cff2ce2959d52a6258 ruen.bin:b1d85c13cfbb05e1d326dd6f0fb5ef270a2011b547450260f96567a93f446c94 ruen.spm:93bdc941b16e523695c319f74778bca9fd8b75a25ad75020cdc98aef74cdc0fc"
BOT=${DS_BOT:-/root/monolith-bot}; WWW=/var/www/monolith-arsenal; STORE=/var/www/monolith-store
APP=/opt/monolith-discord; CONF=/etc/monolith-discord; DATA=/var/lib/monolith-discord; KEEP=/root/monolith-discord-backup; UNIT=/etc/systemd/system/monolith-discord.service
OLDLINK=cVQAe7dBY; NEWLINK=monolitharsenal; HOMESERVER=1567975236194930851; T=; STAGE=
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
sum(){ sha256sum < "$1" | cut -c1-64; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -f "$BOT/main.py" ] && [ -f "$BOT/pack.py" ] || die "здесь нет бота заявок ($BOT). Это точно сервер сайта?"
PY=$BOT/venv/bin/python3; [ -x "$PY" ] || PY=$(command -v python3) || die "нет python3"
"$PY" -c 'import sys; sys.exit(sys.version_info < (3, 9))' || die "нужен Python 3.9 или новее"
ask(){ (cd "$BOT" && PYTHONPATH="${LIB:-$APP}" PYTHONDONTWRITEBYTECODE=1 SITE_DIR="$BOT" "$PY" -m monolith_discord.check "$@"); }
conf(){ [ ! -f "$CONF/discord.env" ] || sed -n "s/^$1=//p" "$CONF/discord.env" | head -1; }

# вернуть прежние файлы: только те, которые после нас никто не менял
back(){
  local want path now
  [ -f "$KEEP/list" ] || return 0
  while read -r want path; do
    now=$([ -f "$path" ] && sum "$path" || echo -)
    if [ "$now" = "$want" ]; then cat "$KEEP/files$path" > "$path"; else echo "  $path после нас изменился, не трогаю"; fi
  done < "$KEEP/list"
  rm -rf "$KEEP"
}
services(){ systemctl restart monolith-api monolith-bot; }
case "${1:-}" in
  --status) ask status "$DATA/status.json" || true; echo; systemctl status monolith-discord --no-pager -n 12 || true; exit 0;;
  --undo)
    read -rp "Убрать бота Discord и вернуть прежние файлы сайта? Каналы в Discord останутся. Напиши да: " a; [ "$a" = да ] || exit 1
    systemctl disable -q --now monolith-discord 2>/dev/null || true; rm -f "$UNIT"; systemctl daemon-reload; ufw delete allow in on tailscale0 to any port 25590 proto tcp >/dev/null 2>&1 || true
    back; rm -rf "$APP" "$WWW/img/discord"; services; echo "Готово. Токены и память бота остались в $CONF и $DATA: удали их сам, если бот больше не нужен."; exit 0;;
  --tokens|"") ;;
  *) die "не понимаю $1";;
esac

field(){ "$PY" - "$DATA/status.json" "$1" <<'P' 2>/dev/null || true
import json, sys
d = json.load(open(sys.argv[1], encoding="utf-8"))
v = {"line": d["line"], "guild": d["guild"], "play": d["play"], "chat": d["chat"], "group": (d["telegram"] or {}).get("group"), "trouble": "; ".join(d["trouble"])}[sys.argv[2]]
print(v if v and v is not True else "yes" if v else "")
P
}
wait_for(){ local i; for i in $(seq 1 "$2"); do [ -z "$(field "$1")" ] || return 0; systemctl is-active -q monolith-discord || return 1; sleep 2; done; return 1; }

T=$(mktemp -d /var/tmp/ds.XXXXXX); chmod 700 "$T"
stop(){
  local c=$?; trap - EXIT; [ "$c" != 0 ] || { rm -rf "$T"; exit 0; }
  if [ -n "$STAGE" ]; then
    say "Не получилось. Возвращаю как было"
    if [ -d "$T/was" ]; then          # только то, что тронул этот запуск
      (cd "$T/was" && find . -type f -print0) | while IFS= read -r -d '' f; do cat "$T/was/$f" > "/${f#./}"; done
      if [ -s "$T/list.was" ]; then cp "$T/list.was" "$KEEP/list"; else rm -rf "$KEEP"; fi; services || true
    fi
    if [ -d "$APP.old" ]; then
      rm -rf "$APP"; mv "$APP.old" "$APP"; LIB=$APP; rm -f "$DATA/status.json"; systemctl restart monolith-discord 2>/dev/null || true
      if wait_for line 20; then echo "  Прежний бот снова работает."; else echo "  Прежний бот запускается. Проверь через минуту: bash ds.sh --status"; fi
    elif [ -d "$T/new" ] || [ -f "$UNIT" ]; then systemctl disable -q --now monolith-discord 2>/dev/null || true; rm -rf "$UNIT" "$APP"; systemctl daemon-reload; fi
  fi
  rm -rf "$T"; echo "Сайт и бот заявок работают как раньше. Пришли мне этот экран."; exit "$c"
}
trap stop EXIT

# ---------- скачать и открыть ----------
free=$(df -Pm /opt | awk 'NR==2{print $4}'); [ "$free" -ge 300 ] || die "мало места: $free МБ"
if [ ! -f "$APP/version" ] || [ "$(cat "$APP/version")" != "$V $SUM" ]; then
  say "Скачиваю"
  curl -fsSL --retry 5 --retry-delay 3 -o "$T/ds.bin" "$SRC/ds.bin" || die "не скачалось, попробуй ещё раз"
  for i in 1 2 3; do
    read -rsp "Пароль от мода (вставь, его не видно): " pw; echo; pw=${pw//[[:space:]]/}
    if DS_PW="$pw" openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -pass env:DS_PW -in "$T/ds.bin" -out "$T/ds.tgz" 2>/dev/null && [ "$(sum "$T/ds.tgz")" = "$SUM" ]; then break; fi
    [ "$i" != 3 ] || die "пароль не подошёл три раза. Запусти меня ещё раз"; echo "Не подошёл, попробуй ещё."
  done
  mkdir "$T/new"; tar -C "$T/new" -xzf "$T/ds.tgz"; mkdir -p "$T/new/tongue"
  if [ "$(uname -m)" = x86_64 ]; then
    for one in $NETS; do
      n=${one%%:*}; s=${one##*:}
      if [ -f "$APP/tongue/$n" ] && [ "$(sum "$APP/tongue/$n")" = "$s" ]; then cp "$APP/tongue/$n" "$T/new/tongue/"; continue; fi
      echo "  переводчик: $n"; curl -fsSL --retry 5 --retry-delay 3 -o "$T/net.gz" "$SRC/tongue/$n.gz" || die "не скачалось, попробуй ещё раз"
      gzip -dc "$T/net.gz" > "$T/new/tongue/$n"; [ "$(sum "$T/new/tongue/$n")" = "$s" ] || die "файл $n скачался битым, попробуй ещё раз"
    done
  else rm -f "$T/new/tongue/tongue"; echo "  у этого сервера другой процессор: чат будет без перевода"; fi
  printf '%s %s\n' "$V" "$SUM" > "$T/new/version"; chmod -R go-w "$T/new"
fi
LIB=$T/new; [ -d "$LIB" ] || LIB=$APP

say "Проверяю базу и выдачу сборки"
ask site || die "бот не подходит к этому серверу"
if [ -x "$LIB/tongue/tongue" ]; then ask tongue "$LIB/tongue" || { echo "  переводчик не заработал, чат будет без перевода"; rm -f "$LIB/tongue/tongue"; }; fi

# ---------- токены ----------
SITE_TOKEN=$(cd "$BOT" && "$PY" -c 'import config; print(config.BOT_TOKEN)' 2>/dev/null || true); export SITE_TOKEN
PROXY=${PROXY:-$(conf PROXY)}; export PROXY
for k in DISCORD_API TELEGRAM_API; do v=${!k:-$(conf "$k")}; if [ -n "$v" ]; then export "$k=$v"; else unset "$k"; fi; done
D=$(conf DISCORD_TOKEN); C=$(conf CHAT_TOKEN); [ "${1:-}" != --tokens ] || { D=; C=; }
if [ -z "$D" ]; then
  say "Токен бота Discord"
  echo "  1. Открой https://discord.com/developers/applications и нажми New Application, имя: MONOLITH"
  echo "  2. Слева раздел Bot, кнопка Reset Token, потом Copy"
  for i in 1 2 3 4 5; do
    read -rsp "Токен Discord (вставь, его не видно): " D; echo
    if r=$(printf '%s\n' "$D" | ask discord); then break; fi
    echo "  $r"; D=; [ "$i" != 5 ] || die "не вышло с токеном Discord. Запусти меня ещё раз, когда будет новый"
  done
else r=$(printf '%s\n' "$D" | ask discord) || die "$r Ввести новый: bash ds.sh --tokens"; fi
D=$(printf %s "$D" | tr -d "[:space:]\"'<>"); read -r _ ID READS NAME <<< "$r"; echo "  Бот в Discord: ${NAME//_/ }"
[ "$READS" = reads ] || echo "  ОСТАЛОСЬ: на той же странице Bot включи Message Content Intent и сохрани. Без него бот не видит, что пишут в чате."
if [ -z "$C" ]; then
  say "Токен бота Telegram для чата"
  echo "  Это отдельный новый бот, не бот заявок: @BotFather, команда /newbot, имя MONOLITH чат, адрес на твой вкус (кончается на bot)."
  for i in 1 2 3 4 5; do
    read -rsp "Токен Telegram (вставь, его не видно; просто Enter, если чат потом): " C; echo; [ -n "$C" ] || break
    if r=$(printf '%s\n' "$C" | ask telegram); then break; fi
    echo "  $r"; C=; [ "$i" != 5 ] || { echo "  Пропускаю. Потом: bash ds.sh --tokens"; break; }
  done
else r=$(printf '%s\n' "$C" | ask telegram) || die "$r Ввести новый: bash ds.sh --tokens"; fi
TG=; if [ -n "$C" ]; then C=$(printf %s "$C" | tr -d "[:space:]\"'<>"); read -r _ TG HEARS <<< "$r"; echo "  Бот чата в Telegram: @$TG"; fi
if g=$(ask server "$NEWLINK"); then read -r _ G GN <<< "$g"; echo "  Сервер Discord: $GN"; else G=$(conf DISCORD_GUILD); G=${G:-$HOMESERVER}; fi

# ---------- файлы ----------
swap(){   # чем заменить, что заменить; прежнее лежит в копии
  local new=$1 path=$2
  [ -f "$T/was$path" ] || { mkdir -p "$T/was$(dirname "$path")"; cp -a "$path" "$T/was$path"; }
  if ! grep -qF " $path" "$KEEP/list" 2>/dev/null; then mkdir -p "$KEEP/files$(dirname "$path")"; cp -a "$path" "$KEEP/files$path"; fi
  cat "$new" > "$path"; { grep -vF " $path" "$KEEP/list" 2>/dev/null || true; echo "$(sum "$path") $path"; } > "$KEEP/list.tmp"; mv "$KEEP/list.tmp" "$KEEP/list"
}
mkdir -p "$KEEP" "$CONF" "$DATA"; chmod 700 "$KEEP" "$CONF" "$DATA"; [ ! -f "$KEEP/list" ] || cp "$KEEP/list" "$T/list.was"; STAGE=files; touched=
if [ -d "$T/new" ]; then
  say "Выдача сборки: игроки Discord и языки"
  while read -r old new f; do
    now=$(sum "$BOT/$f")
    if [ "$now" = "$new" ]; then echo "  $f уже новый"
    elif [ "$now" = "$old" ] || grep -q "^$now $BOT/$f\$" "$KEEP/list" 2>/dev/null; then swap "$T/new/site/$f" "$BOT/$f"; touched=1; echo "  $f обновлён"
    else echo "  $f на сервере другой, оставляю его: всё будет работать, но сборка у иностранцев откроется на русском. Напиши мне об этом."; fi
  done < "$T/new/site/sums.txt"
  (cd "$BOT" && PYTHONDONTWRITEBYTECODE=1 "$PY" - <<'P'
import ast
for f in ("pack.py", "mc_panel.py"): ast.parse(open(f, encoding="utf-8").read())
P
  ) || die "файлы не читаются"
  say "Картинки бота на сайте"
  own=$(stat -c '%U:%G' "$WWW/index.html" 2>/dev/null || echo www-data:www-data); install -d -m 755 -o "${own%:*}" -g "${own#*:}" "$WWW/img" "$WWW/img/discord" "$WWW/img/discord/faces"
  cp "$T/new/web/play.jpg" "$WWW/img/discord/"; cp "$T/new/web/faces/"*.png "$WWW/img/discord/faces/"; chown -R "$own" "$WWW/img/discord"; find "$WWW/img/discord" -type f -exec chmod 644 {} +
fi
say "Ссылка на Discord: discord.gg/$NEWLINK"
n=0
while IFS= read -r f; do sed "s/$OLDLINK/$NEWLINK/g" "$f" > "$T/f"; swap "$T/f" "$f"; echo "  $f"; n=$((n + 1)); case "$f" in "$BOT"/*|/opt/*) touched=1;; esac
done < <(for d in "$WWW" "$STORE" "$BOT" /opt/monolith-discussion /opt/monolith-site-editor /opt/monolith-cms; do [ -d "$d" ] && grep -rIl --exclude-dir=venv --exclude-dir=.git --exclude-dir=__pycache__ --exclude='*.db*' --exclude='*.log' -e "$OLDLINK" "$d" 2>/dev/null; done || true)
[ "$n" != 0 ] || echo "  старой ссылки нигде нет"
# базы не трогаем, но скажем, если ссылка есть и там
for f in $(for d in "$WWW" "$STORE" "$BOT" /opt/monolith-discussion /opt/monolith-site-editor /opt/monolith-cms /var/lib/monolith*; do [ -d "$d" ] && find "$d" -maxdepth 4 \( -name '*.db' -o -name '*.sqlite*' \) -size -300M 2>/dev/null; done || true); do
  if grep -qa "$OLDLINK" "$f" 2>/dev/null; then echo "  старая ссылка есть ещё в базе $f. Если увидишь её где-нибудь на сайте, напиши мне."; fi
done
health(){ local i; for i in $(seq 1 30); do if curl -fsS --max-time 3 http://127.0.0.1:3000/api/health 2>/dev/null | grep -q '"ok"'; then return 0; fi; sleep 1; done; return 1; }
if [ -n "$touched" ]; then
  say "Перезапускаю сайт и бота заявок"
  services; health || { journalctl -u monolith-api -n 20 --no-pager -o cat; die "сайт не ответил"; }
  r0=$(systemctl show -p NRestarts --value monolith-bot); sleep 10; systemctl is-active -q monolith-bot && [ "$(systemctl show -p NRestarts --value monolith-bot)" = "$r0" ] || { journalctl -u monolith-bot -n 25 --no-pager -o cat; die "бот заявок не поднялся"; }
  echo "  работают"
fi

# ---------- служба ----------
say "Запускаю бота"
(umask 077; { echo "# Настройки бота Discord. Токены это ключи: никому не показывай."
  printf 'DISCORD_TOKEN=%s\nCHAT_TOKEN=%s\nDISCORD_GUILD=%s\nDISCORD_INVITE=https://discord.gg/%s\nSITE_DIR=%s\nDATA_DIR=%s\n' "$D" "$C" "$G" "$NEWLINK" "$BOT" "$DATA"
  [ -z "$PROXY" ] || printf 'PROXY=%s\n' "$PROXY"; for k in DISCORD_API DISCORD_GATEWAY TELEGRAM_API ART_URL; do v=${!k:-$(conf $k)}; [ -z "$v" ] || printf '%s=%s\n' "$k" "$v"; done; } > "$CONF/discord.env.new")
mv "$CONF/discord.env.new" "$CONF/discord.env"
if [ -d "$T/new" ]; then systemctl stop monolith-discord 2>/dev/null || true; rm -rf "$APP.old"; [ ! -d "$APP" ] || mv "$APP" "$APP.old"; rm -rf "$T/new/site" "$T/new/web"; mv "$T/new" "$APP"; chown -R root:root "$APP"; chmod 755 "$APP"; fi
cat > "$UNIT" <<U
[Unit]
Description=MONOLITH: Discord and the common chat with Telegram
After=network-online.target
Wants=network-online.target
StartLimitIntervalSec=0

[Service]
WorkingDirectory=$BOT
Environment=PYTHONPATH=$APP PYTHONUNBUFFERED=1 PYTHONDONTWRITEBYTECODE=1
ExecStart=$PY -m monolith_discord.main $CONF/discord.env
Restart=always
RestartSec=5
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=full
ProtectKernelTunables=true
ProtectControlGroups=true
MemoryMax=500M

[Install]
WantedBy=multi-user.target
U
LIB=$APP; rm -f "$DATA/status.json"; systemctl daemon-reload; systemctl enable -q monolith-discord; systemctl restart monolith-discord
if command -v ufw >/dev/null && ufw status 2>/dev/null | grep '^Status: active' >/dev/null; then ufw allow in on tailscale0 to any port 25590 proto tcp comment 'MONOLITH: the chat of the game' >/dev/null || true; fi   # только из своей частной сети
wait_for line 30 || { ask status "$DATA/status.json" || true; journalctl -u monolith-discord -n 25 --no-pager -o cat; die "бот не вышел на связь с Discord"; }
STAGE=; rm -rf "$APP.old"; echo "  на связи"
trap 'rm -rf "$T"; echo; echo "Бот уже работает, остальное можно сделать потом. Что с ним: bash ds.sh --status"' EXIT

# ---------- пригласить ----------
if [ -z "$(field guild)" ] && ! wait_for guild 3; then
  say "Пригласи бота на свой сервер Discord"
  echo "  Открой ссылку и нажми «Авторизовать»:"; echo
  echo "https://discord.com/oauth2/authorize?client_id=$ID&scope=bot+applications.commands&permissions=2252180723985488&guild_id=$G&disable_guild_select=true"; echo
  echo "  Жду тебя здесь до 10 минут. Можно и закрыть: бот всё сделает сам, когда придёт."
  wait_for guild 300 || true
fi
[ -z "$(field guild)" ] || { wait_for play 15 || true; echo; echo "  Бот на сервере «$(field guild)»"; [ -z "$(field play)" ] || echo "  Кнопка «Играть»: канал #$(field play)"; [ -z "$(field chat)" ] || echo "  Общий чат: канал #$(field chat)"; }
if [ -n "$TG" ] && [ -z "$(field group)" ]; then
  say "Добавь бота чата в группу Telegram"
  echo "  Открой ссылку, выбери группу и подтверди. Добавлять должен ты, со своего аккаунта админа:"; echo
  echo "https://t.me/$TG?startgroup=here&admin=delete_messages"; echo
  echo "  Жду до 10 минут. Можно закрыть и сделать это потом."
  wait_for group 300 || true
fi
trap - EXIT; rm -rf "$T"
printf '\n\033[1;32mГОТОВО.\033[0m\n'; ask status "$DATA/status.json" || true
printf '\nНастройка в Discord:  /setup\nЧто с ботом:          bash ds.sh --status\nВернуть как было:     bash ds.sh --undo\n'
[ -n "${DS_QUIET:-}" ] || printf '\nОсталось соединить чат игры и поменять ссылку в КПК. На сервере игры:\n\ncurl -fsSL %s/igra.sh -o igra.sh && bash igra.sh\n' "$SRC"
