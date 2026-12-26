#!/usr/bin/env bash
# Ставит на сервер MONOLITH мод 8.1.0 с замком (арена, трофеи с эвакуатором, повтор убийства, наводка без мобов).
# Модели и скины в файле зашифрованы, ключ игрокам выдаёт только этот сервер, когда пустит в игру.
# Сервер скачивает мод сам. Файл заперт паролем, пароль есть только у владельца.
#     bash mod.sh
# Перед установкой делает копию мира. Не запустится с новым модом: вернёт прежний. Прежний мод не удаляет, он лежит в mods-old.
set -euo pipefail
export LC_ALL=C.UTF-8
V=8.1.0; SUM=f3babb8dc8e08db71006872b2c3d5a488bebf296b6a36a368f3d3e7a70186a26; JAR=bb1de9845bd81b252874ae97e92868fa3c1b7298007c752ea222ad8fa425c298; PARTS="00 01"; N=2
SRC=${MOD_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/2a3bf05c8af9b191f97140cf5ab753b5e364add7}
DIR=/opt/monolith; F=monolith-aviation-$V.jar; B=mod-$V.tar; W=/var/tmp/monolith-mod; G=$DIR/config/monolith; HOME_KEY=/root/monolith-hozyain; OLD=; NEW=
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
sum(){ sha256sum < "$1" | cut -c1-64; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -d "$DIR/mods" ] && [ -f /etc/systemd/system/monolith.service ] || die "здесь нет сервера MONOLITH"
if [ -s /var/lib/monolith-pereezd/pid ] && grep -s pereezd "/proc/$(cat /var/lib/monolith-pereezd/pid)/cmdline" >/dev/null; then die "ещё идёт переезд. Дождись ГОТОВО и запусти меня снова"; fi
if [ -f "$DIR/mods/$F" ] && [ "$(sum "$DIR/mods/$F")" = "$JAR" ] && [ -s "$G/server_permit.dat" ] && [ -s "$G/server_key.dat" ]; then echo "Мод $V с замком уже стоит."; exit 0; fi
# поверх более нового мода не ставим: техника, которой в этой версии нет, пропала бы из мира
for j in "$DIR"/mods/monolith-aviation*.jar; do
  [ -e "$j" ] || continue; have=$(basename "$j" .jar | grep -oE '[0-9]+\.[0-9]+\.[0-9]+$' || true); [ -n "$have" ] || continue
  if [ "$have" != "$V" ] && [ "$(printf '%s\n%s\n' "$have" "$V" | sort -V | tail -n 1)" = "$have" ]; then die "на сервере уже мод новее ($have). $V поверх него не ставлю: пропала бы техника, которой в $V нет"; fi
done

# запустился ли сервер после этого времени: 0 да, 1 нет
up(){
  local since=$1 i
  for i in $(seq 1 150); do
    if journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -F 'Done (' >/dev/null; then return 0; fi
    if [ "$(systemctl show -p NRestarts --value monolith)" -ge 2 ] || systemctl is-failed -q monolith; then return 1; fi
    [ $((i % 6)) != 0 ] || echo "  запускается, прошло $((i * 5)) с"; sleep 5
  done; return 1
}
# сервер открыл своё разрешение и готов выдавать ключ
armed(){ local i; for i in $(seq 1 20); do if journalctl -u monolith --since "$1" -o cat 2>/dev/null | grep -F "[guard] server permit loaded" >/dev/null; then return 0; fi; sleep 2; done; return 1; }
start(){ since=$(date '+%Y-%m-%d %H:%M:%S'); sleep 1; systemctl reset-failed monolith.service 2>/dev/null || true; systemctl start monolith.service; up "$since"; }
back(){
  local c=$?; trap - EXIT; [ "$c" != 0 ] || exit 0
  if [ -n "$OLD" ]; then
    say "С новым модом не вышло. Возвращаю прежний"
    journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -v '^\s*at ' | tail -n 40 > /root/mod-oshibka.txt || true
    systemctl stop monolith.service || true; [ -z "$NEW" ] || rm -f "$DIR/mods/$F" "$G/server_permit.dat" "$G/server_key.dat"
    [ ! -d "$OLD/config" ] || cp -a "$OLD/config/." "$G/"
    find "$OLD" -maxdepth 1 -name '*.jar' -exec mv -t "$DIR/mods/" {} +
    if start; then echo "Сервер снова работает с прежним модом."; else echo "И с прежним не запустился. Пришли мне: journalctl -u monolith -n 60"; fi
    echo "Пришли мне: cat /root/mod-oshibka.txt"
  fi
  exit "$c"
}
trap back EXIT

