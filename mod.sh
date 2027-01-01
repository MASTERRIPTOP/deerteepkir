#!/usr/bin/env bash
# Ставит на сервер MONOLITH мод 9.17.0 с замком (сюжет «Тень Монолита», космодром и спутники, шесть новых ПВО, вышка «Панцирь-СМД» и радар «Роса», катапульта и командный кейс, тридцать стволов, двадцать одна машина, выборы, договоры и пленные; и всё из 9.16, которая отдельно не выдавалась: новый звук, операции отрядом, авиашоу и гонки, верфь, аукцион, мины под землёй, новые меню и настройки, анимации рук, машины держат дорогу; и всё из 9.15.0: самолёты как в ролике: огонь двигателей, пар над крылом, следы, конус у скорости звука, ловушки; и всё из 9.14.0: свои снаряды у каждой пушки и «Снарядный пресс», бойцы с тактикой и окно «НПС», Хранитель Цитадели, ключи Монолита своими предметами; и всё из 9.13.1: роты и танковые дозоры вокруг баз, «Военачальник», голосовые, музыка и видео между КПК, Telegram и Discord; и всё из 9.13.0 и 9.12.0, которые отдельно не выдавались: техника едет в гору, чужая техника без рывков, объёмные рюкзаки и плащи, край мира без рывка, окно «За кого воюешь?» со своей страной, невидимость без следов, мини-карта, /c, /pay, /country): модели и скины в файле зашифрованы, ключ игрокам выдаёт только этот сервер, когда пустит в игру.
# Мод «Зона» при этом убирается с сервера в mods-old, как просил владелец: её существа и предметы пропадут из мира. Оставить её: ZONA=1 bash mod.sh
# Старый мод «Война» (monolith-war) уходит туда же: страны, фронт и магазин теперь в самом MONOLITH. Деньги и звания игроков мод переносит сам. Оставить: WAR=1 bash mod.sh
# Сервер скачивает мод сам. Файл заперт паролем, пароль есть только у владельца.
#     bash mod.sh
# Перед установкой делает копию мира. Не запустится с новым модом: вернёт прежний. Прежний мод не удаляет, он лежит в mods-old.
set -euo pipefail
export LC_ALL=C.UTF-8
V=9.17.0; SUM=79096841a18bc23a309ff4076b2468d694c01559c050c9749cba594269cb7656; JAR=5772a92b535837c9849ca997580e7b35b5334755fed9f51f38adf301a7439966; PARTS="00 01 02"
SRC=${MOD_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/d552b6ebcf5ed8e5753c0fff44d68692016ad89a}
DIR=/opt/monolith; F=monolith-aviation-pilot-$V.jar; B=mod-$V.tar; W=/var/tmp/monolith-mod; G=$DIR/config/monolith; HOME_KEY=/root/monolith-hozyain; OLD=; NEW=; WZ=$DIR/config/monolith_war.json; ZOFF=; WARS=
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
printf '\nЭто мод %s. Бот и сайт собирают сборку из папки этого сервера: после установки они сами отдают %s.\nСо старой сборкой на сервер не зайти: игрокам надо взять новую, /play в боте или кабинет на сайте.\n' "$V" "$V"
if [ "${ZONA:-0}" != 1 ] && ls "$DIR"/mods/monolith-zone*.jar >/dev/null 2>&1; then printf '\nМод «Зона» уберу с сервера, как ты просил: файл ляжет в mods-old, его существа и предметы пропадут из мира и из сборки игроков.\nПеред этим делается копия мира. Оставить «Зону»: останови меня (НЕТ) и запусти так: ZONA=1 bash <(curl ...)\n'; fi
# «ЗОНА» старого мода «Война»: круг, где награды вдвое больше; её радиус стоит в его настройках
oldwar(){ [ "${WAR:-0}" != 1 ] && ls "$DIR"/mods/monolith-war*.jar >/dev/null 2>&1; }
if oldwar; then printf '\nСтарый мод «Война» уберу с сервера: файл ляжет в mods-old. Страны, фронт, магазин и чат страны теперь в самом MONOLITH, одна система вместо двух, как ты выбрал.\nДеньги и звания игроков перенесутся: каждый получит своё, когда зайдёт. Страны и земли старого мода не переносятся, игроки создают их заново.\nОставить его: останови меня (НЕТ) и запусти так: WAR=1 bash <(curl ...)\n'; fi
warzone(){ [ "${WAR:-0}" = 1 ] && [ "${WARZONE:-0}" != 1 ] && ls "$DIR"/mods/monolith-war*.jar >/dev/null 2>&1 && grep -qs '"zoneRadius": *[1-9]' "$WZ"; }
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
if oldwar; then find "$DIR/mods" -maxdepth 1 -name 'monolith-war*.jar' -print -exec mv -t "$OLD/" {} +; WARS=1; fi                               # старая «Война» заменена; лежит в mods-old
if warzone; then cp -p "$WZ" "$OLD/"; sed -i 's/"zoneRadius": *[0-9][0-9]*/"zoneRadius": 0/' "$WZ"; chown --reference="$OLD/monolith_war.json" "$WZ"; chmod --reference="$OLD/monolith_war.json" "$WZ"; ZOFF=1; fi
install -d -o minecraft -g minecraft "$DIR/config" "$G"; for f in server_permit.dat server_key.dat; do if [ -f "$G/$f" ]; then install -d -m 700 "$OLD/config"; mv "$G/$f" "$OLD/config/"; fi; done
NEW=1; install -m 644 -o minecraft -g minecraft "$W/$F" "$DIR/mods/$F"; for f in server_permit.dat server_key.dat; do install -m 600 -o minecraft -g minecraft "$W/$f" "$G/$f"; done
install -d -m 700 "$HOME_KEY"; install -m 600 "$W/owner_permit.dat" "$HOME_KEY/"; chown -R minecraft:minecraft "$DIR/mods-old"

