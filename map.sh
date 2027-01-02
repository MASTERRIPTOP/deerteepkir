#!/usr/bin/env bash
# Карта мира MONOLITH 1.6.3: замкнутый мир 16384 x 16384, девять столиц (мирных две), 237 мест, спавн, пять бункеров, катакомбы, ключи Монолита и замки Цитадели, нефть в четырёх местах.
# Стоит карта от 1.1.0 до 1.6.1: ОБНОВИТ её. Мир остаётся тот же, со всеми постройками, вещами и деньгами: меняется файл мода карты, а дороги и улицы новая карта поправит в нём сама, по мере загрузки.
# Карты ещё нет: поставит. Тогда сервер начнёт НОВЫЙ мир в папке monolith_world, прежний мир не удаляется и не трогается.
#     bash map.sh          обновить или поставить карту
#     bash map.sh back     вернуть прежний мир, тот, что был до карты (мир карты тоже останется лежать)
# Файл карты заперт тем же паролем, что и мод. Перед работой делает копию мира. Не запустится с новой картой: вернёт всё как было.
set -euo pipefail
export LC_ALL=C.UTF-8
V=1.6.3; NEED=9.14.0; SAME="1.1.0 1.2.0 1.3.0 1.4.0 1.5.0 1.5.1 1.5.2 1.6.0 1.6.1 1.6.3"; SUM=f75baab06bb3e78848b3d3d60df3c6173acca4ee6e550a5cfb7cd7d33458bf8a; JAR=f9ce2159cd7d51a5541226ba8979ea465d3a18aff14543bd4adcd9262d27aa4c                     # SAME: версии карты, у которых мир один и тот же
SRC=${MAP_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/4e1f332bb07fa5d7305a5b215333ef1ba75c2064}
DIR=/opt/monolith; F=monolith-world-$V.jar; B=map-$V.tar; W=/var/tmp/monolith-map; P=$DIR/server.properties; KEEP=$DIR/server.properties.before-map; LVL=monolith_world; MARK=.map-version
UNDO=; SIDE=; KEPT=; since=; UPD=; OLD=; FRESH=
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
sum(){ sha256sum < "$1" | cut -c1-64; }
prop(){ sed -n "s/^$1=//p" "$2" | tr -d '\r' | head -n 1; }
# ставит в server.properties ключ=значение: меняет строку, а если её нет, дописывает
setprop(){
  local k=$1 v=$2 t; t=$(mktemp "$DIR/.props.XXXXXX")
  K="$k" VAL="$v" awk 'BEGIN{ FS = "="; k = ENVIRON["K"]; v = ENVIRON["VAL"]; put = 0 } { sub(/\r$/, "") } $1 == k { if (!put) print k "=" v; put = 1; next } { print } END{ if (!put) print k "=" v }' "$P" > "$t"
  chown --reference="$P" "$t"; chmod --reference="$P" "$t"; mv "$t" "$P"
}
same(){ case " $SAME " in *" $1 "*) return 0;; esac; return 1; }
# мир в этой папке сделан картой 1.1.0 или новее: по отметке этого скрипта, а если карту ставили руками, то по записям самой карты (бункер появился в 1.1.0)
ours(){ local m; m=$(cat "$DIR/$1/$MARK" 2>/dev/null | tr -d '[:space:]' || true); if [ -n "$m" ]; then same "$m"; else grep -qs '"bunkerNext"' "$DIR/$1/monolith_world/state.json"; fi; }
agreed(){ case "${1//[[:space:]]/}" in ДА|Да|да|YES|Yes|yes|Y|y) return 0;; *) return 1;; esac; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -d "$DIR/mods" ] && [ -f /etc/systemd/system/monolith.service ] && [ -f "$P" ] || die "здесь нет сервера MONOLITH"
if [ -s /var/lib/monolith-pereezd/pid ] && grep -s pereezd "/proc/$(cat /var/lib/monolith-pereezd/pid)/cmdline" >/dev/null; then die "ещё идёт переезд. Дождись ГОТОВО и запусти меня снова"; fi

# запустился ли сервер после этого времени: 0 да, 1 нет
up(){
  local s=$1 i
  for i in $(seq 1 180); do
    if journalctl -u monolith --since "$s" -o cat 2>/dev/null | grep -F 'Done (' >/dev/null; then return 0; fi
    if [ "$(systemctl show -p NRestarts --value monolith)" -ge 2 ] || systemctl is-failed -q monolith; then return 1; fi
    [ $((i % 6)) != 0 ] || echo "  запускается, прошло $((i * 5)) с"; sleep 5
  done; return 1
}
start(){ since=$(date '+%Y-%m-%d %H:%M:%S'); sleep 1; systemctl reset-failed monolith.service 2>/dev/null || true; systemctl start monolith.service; up "$since"; }
looped(){ journalctl -u monolith --since "$1" -o cat 2>/dev/null | grep -F '[monolith_world] the looped world is up' >/dev/null; }