mkdir -p "$W"; chmod 700 "$W"; free=$(df -Pm "$W" | awk 'NR==2{print $4}'); [ "$free" -gt 3000 ] || die "мало места: $free МБ"
if [ ! -f "$W/$B" ] || [ "$(sum "$W/$B")" != "$SUM" ]; then
  say "Скачиваю мод $V"
  for p in $PARTS; do curl -fsSL --retry 5 --retry-delay 3 -C - -o "$W/$p" "$SRC/mod-$V.$p" || { rm -f "$W/$p"; curl -fsSL --retry 5 -o "$W/$p" "$SRC/mod-$V.$p" || die "не скачалось, попробуй ещё раз"; }; echo "  часть $((10#$p + 1)) из $N"; done
  for i in 1 2 3; do
    read -rsp "Пароль от мода (вставь, его не видно): " pw; echo; pw=${pw//[[:space:]]/}
    if (for p in $PARTS; do cat "$W/$p"; done) | MOD_PW="$pw" openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -pass env:MOD_PW -out "$W/$B" 2>/dev/null && [ "$(sum "$W/$B")" = "$SUM" ]; then break; fi
    rm -f "$W/$B"; [ "$i" != 3 ] || { for p in $PARTS; do rm -f "$W/$p"; done; die "пароль не подошёл три раза. Запусти меня ещё раз"; }; echo "Не подошёл, попробуй ещё."
  done
  for p in $PARTS; do rm -f "$W/$p"; done
fi
tar -C "$W" -xf "$W/$B"; [ "$(sum "$W/$F")" = "$JAR" ] || die "файл мода битый, запусти меня ещё раз"

say "Останавливаю сервер и делаю копию мира"
monolith cmd say "Ставим новый мод. Вернёмся через пару минут" >/dev/null 2>&1 || true; sleep 5
since=$(date '+%Y-%m-%d %H:%M:%S'); systemctl stop monolith.service
runuser -u minecraft -- "$DIR/backup.sh" now || echo "  копия мира не сделалась, идём дальше: мир на месте"
OLD=$DIR/mods-old/$(date +%Y-%m-%d_%H-%M-%S); mkdir -p "$OLD"
find "$DIR/mods" -maxdepth 1 \( -name 'monolith-aviation*.jar' -o -name 'monolith-physics*.jar' \) -print -exec mv -t "$OLD/" {} +       # физика теперь внутри мода
install -d -o minecraft -g minecraft "$DIR/config" "$G"; for f in server_permit.dat server_key.dat; do if [ -f "$G/$f" ]; then install -d -m 700 "$OLD/config"; mv "$G/$f" "$OLD/config/"; fi; done
NEW=1; install -m 644 -o minecraft -g minecraft "$W/$F" "$DIR/mods/$F"; for f in server_permit.dat server_key.dat; do install -m 600 -o minecraft -g minecraft "$W/$f" "$G/$f"; done
install -d -m 700 "$HOME_KEY"; install -m 600 "$W/owner_permit.dat" "$HOME_KEY/"; chown -R minecraft:minecraft "$DIR/mods-old"

say "Запускаю с модом $V. Первый раз это дольше"
start || exit 1
armed "$since" || { echo "  сервер не открыл замок"; exit 1; }
OLD=; rm -rf "$W"
printf '\n\033[1;32mГОТОВО.\033[0m На сервере мод %s, замок работает\n' "$V"; ls "$DIR/mods" | sed 's/^/  /'
printf '\nИгрокам нужен мод %s: файл mods/monolith-aviation-%s.jar из архива MONOLITH-%s.zip вместо старого.\nСо старым модом на сервер не пустит.\n\nБез этого сервера' "$V" "$V" "$V"; printf ' модели в сборке не открываются.\nСвоя копия ключа, для одиночной игры: %s/owner_permit.dat. Никому её не давай.\n' "$HOME_KEY"
