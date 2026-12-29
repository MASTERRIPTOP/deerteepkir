#!/usr/bin/env bash
# MONOLITH: заводы и поезда. Запускать на сервере игры.
#     bash zavod.sh           поставить или обновить
#     bash zavod.sh --undo    убрать (станки, ленты и поезда из мира при этом пропадут)
# Кладёт в папку mods один мод рядом с основным и перезапускает сервер. Не запустился с ним, вернёт всё как было.
set -euo pipefail
export LC_ALL=C.UTF-8
V=1.1.0; SUM=2ad1f7133c8e8b7462509305da4aaf47fe8c0e1f8fe94cfde88eab76656ab30e; BOX=5c0f61016e0f4bd4589e5d309e206be0c10e158e7bfade49ca9421d9d530c4c0
URL=${WORKS_URL:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/b79b31953fe0c61c1cc82d4647bce8e770d0bfa2/zavod.bin}
DIR=${MONOLITH_DIR:-/opt/monolith}; F=$DIR/mods/monolith-works-$V.jar; T=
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
stop(){
  if command -v monolith >/dev/null && systemctl is-active -q monolith; then echo "  предупреждаю игроков, перезапуск через ${WORKS_WAIT:-20} с"; monolith cmd "say Сервер перезапустится через ${WORKS_WAIT:-20} секунд" >/dev/null 2>&1 || true; sleep "${WORKS_WAIT:-20}"; fi
  systemctl stop monolith
}
if [ "${1:-}" = --undo ]; then
  ls "$DIR"/mods/monolith-works-*.jar >/dev/null 2>&1 || die "мод и так не стоит"
  printf 'Уберу мод. Все станки, ленты и поезда из мира пропадут, вернуть их будет нельзя. Напиши да: '; read -r a </dev/tty || a=; [ "$a" = да ] || die "ничего не тронул"
  say "Убираю"; stop; rm -f "$DIR"/mods/monolith-works-*.jar; if start; then echo "Готово, сервер работает без него."; exit 0; else die "сервер не ответил. Пришли мне: journalctl -u monolith -n 60"; fi
elif [ -n "${1:-}" ]; then die "не понимаю $1"; fi
if [ -f "$F" ] && [ "$(sum "$F")" = "$SUM" ]; then echo "Эта версия уже стоит."; exit 0; fi
say "Скачиваю"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
curl -fsSL --retry 5 --retry-delay 2 -o "$T/box" "$URL" || die "не скачалось, попробуй ещё раз"
[ "$(sum "$T/box")" = "$BOX" ] || die "файл скачался битым, попробуй ещё раз"
for i in 1 2 3 4 5; do
  if [ -n "${WORKS_PW:-}" ]; then P=$WORKS_PW; else printf 'Пароль от мода (его видно не будет): '; read -rs P </dev/tty || P=; echo; fi
  P=$(printf %s "$P" | tr -d '[:space:]')
  if P="$P" openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -pass env:P -in "$T/box" -out "$T/works.jar" 2>/dev/null && [ "$(sum "$T/works.jar")" = "$SUM" ]; then break; fi
  rm -f "$T/works.jar"; [ -z "${WORKS_PW:-}" ] || die "пароль не подходит"; echo "Не подходит, попробуй ещё раз"
done
[ -f "$T/works.jar" ] || die "пароль не подошёл, сервер я не трогал"
say "Ставлю и перезапускаю сервер"
stop; mkdir -p "$T/old"; mv "$DIR"/mods/monolith-works-*.jar "$T/old/" 2>/dev/null || true
install -m 644 "$T/works.jar" "$F"; chown --reference="$DIR/mods" "$F"
if start && said | grep -E 'monolith_works' >/dev/null; then
  printf '\n\033[1;32mГОТОВО.\033[0m Мод стоит, версия %s.\n' "$V"
  echo "Игрокам нужно заново скачать сборку, без неё сервер теперь не пустит."
  echo "Готовый завод: встань на ровное место и напиши в игре /zavod"
  echo "Кольцо с поездом, который ездит сам: ровное место 110 на 50 блоков и /poezd"
else
  say "С новым модом не запустился, возвращаю как было"; said | grep -v '^\s*at ' | tail -n 40 > /root/zavod-oshibka.txt || true
  systemctl stop monolith; rm -f "$F"; mv "$T"/old/*.jar "$DIR/mods/" 2>/dev/null || true; if start; then echo "Сервер снова работает как раньше."; fi; echo "Пришли мне: cat /root/zavod-oshibka.txt"; exit 1
fi
