#!/usr/bin/env bash
# На VPS с сайтом: в сборке для игроков и в боте вместо номера сервера будет имя. Тогда при переезде меняется только запись в Cloudflare.
set -euo pipefail
NAME=play.monolith-arsenal.com
for u in monolith-api monolith-bot; do
  systemctl cat $u.service >/dev/null 2>&1 || { echo "СТОП: здесь нет службы $u. Это точно VPS с сайтом?"; exit 1; }
  mkdir -p /etc/systemd/system/$u.service.d; printf '[Service]\nEnvironment=MC_ADDRESS=%s\n' "$NAME" > /etc/systemd/system/$u.service.d/address.conf
done
systemctl daemon-reload; systemctl restart monolith-api monolith-bot; sleep 4
systemctl is-active -q monolith-api && systemctl is-active -q monolith-bot && echo "Готово: в новых сборках адрес $NAME"