# ------------------------------------------------------------------ назад, к прежнему миру
if [ "${1:-}" = back ]; then
  [ -f "$KEEP" ] || die "прежних настроек мира нет: карту этим скриптом не ставили. На сервере ничего не изменилось"
  was=$(prop level-name "$KEEP"); was=${was:-world}; wt=$(prop level-type "$KEEP")
  [ "$(prop level-name "$P")" = "$LVL" ] || die "сервер и так не на карте: сейчас мир «$(prop level-name "$P")». На сервере ничего не изменилось"
  printf '\nВерну прежний мир «%s». Мир карты останется лежать в папке %s: поставишь карту снова, и он продолжится.\n' "$was" "$LVL"
  read -rp "Возвращать? Напиши ДА: " ok || ok=; agreed "$ok" || die "не возвращаю. На сервере ничего не изменилось"
  say "Останавливаю сервер"
  monolith cmd say "Меняем мир. Вернёмся через пару минут" >/dev/null 2>&1 || true; sleep 5; systemctl stop monolith.service
  cp -a "$P" "$P.with-map"; setprop level-name "$was"; if [ -n "$wt" ]; then setprop level-type "$wt"; else setprop level-type 'minecraft\:normal'; fi
  OLD=$DIR/mods-old/$(date +%Y-%m-%d_%H-%M-%S); mkdir -p "$OLD"; find "$DIR/mods" -maxdepth 1 -name 'monolith-world*.jar' -exec mv -t "$OLD/" {} +; chown -R minecraft:minecraft "$DIR/mods-old"
  say "Запускаю с прежним миром"
  if start; then printf '\n\033[1;32mГОТОВО.\033[0m Сервер на прежнем мире «%s». Файл карты лежит в mods-old, её мир в папке %s.\n' "$was" "$LVL"; exit 0; fi
  echo "Не запустился. Пришли мне: journalctl -u monolith -n 60"; exit 1
fi
[ -z "${1:-}" ] || die "не знаю слова «$1». Обновить или поставить карту: bash map.sh   Вернуть прежний мир: bash map.sh back"

# ------------------------------------------------------------------ карта
cur=$(prop level-name "$P"); cur=${cur:-world}; WORLD=$LVL
if [ -f "$DIR/mods/$F" ] && [ "$(sum "$DIR/mods/$F")" = "$JAR" ] && { [ "$cur" = "$LVL" ] || ours "$cur"; }; then echo "Карта $V уже стоит, сервер на её мире."; exit 0; fi
# на сервере лежит файл карты, и сервер стоит на мире, который этой картой и сделан: это обновление, мир не трогаем (как бы его папка ни называлась)
if ls "$DIR"/mods/monolith-world*.jar >/dev/null 2>&1 && ours "$cur"; then UPD=$(cat "$DIR/$cur/$MARK" 2>/dev/null | tr -d '[:space:]' || true); UPD=${UPD:-1.1.0}; WORLD=$cur; fi
# карта проверена только вместе с модом этой версии: её руды, печь и блоки городов берутся из него
have=
for j in "$DIR"/mods/monolith-aviation*.jar; do [ -e "$j" ] || continue; h=$(basename "$j" .jar | grep -oE '[0-9]+\.[0-9]+\.[0-9]+$' || true); [ -n "$h" ] || continue; have=$h; done
[ -n "$have" ] || die "на сервере нет мода MONOLITH. Сначала поставь мод $NEED, потом карту"
[ "$(printf '%s\n%s\n' "$have" "$NEED" | sort -V | head -n 1)" = "$NEED" ] || die "на сервере мод $have, а карте нужен $NEED или новее. Сначала поставь мод, потом карту"

