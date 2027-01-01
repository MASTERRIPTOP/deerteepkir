#!/usr/bin/env bash
# MONOLITH, всё одной командой: мод, потом карта, потом, если скажешь, обнуление сервера. Каждый шаг тот же самый, что и отдельной командой (mod.sh, map.sh, reset.sh), и так же возвращает прежнее, если что-то не вышло.
#     bash full.sh
set -uo pipefail
export LC_ALL=C.UTF-8
SRC=${FULL_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra}
say(){ printf '\n\033[1;31m☢\033[0m \033[1m%s\033[0m\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -d "${FULL_DIR:-/opt/monolith}/mods" ] || die "здесь нет сервера MONOLITH. Это набирают на VPS с Minecraft: сначала ssh root@адрес"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
for x in mod map reset; do curl -fsSL --retry 5 -o "$T/$x.sh" "$SRC/$x.sh" && bash -n "$T/$x.sh" || die "не скачалось: $x.sh. Набери команду ещё раз"; done
# GitHub до пяти минут отдаёт прежние копии: старый установщик поставил бы старый мод
new(){ local v; v=$(sed -n 's/^V=\([0-9.]*\).*/\1/p' "$T/$1.sh" | head -n 1); [ -n "$v" ] && [ "$(printf '%s\n%s\n' "$2" "$v" | sort -V | head -n 1)" = "$2" ]; }
new mod 9.17.0 && new map 1.5.2 || die "GitHub ещё отдаёт прежние файлы. Подожди пять минут и набери ту же команду"
step(){ # что это, файл, чем продолжить руками
  say "$1"
  bash "$T/$2.sh" || { printf '\nНа этом шаге остановились, дальше не иду. Что написано выше, пришли мне.\nПродолжить потом: та же команда, готовое она пропустит.\n'; exit 1; }
}
step "Шаг 1 из 3. Мод" mod
step "Шаг 2 из 3. Карта мира" map
say "Шаг 3 из 3. Обнуление"
printf 'Мод и карта стоят, сервер работает.\nОбнулить: удалить все миры, все копии и всё, что накопили игроки, и начать с чистой карты. Вернуть потом нельзя.\nПароли входа, вайтлист, админы, баны, моды и настройки остаются.\n'
read -rp "Обнулять? Напиши ДА, иначе просто нажми Enter: " a || a=
case "${a//[[:space:]]/}" in
  ДА|Да|да|YES|Yes|yes) step "Обнуляю" reset;;
  *) printf 'Не обнуляю. Захочешь потом:\n  bash <(curl -fsSL %s/reset.sh)\n' "$SRC";;
esac
printf '\n\033[1;32mВСЁ.\033[0m Игрокам нужна новая сборка: /play в боте или кабинет на сайте.\n'
