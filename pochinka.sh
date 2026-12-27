#!/usr/bin/env bash
# MONOLITH: починка сервера. Самолёт взрывается один раз, и взрыв соседа больше не роняет сервер. Запускать на сервере игры.
#     bash pochinka.sh           поставить
#     bash pochinka.sh --undo    убрать
# Делает одно: кладёт в папку mods маленький мод для сервера. Мир не трогает, сборка у игроков остаётся прежней.
set -euo pipefail
export LC_ALL=C.UTF-8
V=1.0.0; SUM=7bc02e7fce8af5f8ff4baf465462f49a3c138f360dd6f7bb8145a6cc60e28a0d
URL=${FIX_URL:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/7f2658a4d813c0e25983e916916f65be070505aa/monolith-fix-$V.jar}
DIR=${MONOLITH_DIR:-/opt/monolith}; F=$DIR/mods/monolith-fix-$V.jar; T=
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
sum(){ sha256sum < "$1" | cut -c1-64; }
[ "$(id -u)" = 0 ] || die "нужен root"
ls "$DIR"/mods/monolith-aviation*.jar >/dev/null 2>&1 && [ -f /etc/systemd/system/monolith.service ] || die "здесь нет сервера MONOLITH. Запусти меня на сервере игры"
said(){ journalctl -u monolith --since "$since" -o cat --no-pager 2>/dev/null; }
# перезапустить и дождаться, пока сервер скажет, что готов: 0 да, 1 нет
start(){
  local i n; since=$(date '+%Y-%m-%d %H:%M:%S'); sleep 1; systemctl reset-failed monolith 2>/dev/null || true; n=$(systemctl show -p NRestarts --value monolith); systemctl start monolith
  for i in $(seq 1 100); do
    if said | grep -F 'Done (' >/dev/null; then return 0; fi
    if [ "$(systemctl show -p NRestarts --value monolith)" -gt "$((n + 1))" ] || systemctl is-failed -q monolith; then return 1; fi
    [ $((i % 6)) != 0 ] || echo "  запускается, прошло $((i * 3)) с"; sleep 3
  done; return 1
}
if [ "${1:-}" = --undo ]; then
  [ -f "$F" ] || die "починка и так не стоит"
  say "Убираю починку"; systemctl stop monolith; rm -f "$F"; if start; then echo "Готово, сервер работает без неё."; exit 0; else die "сервер не ответил. Пришли мне: journalctl -u monolith -n 60"; fi
elif [ -n "${1:-}" ]; then die "не понимаю $1"; fi
if [ -f "$F" ] && [ "$(sum "$F")" = "$SUM" ]; then echo "Починка уже стоит."; exit 0; fi
say "Скачиваю"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
curl -fsSL --retry 5 --retry-delay 2 -o "$T/fix.jar" "$URL" || die "не скачалось, попробуй ещё раз"
[ "$(sum "$T/fix.jar")" = "$SUM" ] || die "файл скачался битым, попробуй ещё раз"
say "Останавливаю сервер, кладу починку и запускаю"
systemctl stop monolith; rm -f "$DIR"/mods/monolith-fix-*.jar; install -m 644 "$T/fix.jar" "$F"; chown --reference="$DIR/mods" "$F"
if start && said | grep -E 'monolith_fix' >/dev/null; then printf '\n\033[1;32mГОТОВО.\033[0m Сервер работает с починкой, можно заходить.\nУбрать её: bash pochinka.sh --undo\n'
else
  say "С починкой не запустился, убираю её"; said | grep -v '^\s*at ' | tail -n 30 > /root/pochinka-oshibka.txt || true
  systemctl stop monolith; rm -f "$F"; if start; then echo "Сервер снова работает как раньше."; fi; echo "Пришли мне: cat /root/pochinka-oshibka.txt"; exit 1
fi
