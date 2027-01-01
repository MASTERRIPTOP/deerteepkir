#!/usr/bin/env bash
# Вернуть старый мир на сервере MONOLITH: из копии или с чистой карты. Нынешний мир не удаляется, его можно поставить обратно.
#     bash world.sh            показать копии, спросить и вернуть
#     bash world.sh list       только показать копии
#     bash world.sh copy       сделать копию нынешнего мира
#     bash world.sh undo       отменить последний возврат
# Возврат бывает трёх видов. «Земля»: блоки, техника и мобы из копии, а вещи, деньги, звания, страны и чат остаются нынешние. «Всё»: мир целиком, как в день копии. «Новая земля»: карта строится заново, как в первый день.
set -euo pipefail
export LC_ALL=C.UTF-8
DIR=/opt/monolith; P=$DIR/server.properties; B=$DIR/backups; STAGE=$DIR/.vozvrat; MAKE=$DIR/config/monolith/world_make.txt; MARK=.map-version; KEEP=7
since=; OLD=; HALTED=; cur=
say(){ printf '\n\033[1;31m☢\033[0m \033[1m%s\033[0m\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
prop(){ sed -n "s/^$1=//p" "$2" | tr -d '\r' | head -n 1; }
size(){ du -sh -- "$1" 2>/dev/null | cut -f1; }
yes(){ case "${1//[[:space:]]/}" in ДА|Да|да|YES|Yes|yes|Y|y) return 0;; *) return 1;; esac; }
[ "$(id -u)" = 0 ] || die "нужен root. Сначала: ssh root@адрес сервера"
[ -d "$DIR/mods" ] && [ -f /etc/systemd/system/monolith.service ] && [ -f "$P" ] || die "здесь нет сервера MONOLITH"
case "${1:-}" in ''|list|copy|undo) ;; *) die "не знаю слова «$1». Можно: list, copy, undo или без слова";; esac
if [ -s /var/lib/monolith-pereezd/pid ] && grep -s pereezd "/proc/$(cat /var/lib/monolith-pereezd/pid)/cmdline" >/dev/null; then die "ещё идёт переезд. Дождись ГОТОВО и запусти меня снова"; fi
cur=$(prop level-name "$P"); cur=${cur:-world}
case "$cur" in */*|.*|mods|config|backups|monolith|libraries|logs|versions) die "странное имя мира в server.properties: «$cur». Ничего не трогаю";; esac
[ ! -L "$DIR/$cur" ] || die "папка мира «$cur» это ссылка на другое место. Такое я сам не трогаю"
[ -f "$DIR/monolith.env" ] && KEEP=$(sed -n 's/^KEEP=\([0-9]*\).*/\1/p' "$DIR/monolith.env" | tail -n 1); KEEP=${KEEP:-7}

