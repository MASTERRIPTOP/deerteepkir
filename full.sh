#!/usr/bin/env bash
# MONOLITH, всё одной командой. Сама понимает, где её запустили:
#     bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/full.sh)
#   на сервере игры:   мод, карта мира, приём покупок, цены доната в КПК, линия к общему боту
#   на сервере сайта:  инвентарь игроков в пульте бота, музыка, видео и голосовые в общем боте, статусы на странице «Поддержка»
# Каждый шаг тот же самый, что и отдельной командой (mod.sh, map.sh, rcon.sh, donat.sh, svyaz.sh, give.sh), и так же возвращает прежнее, если что-то не вышло.
# Мир, деньги и вещи игроков ни один шаг не удаляет.
set -uo pipefail
export LC_ALL=C.UTF-8
SRC=${FULL_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra}
GAME=${FULL_DIR:-/opt/monolith}; BOT=${FULL_BOT:-/opt/monolith-discord}; WWW=${FULL_WWW:-/var/www/monolith-arsenal}; DESK=${FULL_DESK:-/root/monolith-bot}
say(){ printf '\n\033[1;31m☢\033[0m \033[1m%s\033[0m\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
[ "$(id -u)" = 0 ] || die "нужен root"
WHERE=; [ ! -d "$GAME/mods" ] || WHERE=game; [ -n "$WHERE" ] || [ ! -d "$BOT" ] && [ ! -d "$WWW" ] && [ ! -f "$DESK/mc_panel.py" ] || WHERE=${WHERE:-site}
[ -n "$WHERE" ] || die "здесь нет ни сервера MONOLITH, ни сайта. Это набирают на самом сервере: сначала ssh root@адрес"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT; WENT=; FAIL=
if [ $WHERE = game ]; then NEED="mod map rcon donat svyaz"; else NEED="svyaz donat"; [ ! -f "$DESK/mc_panel.py" ] || NEED="give $NEED"; fi
for x in $NEED; do curl -fsSL --retry 5 -o "$T/$x.sh" "$SRC/$x.sh" && bash -n "$T/$x.sh" || die "не скачалось: $x.sh. Набери команду ещё раз"; done
# GitHub до пяти минут отдаёт прежние копии: старый установщик поставил бы старый мод
new(){ local v; v=$(sed -n 's/^V=\([0-9.]*\).*/\1/p' "$T/$1.sh" | head -n 1); [ -n "$v" ] && [ "$(printf '%s\n%s\n' "$2" "$v" | sort -V | head -n 1)" = "$2" ]; }
must(){ # что это, файл: без этого дальше не идём
  say "$1"
  bash "$T/$2.sh" || { printf '\nНа этом шаге остановились, дальше не иду. Что написано выше, пришли мне.\nПродолжить потом: та же команда, готовое она пропустит.\n'; exit 1; }
}
may(){ # не вышло: остальное от этого не зависит
  say "$1"
  if bash "$T/$2.sh"; then WENT="$WENT\n  \033[1;32mготово\033[0m  $3"; else FAIL=1; WENT="$WENT\n  \033[1;33mне вышло\033[0m $3. Повторить: bash <(curl -fsSL $SRC/$2.sh)"; fi
}
if [ $WHERE = game ]; then
  new mod 9.18.3 && new map 1.6.3 || die "GitHub ещё отдаёт прежние файлы. Подожди пять минут и набери ту же команду"
  must "Шаг 1 из 5. Мод" mod
  must "Шаг 2 из 5. Карта мира" map
  may "Шаг 3 из 5. Приём покупок из магазина" rcon "приём покупок"
  may "Шаг 4 из 5. Цены доната в КПК" donat "цены доната в КПК"
  may "Шаг 5 из 5. Музыка, видео и голосовые: линия к боту" svyaz "линия к боту"
  printf '\n\033[1;32mВСЁ.\033[0m Мод и карта стоят.'; printf '%b\n' "$WENT"
  printf '\nИгрокам нужна новая сборка: /play в боте или кабинет на сайте.\nНа сервере сайта набери эту же команду: там она поставит инвентарь игроков в бот, музыку, видео и голосовые.\n'
else
  n=2; i=0; if [ -f "$DESK/mc_panel.py" ]; then n=3; i=1; may "Шаг 1 из 3. Инвентарь игроков в пульте бота" give "инвентарь игроков в пульте бота: /server, игрок, «Инвентарь»"; fi
  may "Шаг $((i + 1)) из $n. Музыка, видео и голосовые в общем боте" svyaz "музыка, видео и голосовые"
  may "Шаг $((i + 2)) из $n. Статусы на странице «Поддержка»" donat "статусы на сайте"
  printf '\n\033[1;32mВСЁ.\033[0m'; printf '%b\n' "$WENT"
fi
[ -z "$FAIL" ] || printf '\nЧто не вышло, пришли мне снимком: остальное стоит и работает.\n'
