#!/usr/bin/env bash
# Обнуление сервера MONOLITH: удаляет все миры, всё, что накопили игроки, и все копии мира. ВЕРНУТЬ УДАЛЁННОЕ НЕЛЬЗЯ.
#     bash reset.sh show     только показать, что будет удалено и что останется
#     bash reset.sh          показать и, если напишешь ОБНУЛИТЬ, удалить
# Уходит вместе с мирами: постройки, вещи, деньги, звания, награды, страны, техника, чат и фото в КПК, сезон, ключи.
# Остаётся: моды и настройки, вайтлист, админы, баны, пароли входа, привязки Telegram и Discord, папка monolith (радио, ТВ, донат), боты.
# Сначала убирает миры в сторону и поднимает сервер с новым миром. Поднялся: удаляет прежнее навсегда. Не поднялся или оборвалась связь: возвращает всё как было.
set -euo pipefail
export LC_ALL=C.UTF-8
DIR=/opt/monolith; P=$DIR/server.properties; HOLD=$DIR/.obnulenie; DATA=$DIR/monolith/bridge-data.json; MAKE=$DIR/config/monolith/world_make.txt; BEFORE=$DIR/server.properties.before-map; MARK=.map-version
MOVED=; since=; cur=
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
prop(){ sed -n "s/^$1=//p" "$2" | tr -d '\r' | head -n 1; }
size(){ du -shc -- "$@" 2>/dev/null | tail -n 1 | cut -f1; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -d "$DIR/mods" ] && [ -f /etc/systemd/system/monolith.service ] && [ -f "$P" ] || die "здесь нет сервера MONOLITH"
[ -z "${1:-}" ] || [ "$1" = show ] || die "не знаю слова «$1». Посмотреть: bash reset.sh show   Обнулить: bash reset.sh"
if [ -s /var/lib/monolith-pereezd/pid ] && grep -s pereezd "/proc/$(cat /var/lib/monolith-pereezd/pid)/cmdline" >/dev/null; then die "ещё идёт переезд. Дождись ГОТОВО и запусти меня снова"; fi
cur=$(prop level-name "$P"); cur=${cur:-world}
case "$cur" in */*|.*|mods|config|backups|monolith|libraries|logs|versions) die "странное имя мира в server.properties: «$cur». Ничего не трогаю";; esac
[ ! -L "$DIR/$cur" ] || die "папка мира «$cur» это ссылка на другое место. Такое я сам не удаляю"

# ------------------------------------------------------------------ что есть
worlds=(); while IFS= read -r -d '' w; do case "$(basename "$w")" in mods|config|backups|monolith|libraries|logs|versions|.*) ;; *) worlds+=("$w");; esac; done < <(find "$DIR" -mindepth 2 -maxdepth 2 -name level.dat -printf '%h\0' | sort -zu)
seen=; for w in "${worlds[@]}"; do [ "$w" != "$DIR/$cur" ] || seen=1; done; if [ -z "$seen" ] && [ -d "$DIR/$cur" ]; then worlds+=("$DIR/$cur"); fi
copies=(); if [ -d "$DIR/backups" ]; then while IFS= read -r -d '' f; do copies+=("$f"); done < <(find "$DIR/backups" -maxdepth 1 -type f \( -name 'monolith-*.tar.gz' -o -name 'monolith-*.tar.gz.part' \) -print0 | sort -z); fi
map=$(find "$DIR/mods" -maxdepth 1 -name 'monolith-world-*.jar' -printf '%f\n' | sort -V | tail -n 1 | sed -n 's/^monolith-world-\([0-9.]*\)\.jar$/\1/p')

printf '\n\033[1mБудет удалено навсегда:\033[0m\n'
[ ${#worlds[@]} -gt 0 ] || echo "  миров нет"
for w in "${worlds[@]}"; do n=$(find "$w/playerdata" -maxdepth 1 -name '*.dat' 2>/dev/null | wc -l || true); printf '  мир «%s»%s: %s, игроков в нём %s\n' "$(basename "$w")" "$([ "$w" = "$DIR/$cur" ] && echo ', сейчас на нём сервер')" "$(size "$w")" "$n"; done
if [ ${#copies[@]} -gt 0 ]; then printf '  копии мира: %s шт., %s\n' "${#copies[@]}" "$(size "${copies[@]}")"; for f in "${copies[@]}"; do printf '    %s\n' "$(basename "$f")"; done; else echo "  копий мира нет"; fi
[ ! -d "$HOLD" ] || printf '  остатки прошлого обнуления: %s\n' "$(size "$HOLD")"
printf 'Вместе с мирами уходит всё, что в них: постройки, вещи, деньги, звания, награды, страны, техника, дома, чат и фото КПК, сезон и ключи.\n'
allowed=$(grep -o '"name"' "$DIR/whitelist.json" 2>/dev/null | wc -l || true); ops=$(grep -o '"name"' "$DIR/ops.json" 2>/dev/null | wc -l || true)
printf '\n\033[1mОстанется:\033[0m\n  моды и все настройки, вайтлист (%s), админы (%s), баны\n  пароли входа: иначе чужой занял бы твой ник первым\n  привязки Telegram и Discord, боты, папка monolith: радио, ТВ, донат\n' "$allowed" "$ops"
printf 'Копии на других машинах (старый сервер, телефон) я не вижу и не трогаю.\n'
[ "${1:-}" != show ] || { printf '\nЯ только показал, на сервере ничего не изменилось. Обнулить: та же команда без слова show.\n'; exit 0; }
[ ${#worlds[@]} -gt 0 ] || [ ${#copies[@]} -gt 0 ] || [ -d "$HOLD" ] || die "обнулять нечего"
if pgrep -f "$DIR/backup.sh" >/dev/null 2>&1 || pgrep -f '^bash ./backup.sh' >/dev/null 2>&1; then die "прямо сейчас делается копия мира. Подожди пару минут и запусти меня снова"; fi

printf '\n\033[1;31mВернуть это будет нельзя.\033[0m\n'
read -rp "Точно? Напиши слово ОБНУЛИТЬ: " ok || ok=; ok=${ok//[[:space:]]/}; [ "${ok^^}" = ОБНУЛИТЬ ] || die "не обнуляю. На сервере ничего не изменилось"

up(){
  local s=$1 i
  for i in $(seq 1 240); do
    if journalctl -u monolith --since "$s" -o cat 2>/dev/null | grep -F 'Done (' >/dev/null; then return 0; fi
    if [ "$(systemctl show -p NRestarts --value monolith)" -ge 2 ] || systemctl is-failed -q monolith; then return 1; fi
    [ $((i % 6)) != 0 ] || echo "  строит новый мир, прошло $((i * 5)) с"; sleep 5
  done; return 1
}
start(){ since=$(date '+%Y-%m-%d %H:%M:%S'); sleep 1; systemctl reset-failed monolith.service 2>/dev/null || true; systemctl start monolith.service; up "$since"; }
back(){
  local c=$? w; set +e; trap - EXIT; trap '' INT TERM HUP                          # связь могла оборваться: писать уже некуда, а вернуть всё надо
  if [ -n "$MOVED" ]; then
    say "Новый мир не поднялся или меня прервали. Возвращаю всё как было, ничего не удалено"
    journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -v '^\s*at ' | tail -n 40 > /root/reset-oshibka.txt || true
    systemctl stop monolith.service || true
    if [ -d "$MOVED/worlds/$cur" ] && [ -e "$DIR/$cur" ]; then rm -rf --one-file-system -- "${DIR:?}/${cur:?}"; fi          # мир, которому несколько минут от роду
    for w in "$MOVED"/worlds/*; do [ ! -e "$w" ] || mv -- "$w" "$DIR/"; done
    [ ! -f "$MOVED/bridge-data.json" ] || cp -a "$MOVED/bridge-data.json" "$DATA"; [ ! -f "$MOVED/world_make.txt" ] || mv "$MOVED/world_make.txt" "$MAKE"; [ ! -f "$MOVED/before-map" ] || mv "$MOVED/before-map" "$BEFORE"
    rm -rf --one-file-system -- "${MOVED:?}"; rmdir "$HOLD" 2>/dev/null || true
    if start; then echo "Сервер снова работает на прежнем мире."; else echo "Не запустился и прежний. Пришли мне: journalctl -u monolith -n 60"; fi
    echo "Пришли мне: cat /root/reset-oshibka.txt"
  fi
  [ "$c" != 0 ] || c=1; exit "$c"
}

# ------------------------------------------------------------------ в сторону, новый мир, и только потом удалить
say "Предупреждаю игроков и останавливаю сервер"
monolith cmd say "Сервер обнуляется: начинаем с чистого мира. Вернёмся через несколько минут" >/dev/null 2>&1 || true; sleep 10
since=$(date '+%Y-%m-%d %H:%M:%S'); trap back EXIT; trap 'exit 130' INT TERM HUP; systemctl stop monolith.service
MOVED=$HOLD/$(date +%Y-%m-%d_%H-%M-%S); mkdir -p "$MOVED/worlds"; chmod 700 "$HOLD"
[ ! -f "$DATA" ] || cp -a "$DATA" "$MOVED/bridge-data.json"
for w in "${worlds[@]}"; do mv -- "$w" "$MOVED/worlds/"; done
[ ! -f "$MAKE" ] || mv "$MAKE" "$MOVED/world_make.txt"                                              # до какого места готовилась земля прежнего мира
if [ -f "$BEFORE" ]; then old=$(prop level-name "$BEFORE"); old=${old:-world}; [ -e "$DIR/$old" ] || mv "$BEFORE" "$MOVED/before-map"; fi          # настройки мира, которого больше нет
# чаты стран: страны в новом мире получат те же номера, и чужая группа стала бы читать новую страну
if [ -f "$DATA" ]; then
  if command -v python3 >/dev/null 2>&1; then
    python3 -I - "$DATA" <<'PY' || echo "  чаты стран не разобрались: проверь их в КПК, «Связь», «Чаты сервера»"
import json, os, sys
f = sys.argv[1]; s = os.stat(f); d = json.load(open(f, encoding="utf-8")); r = d.get("rooms") or []; k = [x for x in r if not str(x.get("scope", "")).startswith("c:")]
if len(k) != len(r):
    d["rooms"] = k; t = f + ".tmp"
    with open(t, "w", encoding="utf-8") as o: json.dump(d, o, ensure_ascii=False, indent=2)
    os.chown(t, s.st_uid, s.st_gid); os.chmod(t, s.st_mode & 0o777); os.replace(t, f); print("  отвязал чаты прежних стран:", len(r) - len(k))
PY
  else echo "  нет python3: чаты прежних стран остались привязаны, отвяжи их в КПК, «Связь», «Чаты сервера»"; fi
fi
say "Поднимаю сервер с новым миром. Первый раз это дольше обычного"
start || exit 1
if [ -n "$map" ] && [ "$(prop level-type "$P" | tr -d '\\')" = monolith_world:loop ]; then
  journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -F '[monolith_world] the looped world is up' >/dev/null || { echo "  сервер запустился, но мир карты не поднялся"; exit 1; }
  printf '%s\n' "$map" > "$DIR/$cur/$MARK"; chown minecraft:minecraft "$DIR/$cur/$MARK"
fi
trap - EXIT INT TERM HUP; MOVED=
say "Новый мир работает. Удаляю прежние миры и копии"
rm -rf --one-file-system -- "${HOLD:?}"; [ ${#copies[@]} -eq 0 ] || rm -f -- "${copies[@]}"
printf '\n\033[1;32mГОТОВО.\033[0m Сервер обнулён: мир новый%s, игроки с нуля, старых миров и копий нет. Свободно на диске: %s.\n' "${map:+ (карта $map)}" "$(df -Ph "$DIR" | awk 'NR==2{print $4}')"
# с 9.13.0 сервер умеет сделать заранее всю карту целиком, раньше только круг около оператора
mod=$(find "$DIR/mods" -maxdepth 1 -name 'monolith-aviation*.jar' -printf '%f\n' | grep -oE '[0-9]+\.[0-9]+\.[0-9]+' | sort -V | tail -n 1 || true)
if [ -n "$map" ] && [ -n "$mod" ] && [ "$(printf '%s\n9.13.0\n' "$mod" | sort -V | head -n 1)" = 9.13.0 ]; then land='набери здесь же: monolith cmd monolith world all'; else land='зайди в игру оператором и набери: /monolith world make 3000'; fi
printf '\nВходишь со своим прежним паролем, админка на месте.\nЧтобы самолёты не ждали землю, %s\nНовая копия мира сделается сама при следующем запуске сервера.\n' "$land"