# ------------------------------------------------------------------ время и копии
MON=(x января февраля марта апреля мая июня июля августа сентября октября ноября декабря)
when(){ # секунды с 1970 года: по-русски и по Москве
  local d h; d=$(TZ=Europe/Moscow date -d "@$1" +%Y-%m-%d); h=$(TZ=Europe/Moscow date -d "@$1" +%H:%M)
  if [ "$d" = "$(TZ=Europe/Moscow date +%Y-%m-%d)" ]; then printf 'сегодня в %s' "$h"
  elif [ "$d" = "$(TZ=Europe/Moscow date -d yesterday +%Y-%m-%d)" ]; then printf 'вчера в %s' "$h"
  else printf '%d %s в %s' "$((10#${d:8:2}))" "${MON[$((10#${d:5:2}))]}" "$h"; fi
}
ago(){ local m=$(( ($(date +%s) - $1) / 60 )); if [ "$m" -lt 60 ]; then printf '%d мин назад' "$m"; elif [ "$m" -lt 2880 ]; then printf '%d ч назад' $((m / 60)); else printf '%d дн. назад' $((m / 1440)); fi; }
stamp(){ # когда сделана копия: по её имени, иначе по времени файла
  local n; n=$(basename "$1"); n=${n#monolith-}; n=${n%.tar.gz}
  if [[ "$n" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{2}-[0-9]{2} ]]; then date -d "${n:0:10} ${n:11:2}:${n:14:2}" +%s; else stat -c %Y "$1"; fi
}
inner(){ { tar -tzf "$1" 2>/dev/null || true; } | head -n 1 | cut -d/ -f1; }
copies=(); names=()
gather(){
  copies=(); names=(); local f n seen=" "
  while IFS= read -r f; do n=$(basename "$f"); case "$seen" in *" $n "*) continue;; esac; seen+="$n "; copies+=("$f"); names+=("$(inner "$f")"); done < <(find "$B" "$B/keep" -maxdepth 1 -type f -name 'monolith-*.tar.gz' -printf '%f\t%p\n' 2>/dev/null | sort -ru | cut -f2-)
}
list(){
  local i s; [ ${#copies[@]} -gt 0 ] || { echo "  копий нет"; return 0; }
  for i in "${!copies[@]}"; do s=$(stamp "${copies[$i]}"); printf '  %2d) %s, %s, %s%s\n' $((i + 1)) "$(when "$s")" "$(ago "$s")" "$(size "${copies[$i]}")" "$([ "${names[$i]}" = "$cur" ] || printf ', другой мир «%s»' "${names[$i]}")"; done
}
last(){ find "$DIR" -mindepth 1 -maxdepth 1 -type d -name "$cur.before-restore-*" | sort | tail -n 1; }
told(){ local n=${1##*.before-restore-}; when "$(date -d "${n:0:10} ${n:11:2}:${n:14:2}" +%s)"; }

# ------------------------------------------------------------------ сервер
up(){
  local s=$1 i
  for i in $(seq 1 240); do
    if journalctl -u monolith --since "$s" -o cat 2>/dev/null | grep -F 'Done (' >/dev/null; then return 0; fi
    if [ "$(systemctl show -p NRestarts --value monolith)" -ge 2 ] || systemctl is-failed -q monolith; then return 1; fi
    [ $((i % 6)) != 0 ] || echo "  запускается, прошло $((i * 5)) с"; sleep 5
  done; return 1
}
start(){ since=$(date '+%Y-%m-%d %H:%M:%S'); sleep 1; systemctl reset-failed monolith.service 2>/dev/null || true; systemctl start monolith.service; up "$since"; }
busy(){ if pgrep -f "$DIR/backup.sh" >/dev/null 2>&1 || pgrep -f '^bash ./backup.sh' >/dev/null 2>&1; then die "прямо сейчас делается копия мира. Подожди пару минут и запусти меня снова"; fi; }
halt(){ say "Предупреждаю игроков и останавливаю сервер"; monolith cmd say "$1" >/dev/null 2>&1 || true; sleep 10; HALTED=1; systemctl stop monolith.service; }
back(){ # не вышло или оборвалась связь: всё как было
  local c=$?; set +e; trap - EXIT; trap '' INT TERM HUP
  if [ -n "$OLD" ]; then
    say "Не вышло или меня прервали. Ставлю прежний мир на место"
    journalctl -u monolith --since "${since:-today}" -o cat 2>/dev/null | grep -v '^\s*at ' | tail -n 40 > /root/world-oshibka.txt
    systemctl stop monolith.service
    if [ -d "$OLD" ]; then [ ! -e "$DIR/$cur" ] || { rm -rf --one-file-system -- "${STAGE:?}/neudacha"; mkdir -p "$STAGE"; mv -- "$DIR/$cur" "$STAGE/neudacha"; }; mv -- "$OLD" "$DIR/$cur"; fi
    [ ! -f "$DIR/$cur/.world_make.txt" ] || mv -- "$DIR/$cur/.world_make.txt" "$MAKE"
    rm -rf --one-file-system -- "${STAGE:?}"
    if start; then echo "Сервер работает на прежнем мире, ничего не потеряно."; else echo "Не запустился и прежний. Пришли мне: journalctl -u monolith -n 60"; fi
    echo "Пришли мне ещё: cat /root/world-oshibka.txt"
  else
    rm -rf --one-file-system -- "${STAGE:?}"; if [ -n "$HALTED" ]; then echo; if start; then echo "Мир не менялся, сервер снова работает."; else echo "Сервер не запустился. Пришли мне: journalctl -u monolith -n 60"; fi; fi
  fi
  [ "$c" != 0 ] || c=1; exit "$c"
}
guard(){ trap back EXIT; trap 'exit 130' INT TERM HUP; }
calm(){ trap - EXIT INT TERM HUP; OLD=; }

# ------------------------------------------------------------------ только показать, сделать копию, отменить
if [ "${1:-}" = list ]; then gather; printf '\nКопии мира, время московское:\n'; list; exit 0; fi
if [ "${1:-}" = copy ]; then
  busy; [ -d "$DIR/$cur" ] || die "мира ещё нет"; mkdir -p "$B/keep"; chmod 700 "$B" "$B/keep"
  # новая копия вытеснила бы самую старую: старая остаётся в keep
  find "$B" -maxdepth 1 -type f -name 'monolith-*.tar.gz' -printf '%f\n' | sort -r | tail -n +"$KEEP" | while IFS= read -r f; do [ -e "$B/keep/$f" ] || ln "$B/$f" "$B/keep/$f" 2>/dev/null || cp -a "$B/$f" "$B/keep/$f"; done
  halt "Делаю копию мира. Сервер вернётся через пару минут"; say "Делаю копию"; r=0; runuser -u minecraft -- "$DIR/backup.sh" now || r=$?
  start || die "сервер не запустился. Пришли мне: journalctl -u monolith -n 60"
  [ "$r" = 0 ] || die "копия не сделалась, сервер снова работает. Пришли мне то, что написано выше"
  printf '\n\033[1;32mГОТОВО.\033[0m Копия сделана, сервер работает.\n'; gather; list; exit 0
fi
undo(){
  local b; b=$(last); [ -n "$b" ] || die "отменять нечего: возвратов не было"
  printf '\nНа место вернётся мир, который стоял до возврата (%s). Нынешний останется рядом.\n' "$(told "$b")"
  read -rp "Отменить возврат? Напиши ДА: " a || a=; yes "$a" || die "ничего не тронул"
  busy; halt "Мир возвращается. Сервер вернётся через минуту"
  local n; n="$cur.undone-$(date +%Y-%m-%d_%H-%M-%S)"; mv -- "$DIR/$cur" "$DIR/$n"; mv -- "$b" "$DIR/$cur"; [ ! -f "$DIR/$cur/.world_make.txt" ] || mv -- "$DIR/$cur/.world_make.txt" "$MAKE"
  if start; then printf '\n\033[1;32mГОТОВО.\033[0m Возврат отменён, сервер работает.\n'; exit 0; fi
  systemctl stop monolith.service || true; mv -- "$DIR/$cur" "$b"; mv -- "$DIR/$n" "$DIR/$cur"; start || true; die "с тем миром сервер не запустился, вернул нынешний. Пришли мне: journalctl -u monolith -n 60"
}
if [ "${1:-}" = undo ]; then undo; fi

# ------------------------------------------------------------------ что ставить
gather; loop=; [ "$(prop level-type "$P" | tr -d '\\')" != monolith_world:loop ] || loop=1
printf '\n\033[1mКопии мира, время московское:\033[0m\n'; list
[ -z "$loop" ] || printf '   Н) без копии: новая земля с карты, как в первый день\n'
b=$(last); [ -z "$b" ] || printf '   О) отменить прошлый возврат, он был %s\n' "$(told "$b")"
printf '\nБери копию, которая сделана ДО взрывов.\n'
read -rp "Номер или буква: " a || a=; a=${a//[[:space:]]/}; f=; how=
case "$a" in
  '') die "ничего не выбрано, на сервере ничего не изменилось";;
  О|о|O|o|0) undo;;
  Н|н|H|h|N|n) [ -n "$loop" ] || die "здесь обычный мир без карты, новую землю строить не из чего"; how=new;;
  *[!0-9]*) die "не понял «$a». Запусти ещё раз и напиши номер из списка";;
  *) a=$((10#$a)); [ "$a" -ge 1 ] && [ "$a" -le ${#copies[@]} ] || die "копии с номером $a нет"; f=${copies[$((a - 1))]}; n=${names[$((a - 1))]}
     [ "$n" = "$cur" ] || die "в этой копии другой мир: «$n», а сервер стоит на «$cur». Напиши мне, разберёмся"
     printf '\n\033[1mЧто вернуть?\033[0m\n  1) Землю: воронок нет, дома, техника и ящики стоят как в день копии.\n     Вещи, деньги, звания, страны и чат остаются нынешние.\n  2) Всё целиком, как в день копии: и землю, и вещи, и деньги.\n'
     read -rp "Цифра, просто Enter это 1: " m || m=; case "${m//[[:space:]]/}" in ''|1) how=land;; 2) how=all;; *) die "не понял «$m»";; esac;;