rollback(){
  local c=$?; trap - EXIT; [ "$c" != 0 ] || exit 0
  if [ -n "$UNDO" ]; then
    say "С картой не вышло. Возвращаю как было"
    journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -v '^\s*at ' | tail -n 40 > /root/map-oshibka.txt || true
    systemctl stop monolith.service || true
    cp -a "$UNDO" "$P"; rm -f "${DIR:?}/mods/${F:?}" "${UNDO:?}"; [ -z "$KEPT" ] || rm -f "${KEEP:?}"
    # обновление: прежний файл карты возвращается на место, мир как был, так и остался
    if [ -n "$UPD" ] && [ -n "$OLD" ] && [ -d "$OLD" ]; then find "$OLD" -maxdepth 1 -name 'monolith-world*.jar' -exec mv -t "$DIR/mods/" {} +; rmdir "$OLD" 2>/dev/null || true; fi
    # мир, который не поднялся, не удаляю: убираю в сторону; мир другой версии карты возвращаю на место
    if [ -n "$FRESH" ] && [ -d "$DIR/$LVL" ]; then mv "$DIR/$LVL" "$DIR/$LVL-не-запустился-$(date +%Y-%m-%d_%H-%M-%S)"; fi
    if [ -n "$SIDE" ] && [ ! -e "$DIR/$LVL" ]; then mv "$SIDE" "$DIR/$LVL"; fi
    if start; then if [ -n "$UPD" ]; then echo "Сервер снова работает на карте $UPD, мир тот же."; else echo "Сервер снова работает на прежнем мире."; fi; else echo "И так не запустился. Пришли мне: journalctl -u monolith -n 60"; fi
    echo "Пришли мне: cat /root/map-oshibka.txt"
  fi
  exit "$c"
}
trap rollback EXIT

now=$(prop level-name "$P"); now=${now:-world}
if [ -n "$UPD" ]; then
  printf '\nЭто обновление карты мира: %s -> %s (на сервере мод %s).\n' "$UPD" "$V" "$have"
  printf 'Мир остаётся ТОТ ЖЕ (папка %s): постройки, вещи, деньги, звания, сезон и ключи на месте.\n' "$WORLD"
  printf 'Новое: на аэродроме и площадках мирных городов стоят самолёты и вертолёты; команда /mw land 60 возвращает землю и постройки карты\nтам, где остались ямы от взрывов, хоть старые. Торговцы и Цитадель по ключам, с карты 1.6.0, на месте.\n'
  if [ "$UPD" = 1.5.0 ] || [ "$UPD" = 1.5.1 ] || [ "$UPD" = 1.5.2 ] || [ "$UPD" = 1.6.0 ] || [ "$UPD" = 1.6.1 ]; then printf 'Остальное в карте как было.\n'
  else printf 'Что нового: площадь в Мирном, куда попадают новички; пять бункеров, каждый раз открывается другой; катакомбы под тремя церквями;\nподземный ход и замки в Цитадели, ключ вставляется рукой; груз падает где угодно в мире. Уже открытые места карта достроит сама,\nкогда их загрузят игроки. Что построили игроки, она не трогает.\n'; fi
  printf 'Сервер перезапустится: игроков выкинет на пару минут. Им ничего качать не надо.\n'
  read -rp "Обновлять карту? Напиши ДА: " ok || ok=; agreed "$ok" || { trap - EXIT; die "не обновляю. На сервере ничего не изменилось"; }
else
printf '\nЭто карта мира %s для мода %s (на сервере мод %s).\n' "$V" "$NEED" "$have"
if [ -d "$DIR/$LVL" ] && ours "$LVL"; then printf 'Мир этой карты уже лежит в папке %s: сервер вернётся на него, и он продолжится с того же места.\n' "$LVL"
else
  printf 'Сервер начнёт НОВЫЙ мир в папке %s: постройки и вещи игроков из мира «%s» в него не переходят.\n' "$LVL" "$now"
  printf 'Деньги, звания, награды и всё, что в КПК, мод хранит в папке мира: в новом мире они с нуля, в прежнем остаются.\n'
  [ ! -d "$DIR/$LVL" ] || printf 'В папке %s сейчас лежит мир другой версии карты. Уберу его в сторону (не удалю), карта начнёт свой с нуля.\n' "$LVL"
