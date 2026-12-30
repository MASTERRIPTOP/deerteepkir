#!/usr/bin/env bash
# Ставит на сервер MONOLITH мод 9.11.0 с замком (свой скин из КПК: по нику лицензии, по ссылке или из файла, сервер хранит его с игроком и раздаёт всем; внутри всё из 9.10.1: белый список по нику, эндермены, десять раскрасок, топы, карточки и новости для бота в Телеграме): модели и скины в файле зашифрованы, ключ игрокам выдаёт только этот сервер, когда пустит в игру.
# Мод «Зона» при этом убирается с сервера в mods-old, как просил владелец: её существа и предметы пропадут из мира. Оставить её: ZONA=1 bash mod.sh
# Сервер скачивает мод сам. Файл заперт паролем, пароль есть только у владельца.
#     bash mod.sh
# Перед установкой делает копию мира. Не запустится с новым модом: вернёт прежний. Прежний мод не удаляет, он лежит в mods-old.
set -euo pipefail
export LC_ALL=C.UTF-8
V=9.11.0; SUM=5ca64b767801dcfc1b281af5ba305cb707a5ee97b91bbeeecb2f07ebfd048327; JAR=c837dbf0b523bf767a6b67313f8155b8fdc92802a2292334dff01956a1fe9222; PARTS="00 01"
SRC=${MOD_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/4dc8f1de04c21513076ed7109097cddceb065985}
DIR=/opt/monolith; F=monolith-aviation-pilot-$V.jar; B=mod-$V.tar; W=/var/tmp/monolith-mod; G=$DIR/config/monolith; HOME_KEY=/root/monolith-hozyain; OLD=; NEW=; WZ=$DIR/config/monolith_war.json; ZOFF=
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
    [ ! -f "$OLD/monolith_war.json" ] || cp -p "$OLD/monolith_war.json" "$WZ"
    find "$OLD" -maxdepth 1 -name '*.jar' -exec mv -t "$DIR/mods/" {} +
    if start; then echo "Сервер снова работает с прежним модом."; else echo "И с прежним не запустился. Пришли мне: journalctl -u monolith -n 60"; fi
    echo "Пришли мне: cat /root/mod-oshibka.txt"
  fi
  exit "$c"
}
trap back EXIT

