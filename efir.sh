#!/usr/bin/env bash
# «Эфир» для бота MONOLITH в Телеграме: события игрового сервера в чат, топы, карточки игроков, сезон, статусы, тикеты из Discord.
# Запускать от root на VPS 1, где сайт и бот (НЕ на игровом сервере):
#     bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/efir.sh)
# Скачивает архив, запертый тем же паролем, что и мод, кладёт его в /root/monolith-efir и запускает оттуда install.sh.
# Файлы бота не меняются. При любой ошибке бот остаётся таким, каким был. Убрать потом: bash /root/monolith-efir/install.sh --undo
set -euo pipefail
export LC_ALL=C.UTF-8
V=1.2; SUM=01f54553f8b13f9b1951450c864f8d7c23f1d99225572953b40234b55a8d9b51
SRC=${EFIR_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/f83c72c348e7818a09a08e00e6d863577dec89b8}
W=$(mktemp -d /var/tmp/monolith-efir.XXXXXX); DIR=${EFIR_DIR:-/root/monolith-efir}; BOT=${EFIR_BOT:-/root/monolith-bot}
die(){ printf '\nСТОП: %s\n' "$*"; rm -rf "$W"; exit 1; }
sum(){ sha256sum < "$1" | cut -c1-64; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -f "$BOT/main.py" ] || die "здесь нет бота MONOLITH. Эту команду запускают на VPS 1, где сайт и бот, а не на игровом сервере"
command -v openssl >/dev/null || die "нет openssl: apt install -y openssl"
chmod 700 "$W"
printf '\n\033[1;31m☢\033[0m Скачиваю «Эфир» %s\n' "$V"
curl -fsSL --retry 5 --retry-delay 3 -o "$W/efir.bin" "$SRC/efir-$V.bin" || die "не скачалось, попробуй ещё раз"
for i in 1 2 3; do
  read -rsp "Пароль (тот же, что от мода; вставь, его не видно): " pw || pw=; echo; pw=${pw//[[:space:]]/}
  if EFIR_PW="$pw" openssl enc -d -aes-256-cbc -pbkdf2 -iter 300000 -pass env:EFIR_PW -in "$W/efir.bin" -out "$W/efir.tar" 2>/dev/null && [ "$(sum "$W/efir.tar")" = "$SUM" ]; then break; fi
  rm -f "$W/efir.tar"; [ "$i" != 3 ] || die "пароль не подошёл три раза. На сервере ничего не изменилось. Запусти меня ещё раз"; echo "Не подошёл, попробуй ещё."
done
rm -rf "$DIR.new"; mkdir -p "$DIR.new"; tar -C "$DIR.new" -xf "$W/efir.tar"; rm -rf "$W"
[ -f "$DIR.new/install.sh" ] && [ -f "$DIR.new/bot/efir.py" ] && [ -f "$DIR.new/bot/efir_boot.py" ] && [ -f "$DIR.new/bot/efir_tickets.py" ] && [ -f "$DIR.new/bot/efir_line/gateway.py" ] || { rm -rf "$DIR.new"; printf '\nСТОП: архив битый, запусти меня ещё раз\n'; exit 1; }
rm -rf "$DIR"; mv "$DIR.new" "$DIR"
exec bash "$DIR/install.sh"