say "Запускаю с модом $V. Первый раз это дольше"
start || exit 1
armed "$since" || { echo "  сервер не открыл замок"; exit 1; }
OLD=; rm -rf "$W"
printf '\n\033[1;32mГОТОВО.\033[0m На сервере мод %s, замок работает\n' "$V"; ls "$DIR/mods" | sed 's/^/  /'
printf '\nЧтобы самолёты не ждали землю, один раз набери здесь же: monolith cmd monolith world all\nСервер заранее сделает всю карту мира, понемногу, без зависаний, и после перезапуска продолжит. Сколько готово: monolith cmd monolith world status\nБез карты мира: зайди в игру оператором и набери /monolith world make 3000\nСобираешься обнулять сервер: сначала обнули, потом набирай.\n'
if journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -F "[MONOLITH] whitelist by name" >/dev/null; then
  printf '\nБелый список теперь читается по нику, регистр букв не важен: кто в списке, того пустит.\nЕсли выключал список, включай обратно. В боте: «Сервер» → «Вайтлист» → «Включить вайтлист». В консоли: whitelist on\n'
else
  printf '\nБелый список: сервер не написал, что читает его по нику. Так бывает, если в server.properties стоит online-mode=true\nили в %s/monolith/server.json выключен whitelist_by_name. Покажи мне строку: journalctl -u monolith | grep "MONOLITH. whitelist"\n' "$DIR"
fi
if [ -n "$WARS" ]; then
  moved=$(journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -oE 'taken over from the war mod before this one: [0-9]+ players, [0-9]+' | tail -n 1 || true)
  if [ -n "$moved" ]; then printf '\nСтарый мод «Война» убран. Перенёс игроков: %s, у них в кошельках %s. Каждый получит своё при входе.\n' "$(echo "$moved" | grep -oE '[0-9]+' | head -n 1)" "$(echo "$moved" | grep -oE '[0-9]+' | tail -n 1)"
  else printf '\nСтарый мод «Война» убран. Переносить было нечего: его файла monolith_war.json в этом мире нет.\n'; fi
fi
[ -z "$ZOFF" ] || printf '\n«ЗОНА» старого мода «Война» выключена. Вернуть: "zoneRadius": 350 в %s и /war reload в игре\n' "$WZ"
printf '\nНовичка на входе встречает окно «За кого воюешь?». Посмотреть самому: /country. Показать игроку: /monolith welcome Ник\nИгрокам нужна новая сборка %s: /play в боте или кабинет на сайте. Они собирают её из папки этого сервера.\n\nБез этого сервера модели в сборке не открываются.\nСвоя копия ключа, для одиночной игры: %s/owner_permit.dat. Никому её не давай.\n' "$V" "$HOME_KEY"
printf '\nКарта мира ставится или обновляется своей командой (если карта уже стоит, мир остаётся тот же):\n  bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/map.sh)\n'
# музыка, видео, гифки и стикеры из чатов идут в КПК через программу ffmpeg; мод замечает её и без перезапуска, через минуту после установки
if ! command -v "${MOD_FFMPEG:-ffmpeg}" >/dev/null 2>&1; then
  printf '\nДля КПК не хватает программы ffmpeg: через неё идут видео, гифки, стикеры и песни m4a из Telegram и Discord.\n'
  if ! command -v apt-get >/dev/null 2>&1; then echo "  Поставь её тем, чем ставишь программы на этой системе: пакет называется ffmpeg. Сервер перезапускать не нужно."; exit 0; fi
  read -rp "Поставить сейчас? Enter = да, НЕТ = не ставить: " ff || ff=НЕТ
  case "${ff//[[:space:]]/}" in
    НЕТ|Нет|нет|NO|No|no|N|n) echo "  Не ставлю. Если понадобится: apt-get update && apt-get install -y ffmpeg";;
    *) echo "  Ставлю, это минута-две."
      if (apt-get update -qq && apt-get install -y -qq ffmpeg) >/dev/null 2>&1; then echo "  ffmpeg поставлен. Сервер перезапускать не нужно: он заметит сам."; else echo "  Не поставился. Позже набери: apt-get update && apt-get install -y ffmpeg"; fi;;
  esac
fi