# сборку игрокам бот и сайт собирают из папки этого сервера: после установки они сами отдают новую; со старой у игрока нет приложения «Скин» и не видно чужих скинов
printf '\nЭто мод %s. Бот и сайт собирают сборку из папки этого сервера: после установки они сами отдают %s.\nСвой скин ставят и видят только с новой сборкой: игрокам надо взять её, /play в боте или кабинет на сайте.\n' "$V" "$V"
if [ "${ZONA:-0}" != 1 ] && ls "$DIR"/mods/monolith-zone*.jar >/dev/null 2>&1; then printf '\nМод «Зона» уберу с сервера, как ты просил: файл ляжет в mods-old, его существа и предметы пропадут из мира и из сборки игроков.\nПеред этим делается копия мира. Оставить «Зону»: останови меня (НЕТ) и запусти так: ZONA=1 bash <(curl ...)\n'; fi
# «ЗОНА» старого мода «Война»: круг, где награды вдвое больше; её радиус стоит в его настройках
warzone(){ [ "${WARZONE:-0}" != 1 ] && ls "$DIR"/mods/monolith-war*.jar >/dev/null 2>&1 && grep -qs '"zoneRadius": *[1-9]' "$WZ"; }
if warzone; then printf '\n«ЗОНУ» старого мода «Война» («Награды вдвое больше, законов нет») выключу, как ты просил. Остальное в нём не меняется.\nОставить её: останови меня (НЕТ) и запусти так: WARZONE=1 bash <(curl ...)\n'; fi
read -rp "Ставить $V? Напиши ДА: " ok; case "${ok//[[:space:]]/}" in ДА|Да|да|YES|Yes|yes|Y|y) ;; *) trap - EXIT; die "не ставлю. На сервере ничего не изменилось";; esac
mkdir -p "$W"; chmod 700 "$W"; free=$(df -Pm "$W" | awk 'NR==2{print $4}'); [ "$free" -gt 3000 ] || die "мало места: $free МБ"
if [ ! -f "$W/$B" ] || [ "$(sum "$W/$B")" != "$SUM" ]; then
  say "Скачиваю мод $V"
  for p in $PARTS; do curl -fsSL --retry 5 --retry-delay 3 -C - -o "$W/$p" "$SRC/mod-$V.$p" || { rm -f "$W/$p"; curl -fsSL --retry 5 -o "$W/$p" "$SRC/mod-$V.$p" || die "не скачалось, попробуй ещё раз"; }; echo "  часть $((10#$p + 1)) из $(wc -w <<<"$PARTS")"; done
  for i in 1 2 3; do
    read -rsp "Пароль от мода (вставь, его не видно): " pw; echo; pw=${pw//[[:space:]]/}
    if (cd "$W" && cat $PARTS) | MOD_PW="$pw" openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -pass env:MOD_PW -out "$W/$B" 2>/dev/null && [ "$(sum "$W/$B")" = "$SUM" ]; then break; fi
    rm -f "$W/$B"; [ "$i" != 3 ] || { (cd "$W" && rm -f $PARTS); die "пароль не подошёл три раза. Запусти меня ещё раз"; }; echo "Не подошёл, попробуй ещё."
  done
  (cd "$W" && rm -f $PARTS)
fi
tar -C "$W" -xf "$W/$B"; [ "$(sum "$W/$F")" = "$JAR" ] || die "файл мода битый, запусти меня ещё раз"

say "Останавливаю сервер и делаю копию мира"
monolith cmd say "Ставим новый мод. Вернёмся через пару минут" >/dev/null 2>&1 || true; sleep 5
since=$(date '+%Y-%m-%d %H:%M:%S'); systemctl stop monolith.service
runuser -u minecraft -- "$DIR/backup.sh" now || echo "  копия мира не сделалась, идём дальше: мир на месте"
OLD=$DIR/mods-old/$(date +%Y-%m-%d_%H-%M-%S); mkdir -p "$OLD"
find "$DIR/mods" -maxdepth 1 \( -name 'monolith-aviation*.jar' -o -name 'monolith-physics*.jar' \) -print -exec mv -t "$OLD/" {} +       # физика теперь внутри мода
if [ "${ZONA:-0}" != 1 ]; then find "$DIR/mods" -maxdepth 1 -name 'monolith-zone*.jar' -print -exec mv -t "$OLD/" {} +; fi                    # «Зона» убрана по просьбе владельца; лежит в mods-old
if warzone; then cp -p "$WZ" "$OLD/"; sed -i 's/"zoneRadius": *[0-9][0-9]*/"zoneRadius": 0/' "$WZ"; chown --reference="$OLD/monolith_war.json" "$WZ"; chmod --reference="$OLD/monolith_war.json" "$WZ"; ZOFF=1; fi
install -d -o minecraft -g minecraft "$DIR/config" "$G"; for f in server_permit.dat server_key.dat; do if [ -f "$G/$f" ]; then install -d -m 700 "$OLD/config"; mv "$G/$f" "$OLD/config/"; fi; done
NEW=1; install -m 644 -o minecraft -g minecraft "$W/$F" "$DIR/mods/$F"; for f in server_permit.dat server_key.dat; do install -m 600 -o minecraft -g minecraft "$W/$f" "$G/$f"; done
install -d -m 700 "$HOME_KEY"; install -m 600 "$W/owner_permit.dat" "$HOME_KEY/"; chown -R minecraft:minecraft "$DIR/mods-old"

say "Запускаю с модом $V. Первый раз это дольше"
start || exit 1
armed "$since" || { echo "  сервер не открыл замок"; exit 1; }
OLD=; rm -rf "$W"
printf '\n\033[1;32mГОТОВО.\033[0m На сервере мод %s, замок работает\n' "$V"; ls "$DIR/mods" | sed 's/^/  /'
printf '\nЧтобы самолёты не ждали землю, зайди в игру оператором и один раз набери: /monolith world make 3000\nСервер заранее создаст мир на 3000 блоков вокруг тебя, понемногу, без зависаний. Сколько готово: /monolith world status\n'
if journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -F "[MONOLITH] whitelist by name" >/dev/null; then
  printf '\nБелый список теперь читается по нику, регистр букв не важен: кто в списке, того пустит.\nЕсли выключал список, включай обратно. В боте: «Сервер» → «Вайтлист» → «Включить вайтлист». В консоли: whitelist on\n'
else
  printf '\nБелый список: сервер не написал, что читает его по нику. Так бывает, если в server.properties стоит online-mode=true\nили в %s/monolith/server.json выключен whitelist_by_name. Покажи мне строку: journalctl -u monolith | grep "MONOLITH. whitelist"\n' "$DIR"
fi
[ -z "$ZOFF" ] || printf '\n«ЗОНА» старого мода «Война» выключена. Вернуть: "zoneRadius": 350 в %s и /war reload в игре\n' "$WZ"
printf '\nСвой скин: КПК (F7) -> «Скин». Плохой скин снимает оператор: /monolith skin clear Ник, запретить: /monolith skin bar Ник\nИгрокам нужна новая сборка %s: /play в боте или кабинет на сайте. Они собирают её из папки этого сервера.\n\nБез этого сервера модели в сборке не открываются.\nСвоя копия ключа, для одиночной игры: %s/owner_permit.dat. Никому её не давай.\n' "$V" "$HOME_KEY"
printf '\nКарта мира ставится или обновляется своей командой (если карта уже стоит, мир остаётся тот же):\n  bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/map.sh)\n'
# песни m4a и видео из Telegram сервер переводит программой ffmpeg; мод замечает её и без перезапуска, через минуту после установки
if ! command -v "${MOD_FFMPEG:-ffmpeg}" >/dev/null 2>&1; then
  printf '\nПесни m4a и видео из Telegram сервер переводит программой ffmpeg, а её здесь нет.\nБез неё в КПК из Telegram приходят только mp3, ogg и wav.\n'
  if ! command -v apt-get >/dev/null 2>&1; then echo "  Поставь её тем, чем ставишь программы на этой системе: пакет называется ffmpeg. Сервер перезапускать не нужно."; exit 0; fi
  read -rp "Поставить ffmpeg сейчас? Напиши ДА: " ff || ff=
  case "${ff//[[:space:]]/}" in
    ДА|Да|да|YES|Yes|yes|Y|y) echo "  Ставлю, это минута-две."
      if (apt-get update -qq && apt-get install -y -qq ffmpeg) >/dev/null 2>&1; then echo "  ffmpeg поставлен. Сервер перезапускать не нужно: он заметит сам."; else echo "  Не поставился. Позже набери: apt-get update && apt-get install -y ffmpeg"; fi;;
    *) echo "  Не ставлю. Если понадобится: apt-get update && apt-get install -y ffmpeg";;
  esac
fi
