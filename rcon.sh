#!/usr/bin/env bash
# Включает на сервере MONOLITH приём покупок из магазина доната (EasyDonate): магазин после оплаты сам присылает серверу команду.
# Делается это через RCON, удалённую консоль игры. Пароль к ней скрипт придумывает сам, прямо здесь, и показывает только тебе.
#     bash rcon.sh              включить (или показать, что уже включено)
#     bash rcon.sh only АДРЕС   пускать к консоли только с этих адресов (адреса магазина), остальным порт закрыт
#     bash rcon.sh off          выключить
# Сервер при включении и выключении перезапускается: игроков на минуту выкинет. Мод и мир не трогает.
set -euo pipefail
export LC_ALL=C.UTF-8
DIR=/opt/monolith; P=$DIR/server.properties; PORT=25575; UNDO=; since=
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
prop(){ sed -n "s/^$1=//p" "$2" | tr -d '\r' | head -n 1; }
setprop(){
  local k=$1 v=$2 t; t=$(mktemp "$DIR/.props.XXXXXX")
  K="$k" VAL="$v" awk 'BEGIN{ FS = "="; k = ENVIRON["K"]; v = ENVIRON["VAL"]; put = 0 } { sub(/\r$/, "") } $1 == k { if (!put) print k "=" v; put = 1; next } { print } END{ if (!put) print k "=" v }' "$P" > "$t"
  chown --reference="$P" "$t"; chmod 640 "$t"; mv "$t" "$P"
}
agreed(){ case "${1//[[:space:]]/}" in ДА|Да|да|YES|Yes|yes|Y|y) return 0;; *) return 1;; esac; }
wall(){ command -v ufw >/dev/null 2>&1 && ufw status 2>/dev/null | head -n 1 | grep -qi 'active' && ! ufw status 2>/dev/null | head -n 1 | grep -qi 'inactive'; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -d "$DIR/mods" ] && [ -f /etc/systemd/system/monolith.service ] && [ -f "$P" ] || die "здесь нет сервера MONOLITH"

up(){
  local s=$1 i
  for i in $(seq 1 180); do
    if journalctl -u monolith --since "$s" -o cat 2>/dev/null | grep -F 'Done (' >/dev/null; then return 0; fi
    if [ "$(systemctl show -p NRestarts --value monolith)" -ge 2 ] || systemctl is-failed -q monolith; then return 1; fi
    [ $((i % 6)) != 0 ] || echo "  запускается, прошло $((i * 5)) с"; sleep 5
  done; return 1
}
# Второе слово: что сделать, пока сервер стоит. Игра, останавливаясь, может записать server.properties по-своему, поэтому настройки ставятся только после остановки.
restart(){ monolith cmd say "$1" >/dev/null 2>&1 || true; sleep 5; since=$(date '+%Y-%m-%d %H:%M:%S'); systemctl stop monolith.service 2>/dev/null; sleep 2; [ -z "${2:-}" ] || "$2"; systemctl reset-failed monolith.service 2>/dev/null || true; systemctl start monolith.service; up "$since"; }
# Консоль поднимается чуть позже слова «Done»: ждём до полутора минут строку в журнале или открытый порт.
listens(){
  local i; for i in $(seq 1 30); do
    if journalctl -u monolith --since "$1" -o cat 2>/dev/null | grep -F 'RCON running on' >/dev/null; then return 0; fi
    if command -v ss >/dev/null 2>&1 && ss -ltn 2>/dev/null | grep -E "[:.]$PORT[[:space:]]" >/dev/null; then return 0; fi
    sleep 3
  done; return 1
}
show(){
  printf '\nВпиши это в панели EasyDonate, в настройках сервера (способ выдачи RCON):\n  адрес   тот же, по которому игроки заходят на сервер (IP этого VPS)\n  порт    %s\n  пароль  %s\n' "$(prop rcon.port "$P")" "$(prop rcon.password "$P")"
  printf 'Пароль никому не показывай и мне не присылай: с ним на сервере можно всё. Показать ещё раз: bash rcon.sh\n'
}
on(){ [ "$(prop enable-rcon "$P")" = true ] && [ -n "$(prop rcon.password "$P")" ]; }

