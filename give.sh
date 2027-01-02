#!/usr/bin/env bash
# «Выдать» для бота MONOLITH в Телеграме: деньги, звания, награды и вещи мода с картинками прямо из пульта игрока.
# Запускать от root на VPS 1, где сайт и бот (НЕ на игровом сервере):
#     bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/give.sh)
# Скачивает архив, запертый тем же паролем, что и мод, кладёт его в /root/monolith-give и запускает оттуда install.sh.
# Файлы бота не меняются. При любой ошибке бот остаётся таким, каким был. Убрать потом: bash /root/monolith-give/install.sh --undo
set -euo pipefail
export LC_ALL=C.UTF-8
V=1.2; SUM=a06960a3ae3d8d8f4b86857efb821e42577ccef56a3a1a529fdef699238b6170
SRC=${GIVE_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/ecb0fed4fe9f6411eab24b6aa3c99ff7f9ef2c5c}
W=/var/tmp/monolith-give; DIR=/root/monolith-give
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
sum(){ sha256sum < "$1" | cut -c1-64; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -f /root/monolith-bot/main.py ] || die "здесь нет бота MONOLITH. Эту команду запускают на VPS 1, где сайт и бот, а не на игровом сервере"
command -v openssl >/dev/null || die "нет openssl: apt install -y openssl"
rm -rf "$W"; mkdir -p "$W"; chmod 700 "$W"
printf '\n\033[1;31m☢\033[0m Скачиваю «Выдать» %s\n' "$V"
curl -fsSL --retry 5 --retry-delay 3 -o "$W/give.bin" "$SRC/give-$V.bin" || { rm -rf "$W"; die "не скачалось, попробуй ещё раз"; }
for i in 1 2 3; do
  read -rsp "Пароль (тот же, что от мода; вставь, его не видно): " pw; echo; pw=${pw//[[:space:]]/}
  if GIVE_PW="$pw" openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -pass env:GIVE_PW -in "$W/give.bin" -out "$W/give.tar" 2>/dev/null && [ "$(sum "$W/give.tar")" = "$SUM" ]; then break; fi
  rm -f "$W/give.tar"; [ "$i" != 3 ] || { rm -rf "$W"; die "пароль не подошёл три раза. На сервере ничего не изменилось. Запусти меня ещё раз"; }; echo "Не подошёл, попробуй ещё."
done
rm -rf "$DIR.new"; mkdir -p "$DIR.new"; tar -C "$DIR.new" -xf "$W/give.tar"; rm -rf "$W"
[ -f "$DIR.new/install.sh" ] && [ -f "$DIR.new/bot/give_panel.py" ] || { rm -rf "$DIR.new"; die "архив битый, запусти меня ещё раз"; }
rm -rf "$DIR"; mv "$DIR.new" "$DIR"
exec bash "$DIR/install.sh"