fi
printf 'Мир «%s» остаётся лежать как есть. Вернуть его: bash map.sh back\nИгрокам ничего качать не надо: карта живёт только на сервере, в их сборку она не попадает.\n' "$now"
read -rp "Ставить карту? Напиши ДА: " ok || ok=; agreed "$ok" || { trap - EXIT; die "не ставлю. На сервере ничего не изменилось"; }
fi
mkdir -p "$W"; chmod 700 "$W"; free=$(df -Pm "$DIR" | awk 'NR==2{print $4}'); want=4000; [ -z "$UPD" ] || want=500
[ "$free" -gt "$want" ] || die "мало места на диске: $free МБ, а нужно хотя бы $want"
if [ ! -f "$W/$B" ] || [ "$(sum "$W/$B")" != "$SUM" ]; then
  say "Скачиваю карту $V"
  curl -fsSL --retry 5 --retry-delay 3 -o "$W/map.enc" "$SRC/map-$V.enc" || die "не скачалось, попробуй ещё раз"
  for i in 1 2 3; do
    read -rsp "Пароль от мода (вставь, его не видно): " pw || pw=; echo; pw=${pw//[[:space:]]/}
    if MOD_PW="$pw" openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -pass env:MOD_PW -in "$W/map.enc" -out "$W/$B" 2>/dev/null && [ "$(sum "$W/$B")" = "$SUM" ]; then break; fi
    rm -f "${W:?}/${B:?}"; [ "$i" != 3 ] || { rm -f "${W:?}/map.enc"; die "пароль не подошёл три раза. Запусти меня ещё раз"; }; echo "Не подошёл, попробуй ещё."
  done
  rm -f "${W:?}/map.enc"
fi
tar -C "$W" -xf "$W/$B"; [ "$(sum "$W/$F")" = "$JAR" ] || die "файл карты битый, запусти меня ещё раз"

say "Останавливаю сервер и делаю копию мира"
monolith cmd say "$([ -n "$UPD" ] && echo "Обновляем карту мира" || echo "Ставим карту мира"). Вернёмся через пару минут" >/dev/null 2>&1 || true; sleep 5
since=$(date '+%Y-%m-%d %H:%M:%S'); systemctl stop monolith.service
runuser -u minecraft -- "$DIR/backup.sh" now || echo "  копия мира не сделалась, идём дальше: мир на месте, я его не трогаю"
if [ -z "$UPD" ] && [ ! -f "$KEEP" ]; then cp -a "$P" "$KEEP"; KEPT=1; fi          # настройки прежнего мира: по ним работает «back»
UNDO=$P.before-map-$(date +%Y-%m-%d_%H-%M-%S); cp -a "$P" "$UNDO"
if [ -z "$UPD" ] && [ -d "$DIR/$LVL" ] && ! ours "$LVL"; then SIDE=$DIR/$LVL-прежний-$(date +%Y-%m-%d_%H-%M-%S); mv "$DIR/$LVL" "$SIDE"; echo "  мир другой версии карты убран в $(basename "$SIDE")"; fi
OLD=$DIR/mods-old/$(date +%Y-%m-%d_%H-%M-%S); mkdir -p "$OLD"; find "$DIR/mods" -maxdepth 1 -name 'monolith-world*.jar' -print -exec mv -t "$OLD/" {} +; rmdir "$OLD" 2>/dev/null || chown -R minecraft:minecraft "$DIR/mods-old"
if [ -z "$UPD" ] && [ ! -d "$DIR/$LVL" ]; then FRESH=1; fi                 # мир, которого до этой минуты не было: не поднимется, уберу его в сторону; мир, что уже лежал, не трогаю никогда
install -m 644 -o minecraft -g minecraft "$W/$F" "$DIR/mods/$F"
if [ -z "$UPD" ]; then setprop level-type 'monolith_world\:loop'; setprop level-name "$LVL"; fi

if [ -n "$UPD" ]; then say "Запускаю с новой картой на том же мире"; else say "Запускаю с картой. Первый раз сервер строит мир вокруг города новичков: это дольше обычного"; fi
start || exit 1
looped "$since" || { echo "  сервер запустился, но мир карты не поднялся"; exit 1; }
printf '%s\n' "$V" > "$DIR/$WORLD/$MARK"; chown minecraft:minecraft "$DIR/$WORLD/$MARK"
rm -f "${UNDO:?}"; UNDO=; rm -rf "${W:?}"
if [ -n "$UPD" ]; then
  printf '\n\033[1;32mГОТОВО.\033[0m Карта обновлена: %s -> %s. Мир тот же.\n' "$UPD" "$V"
  printf '\nЗайди оператором и набери:\n  /mw check        карта доложит, всё ли на месте\n  /mw mend         сколько мест карта уже достроила\n  /mw mend here    поправить заново всё вокруг тебя, если где-то осталось\n'
  printf '\nНе чинить дороги: tidy_roads false в %s/config/monolith_world.json, потом /mw reload\nПрежний файл карты лежит в mods-old. Вернуть мир, что был до карты: bash map.sh back\n' "$DIR"
  exit 0
fi
printf '\n\033[1;32mГОТОВО.\033[0m Сервер на карте мира %s.\n' "$V"
printf '\nНовички появляются в городе Мирный (-1968 70 -964). Мирных городов два: Мирный и Тель-Нахар.\nЗайди оператором и набери по очереди:\n  /mw check                    карта доложит, всё ли на месте (arsenal true, missing blocks 0)\n  /monolith world make 3000    сервер заранее построит землю на 3000 блоков вокруг тебя, без зависаний\n  /mw season                   день сезона, какой ключ в бункере и когда он откроется\n'
printf '\nНефть есть в четырёх местах, бункер открывается раз в три часа (каждый раз другой из пяти), груз падает раз в сорок минут где угодно.\nВсё это меняется в файле %s/config/monolith_world.json (потом: monolith restart).\nВернуть прежний мир «%s»: bash map.sh back\n' "$DIR" "$now"