esac
case "$how" in
  new) printf '\nКарта построится заново. Пропадёт всё, что стоит на земле: постройки, ящики, техника, двери Цитадели закроются снова.\nВещи, деньги, звания, страны и чат останутся.\n';;
  land) printf '\nЗемля станет как %s. Что построено и поставлено позже, пропадёт. Цитадель и ключи тоже как в тот день.\n' "$(when "$(stamp "$f")")";;
  all) printf '\nВесь мир станет как %s. Вещи, деньги и звания, полученные позже, пропадут у всех.\n' "$(when "$(stamp "$f")")";;
esac
printf 'Нынешний мир не удаляю, он останется рядом.\n'
read -rp "Ставить? Напиши ДА: " a || a=; yes "$a" || die "ничего не тронул"

# ------------------------------------------------------------------ готовлю рядом, пока сервер работает
busy; [ -d "$DIR/$cur" ] || die "нынешнего мира нет на месте: $DIR/$cur"
have=$(du -sm "$DIR/$cur" | cut -f1); free=$(df -Pm "$DIR" | awk 'NR==2{print $4}'); [ "$free" -gt $(( have + have / 3 + 1024 )) ] || die "мало места: нужно $(( have + have / 3 + 1024 )) МБ, свободно $free МБ"
rm -rf --one-file-system -- "${STAGE:?}"; mkdir -p "$STAGE/$cur"; chmod 700 "$STAGE"; guard; W=$STAGE/$cur
if [ -n "$f" ]; then
  say "Проверяю и распаковываю копию. Это несколько минут, сервер пока работает"
  gzip -t "$f" || die "копия повреждена, возьми другую"
  # вместе с миром из копии нужна запись, до какого места земля была готова заранее; её может и не быть
  e=$(tar -xzf "$f" -C "$STAGE" "$cur" "${MAKE#"$DIR/"}" 2>&1) || if printf '%s\n' "$e" | grep -v 'world_make.txt: Not found in archive\|Exiting with failure status' | grep . ; then die "копия не распаковалась"; fi
  [ -f "$W/level.dat" ] || die "в копии нет мира"
  mkdir -p "$B/keep"; chmod 700 "$B/keep"; [ -e "$B/keep/$(basename "$f")" ] || ln "$f" "$B/keep/$(basename "$f")" 2>/dev/null || cp -a "$f" "$B/keep/$(basename "$f")"      # эту копию новые больше не вытеснят
