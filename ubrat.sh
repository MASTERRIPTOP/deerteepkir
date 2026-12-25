#!/usr/bin/env bash
# Прощается со СТАРЫМ сервером MONOLITH после переезда. Запускать на старом:
#     bash ubrat.sh
# 1. Проверяет, что новый сервер работает и мир на нём есть.
# 2. Увозит на новый последнюю копию всего, что здесь лежит, и сверяет её.
# 3. Показывает, что сотрёт, и ждёт слово «удалить».
# 4. Стирает игру, мир, пароли игроков и ключи и выключает машину.
# Без сверенной копии на новом сервере и без слова «удалить» не стирает ничего.
set -euo pipefail
export LC_ALL=C.UTF-8
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\nЗдесь ничего не стёрто.\n' "$*"; exit 1; }
[ "$(id -u)" = 0 ] || die "нужен root"
U=/etc/systemd/system/monolith-moved.service; D=/opt/monolith
[ -f "$U" ] && [ -d "$D" ] || die "это не старый сервер: переезда отсюда не было. Старый открывается так: ssh root@95.181.162.50"
if systemctl is-active -q monolith.service; then die "здесь сейчас работает игра, такое я не стираю"; fi
NEW=$(sed -n 's#^ExecStart=.*/sign\.py \([0-9.]*\) .*#\1#p' "$U"); [ -n "$NEW" ] || die "не понял, куда переехали"
ME=$(ip -4 -o addr show scope global | awk '{sub("/.*","",$4); print $4}' | xargs)
case " $ME " in *" $NEW "*) die "это НОВЫЙ сервер, а стирать надо старый";; esac