# ------------------------------------------------------------------ только с этих адресов
if [ "${1:-}" = only ]; then
  shift; [ $# -ge 1 ] || die "после only напиши адреса магазина через пробел, например: bash rcon.sh only 1.2.3.4 5.6.7.8"
  on || die "приём покупок ещё не включён. Сначала: bash rcon.sh"
  for a in "$@"; do [[ "$a" =~ ^[0-9]{1,3}(\.[0-9]{1,3}){3}(/[0-9]{1,2})?$ ]] || die "«$a» не похоже на адрес вида 1.2.3.4"; done
  wall || die "на этом сервере не включён ufw, закрыть порт мне нечем. Порт сейчас открыт всем, защищает его только пароль. На сервере ничего не изменилось"
  port=$(prop rcon.port "$P")
  ufw --force delete allow "$port"/tcp >/dev/null 2>&1 || true
  for a in "$@"; do ufw allow from "$a" to any port "$port" proto tcp comment 'MONOLITH donate' >/dev/null; echo "  к порту $port пускаю $a"; done
  printf '\n\033[1;32mГОТОВО.\033[0m К консоли доната пускает только эти адреса. Сервер не перезапускался.\n'; exit 0
fi

# ------------------------------------------------------------------ выключить
if [ "${1:-}" = off ]; then
  [ "$(prop enable-rcon "$P")" = true ] || die "приём покупок и так выключен. На сервере ничего не изменилось"
  printf '\nВыключу приём покупок. Магазин больше не сможет выдавать купленное, пока не включишь снова.\nСервер перезапустится.\n'
  read -rp "Выключать? Напиши ДА: " ok || ok=; agreed "$ok" || die "не выключаю. На сервере ничего не изменилось"
  port=$(prop rcon.port "$P"); cp -a "$P" "$P.before-rcon-off"; none(){ setprop enable-rcon false; setprop rcon.password ""; }
  if wall; then ufw --force delete allow "$port"/tcp >/dev/null 2>&1 || true; ufw status numbered 2>/dev/null | grep -F 'MONOLITH donate' | grep -oE '^\[ *[0-9]+' | tr -d '[ ' | sort -rn | while read -r n; do ufw --force delete "$n" >/dev/null 2>&1 || true; done; fi
  say "Перезапускаю сервер"
  if restart "Сервер перезапускается, вернёмся через минуту" none; then printf '\n\033[1;32mГОТОВО.\033[0m Приём покупок выключен, пароль стёрт.\n'; exit 0; fi
  echo "Не запустился. Пришли мне: journalctl -u monolith -n 60"; exit 1
fi
[ -z "${1:-}" ] || die "не знаю слова «$1». Включить: bash rcon.sh   Только с адресов магазина: bash rcon.sh only АДРЕС   Выключить: bash rcon.sh off"

# ------------------------------------------------------------------ включить
if on; then echo "Приём покупок уже включён."; show; exit 0; fi
rollback(){
  local c=$?; trap - EXIT; [ "$c" != 0 ] || exit 0
  if [ -n "$UNDO" ]; then
    say "Не вышло. Возвращаю как было"
    journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -v '^\s*at ' | tail -n 40 > /root/rcon-oshibka.txt || true
    old(){ cp -a "$UNDO" "$P"; rm -f "${UNDO:?}"; }
    if restart "Сервер перезапускается, вернёмся через минуту" old; then echo "Сервер снова работает, как до этого."; else echo "И так не запустился. Пришли мне: journalctl -u monolith -n 60"; fi
    echo "Пришли мне: cat /root/rcon-oshibka.txt"
  fi
  exit "$c"
}
trap rollback EXIT
printf '\nВключу приём покупок из магазина доната: магазин после оплаты сам пришлёт серверу команду выдачи.\nДля этого у сервера открывается удалённая консоль (RCON) на порту %s. Пароль к ней я придумаю сам, длинный, и покажу только тебе.\nСервер перезапустится: игроков на минуту выкинет. Мод, карта и мир не меняются.\nВыключить потом: bash rcon.sh off\n' "$PORT"
read -rp "Включать? Напиши ДА: " ok || ok=; agreed "$ok" || { trap - EXIT; die "не включаю. На сервере ничего не изменилось"; }
command -v openssl >/dev/null 2>&1 || die "на сервере нет openssl, пароль придумать нечем. На сервере ничего не изменилось"
pw=$(openssl rand -hex 20); [ "${#pw}" = 40 ] || die "пароль не получился. На сервере ничего не изменилось"
UNDO=$P.before-rcon-$(date +%Y-%m-%d_%H-%M-%S); cp -a "$P" "$UNDO"
new(){ setprop enable-rcon true; setprop rcon.port "$PORT"; setprop rcon.password "$pw"; setprop broadcast-rcon-to-ops false; }
say "Перезапускаю сервер"
restart "Включаем донат. Вернёмся через минуту" new || exit 1; pw=
listens "$since" || { echo "  сервер запустился, но консоль доната не поднялась. Что он об этом сказал:"; journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -iE 'rcon|remote control' | tail -n 5 || true; echo "  в настройках сейчас: enable-rcon=$(prop enable-rcon "$P"), порт $(prop rcon.port "$P"), пароль $( [ -n "$(prop rcon.password "$P")" ] && echo есть || echo пустой )"; exit 1; }
if wall; then ufw allow "$PORT"/tcp comment 'MONOLITH donate' >/dev/null; echo "  в ufw открыт порт $PORT"; fi
rm -f "${UNDO:?}"; UNDO=
printf '\n\033[1;32mГОТОВО.\033[0m Сервер принимает покупки.\n'
show
printf '\nЕсли у VPS есть свой экран «Firewall» в личном кабинете хостинга, открой там порт %s (TCP).\nКогда узнаешь адреса, с которых магазин ходит к серверу (спроси у поддержки EasyDonate), закрой порт для остальных:\n  bash rcon.sh only АДРЕС1 АДРЕС2\n' "$PORT"