fi
halt "Сервер возвращает старый мир. Вернёмся через несколько минут"
if [ "$how" != all ]; then
  # от копии остаётся земля и книга карты о том, что на ней стоит; всё прочее нынешнее
  [ -z "$f" ] || find "$W" -type f ! -path '*/region/*' ! -path '*/entities/*' ! -path '*/poi/*' ! -path "$W/monolith_world/*" ! -path "$W/monolith_mines.json" ! -path "$W/$MARK" -delete
  ( cd "$DIR/$cur" && find . \( -type d \( -name region -o -name entities -o -name poi \) -o -path ./monolith_world -o -path ./monolith_mines.json -o -path "./$MARK" -o -name session.lock -o -name .world_make.txt \) -prune -o -type f -print0 | tar --null -T - -cf - ) | tar -xf - -C "$W"
  [ -f "$W/level.dat" ] || die "не собралось: нет level.dat"
fi
if [ "$how" = new ] && [ -f "$DIR/$cur/$MARK" ]; then cp -a "$DIR/$cur/$MARK" "$W/$MARK"; fi

# ------------------------------------------------------------------ меняю местами
since=$(date '+%Y-%m-%d %H:%M:%S'); o="$DIR/$cur.before-restore-$(date +%Y-%m-%d_%H-%M-%S)"; OLD=$o; mv -- "$DIR/$cur" "$o"; mv -- "$W" "$DIR/$cur"
[ ! -f "$MAKE" ] || mv -- "$MAKE" "$o/.world_make.txt"                                                     # до какого места готовилась земля прежнего мира
made="$STAGE/${MAKE#"$DIR/"}"; if [ -f "$made" ]; then cp "$made" "$MAKE"; chown minecraft:minecraft "$MAKE"; else made=; fi
chown -R minecraft:minecraft "$DIR/$cur"
say "Запускаю сервер"
start || exit 1
if [ -n "$loop" ]; then journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -F '[monolith_world] the looped world is up' >/dev/null || { echo "  сервер запустился, но мир карты не поднялся"; exit 1; }; fi
calm; rm -rf --one-file-system -- "${STAGE:?}"
printf '\n\033[1;32mГОТОВО.\033[0m %s, сервер работает.\n' "$([ "$how" = new ] && echo "Земля новая" || echo "Старый мир на месте")"
printf 'Прежний мир лежит рядом (%s). Передумал: та же команда, буква О.\n' "$(size "$o")"
[ -z "$loop" ] || [ -n "$made" ] || printf 'Чтобы самолёты не ждали землю, набери здесь же: monolith cmd monolith world all\n'