# что-то ещё, кроме игры: выключится вместе с машиной, поэтому решает хозяин
gp=$(sed -n 's#^ExecStart=.*/sign\.py [0-9.]* \([0-9]*\).*#\1#p' "$U"); gp=${gp:-25565}
more=$({
  ss -Hltnp | awk '{print "tcp", $4, $NF}'; ss -Hlunp | awk '{print "udp", $4, $NF}'
} | awk -v gp="$gp" '
  $2 ~ /^(127\.|\[::1\]|\[::ffff:127\.)/ { next }
  { port = $2; sub(/.*:/, "", port); who = ""; if (match($3, /"[^"]+"/)) who = substr($3, RSTART + 1, RLENGTH - 2) }
  who ~ /^(sshd|systemd|systemd-resolve|systemd-network|systemd-timesyn|chronyd|ntpd|dhclient|dhcpcd|tailscaled)$/ { next }
  $1 == "tcp" && (port == gp || port == 22) || $1 == "udp" && port ~ /^(68|546|123)$/ { next }
  { print "порт " port "/" $1 (who == "" ? "" : ", программа " who) }' | sort -u || true)
for f in /etc/systemd/system/*.service; do
  n=$(basename "$f"); if [ ! -f "$f" ] || [ -L "$f" ]; then continue; fi; case "$n" in monolith*|tailscaled*|cloud-*|snap*) continue;; esac
  if systemctl is-active -q "$n"; then more="$more"$'\n'"служба $n"; fi
done
if command -v docker > /dev/null; then c=$(docker ps --format 'контейнер {{.Names}}' 2>/dev/null || true); [ -z "$c" ] || more="$more"$'\n'"$c"; fi
more=$(printf '%s\n' "$more" | sed '/^$/d')
if [ -n "$more" ]; then
  printf '\nНа этой машине работает не только игра:\n'; printf '%s\n' "$more" | sed 's/^/  /'
  printf 'Если её выключить, это тоже перестанет работать.\nНе знаешь, что это, пришли мне этот экран.\n\n'
  read -rp 'Если это не нужно, напиши слово дальше: ' a < /dev/tty || a=
  case "$a" in дальше|Дальше|ДАЛЬШЕ|"дальше ") ;; *) die "оставил всё как есть";; esac
fi

S=$(mktemp -d); trap 'ssh -o ControlPath="$S/c" -O exit "root@$NEW" 2>/dev/null || true; rm -rf "$S"' EXIT
O=(-o ControlMaster=auto -o ControlPath="$S/c" -o ControlPersist=1800 -o ConnectTimeout=15 -o StrictHostKeyChecking=accept-new -o ServerAliveInterval=15 -o LogLevel=ERROR)
r(){ ssh "${O[@]}" "root@$NEW" "$@" < /dev/null; }
printf '\nСначала последняя копия уедет на новый сервер.\nСейчас спросит пароль НОВОГО сервера, %s.\n' "$NEW"
ssh "${O[@]}" "root@$NEW" true || die "не вошёл на новый сервер"

say "1 из 3. Смотрю на новый сервер"
w=$(sed -n 's/^level-name=//p' "$D/server.properties" 2>/dev/null | tr -d '\r'); w=${w:-world}
[ "$(r 'systemctl is-active monolith.service' || true)" = active ] && r 'journalctl -u monolith -o cat --no-pager _SYSTEMD_INVOCATION_ID=$(systemctl show -p InvocationID --value monolith) | grep -qF "Done (" || timeout 30 monolith cmd list | grep -qE "[0-9]+.*[0-9]+"' || die "на новом сервере игра сейчас не работает. Сначала включи её там"
r "test -s '$D/$w/level.dat' && test -f /var/lib/monolith-pereezd/moved" || die "на новом сервере нет мира или переезд не закончен"
printf '  игра работает, мир %s на месте, сохранён %s\n' "$w" "$(r "date -d @\$(stat -c %Y '$D/$w/level.dat') '+%d.%m в %H:%M'")"
r "ls $D/mods | grep -E '^monolith'" | sed 's/^/  мод /' || true

say "2 из 3. Увожу последнюю копию"
L=(opt etc root); for p in home srv var/www var/spool/cron var/lib/docker/volumes; do if [ -n "$(ls -A "/$p" 2>/dev/null)" ]; then L+=("$p"); fi; done
X=(--exclude=opt/containerd --exclude=root/.cache --exclude="$(echo "$S" | cut -c2-)")
mb=$(cd / && du -scm --exclude=containerd --exclude=.cache "${L[@]}" 2>/dev/null | tail -1 | cut -f1); free=$(r "df -Pm /root | awk 'NR==2{print \$4}'")
[ "$free" -gt $((mb + 3000)) ] || die "на новом сервере мало места: нужно $((mb + 3000)) МБ, свободно $free МБ"
A=/root/staryy-server-$(date +%F-%H%M).tar.gz; echo "  всего $mb МБ, это недолго"
mkfifo "$S/p"; sha256sum < "$S/p" | cut -c1-64 > "$S/sum" & h=$!
set +e; tar -C / --warning=no-file-changed --warning=no-file-ignored -czpf - "${X[@]}" "${L[@]}" | tee "$S/p" | ssh "${O[@]}" "root@$NEW" "umask 077; cat > $A.tmp"; e=("${PIPESTATUS[@]}"); set -e; wait $h
[ "${e[0]}" -le 1 ] && [ "${e[1]}" = 0 ] && [ "${e[2]}" = 0 ] || die "копия не доехала"
[ "$(r "sha256sum < $A.tmp | cut -c1-64")" = "$(cat "$S/sum")" ] || die "копия доехала битой"
r "tar -tzf $A.tmp > /tmp/staryy-list && grep -qx 'opt/monolith/$w/level.dat' /tmp/staryy-list && rm -f /tmp/staryy-list && mv $A.tmp $A" || die "в копии нет мира"
printf '  доехала целой: %s, %s\n' "$A" "$(r "du -h $A | cut -f1")"

say "3 из 3. Стираю и выключаю"
mapfile -t G < <(find /opt /root /home /srv /var/www -mindepth 1 -maxdepth 1 ! -name '.*' ! -name containerd ! -name lost+found 2>/dev/null | sort)
for p in /etc/monolith /var/lib/tailscale; do if [ -e "$p" ]; then G+=("$p"); fi; done
printf '\nНа старом сервере (%s) сотру:\n' "${ME%% *}"
for p in "${G[@]}"; do case "$p" in "$D") t="игра, мир, его копии, моды, пароли игроков";; /opt/monolith-moved) t="указатель";; /etc/monolith) t="ключ связи с ботом";; /var/lib/tailscale) t="старое место в Tailscale";; *) t=;; esac; printf '  %5s  %s  %s\n' "$(du -sh "$p" 2>/dev/null | cut -f1)" "$p" "$t"; done
printf '\n\033[1mВернуть с этой машины будет нельзя.\033[0m Останется только копия на новом сервере.\nИгроки, у которых в игре старый адрес цифрами, сюда больше не попадут.\n\n'
read -rp 'Напиши слово удалить: ' a < /dev/tty || a=
case "$a" in удалить|Удалить|УДАЛИТЬ|"удалить ") ;; *) printf '\nНичего не стёр, всё как было.\n'; exit 0;; esac

trap '' HUP INT TERM; set +e          # отсюда до конца, даже если телефон отключится: полустёртый сервер хуже любого другого
systemctl disable -q --now monolith-moved.service monolith.service monolith-agent.service monolith.socket 2>/dev/null || true
systemctl disable -q --now tailscaled.service 2>/dev/null || true          # только выключить: выход из сети выкинул бы оттуда новый сервер, место у них одно
rm -rf --one-file-system "${G[@]}" /etc/systemd/system/monolith.service.d /etc/systemd/system/monolith-agent.service.d
find /etc/systemd/system -name 'monolith*' -exec rm -rf {} + 2>/dev/null || true
rm -f /usr/local/bin/monolith /root/.bash_history
systemctl daemon-reload || true; userdel minecraft 2>/dev/null || true; sync; fstrim -a 2>/dev/null || true
left=$(ls -d "${G[@]}" 2>/dev/null || true); [ -z "$left" ] || printf '\nНе стёрлось:\n%s\n' "$left"
off=; systemd-run -q --on-active=5s --timer-property=AccuracySec=1s systemctl poweroff || off=1
printf '\n\033[1;32mГОТОВО.\033[0m Старый сервер стёрт и сейчас выключится.\nКопия на новом: %s\n\nОстался один шаг, в панели хостинга Aeza:\nвыключи этому серверу автопродление или удали его,\nиначе за него и дальше будут списывать деньги.\n' "$A"
[ -z "$off" ] || systemctl poweroff
