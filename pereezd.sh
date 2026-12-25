#!/usr/bin/env bash
# Переезд сервера MONOLITH на новый VPS. Запускать на НОВОМ сервере от root:
#     bash pereezd.sh
# Забирает со старого сервера папку с игрой целиком (мир, моды, настройки, пропуск мода, ключи ботов), его службы и связь с Telegram-ботом.
# На старом ничего не удаляет. Не поднялось здесь: старый включается обратно. Оборвалась связь: он включится сам через 40 минут.
# Паролей не спрашивает и не хранит: пароль от старого сервера спрашивает сам ssh.
#
# In English: moves the owner's own Minecraft server to a new machine, keeps the old one intact and brings it back when the new one fails.
set -euo pipefail
export LC_ALL=C.UTF-8 DEBIAN_FRONTEND=noninteractive NEEDRESTART_MODE=a
NAME=play.monolith-arsenal.com          # имя, по которому заходят игроки
PLAYERS=50                              # сколько мест на новом сервере
ST=/var/lib/monolith-pereezd; LOG=$ST/log.txt
STAGE=0; T=; ip=; port=22; dir=; bind=; ts=; gp=25565; me=

say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
r(){ ssh -S "$T/s" -o ControlMaster=no -o BatchMode=yes -p "$port" "root@$ip" "$@"; }       # команда на старом сервере по уже открытой связи
get(){ sed -n "s/^$1=//p" "$T/info" | head -1; }
first4(){ getent ahostsv4 "$1" | awk '!n++{print $1}' || true; }

# ---------- разговор: адрес, пароль, согласие ----------
look(){ tail --pid="$(cat "$ST/pid")" -n +1 -f "$LOG" || true; [ "$(cat "$ST/result" 2>/dev/null || echo 1)" = 0 ] || exit 1; exit 0; }

talk(){
  [ "$(id -u)" = 0 ] || die "нужен root"
  [ -f "$0" ] || die "сначала сохрани файл, потом: bash pereezd.sh"
  if ! command -v apt-get >/dev/null || ! command -v systemctl >/dev/null; then die "нужна Ubuntu 24.04"; fi
  mkdir -p "$ST"; chmod 700 "$ST"
  if [ -s "$ST/pid" ] && grep -s pereezd "/proc/$(cat "$ST/pid")/cmdline" >/dev/null; then echo "Переезд уже идёт, показываю."; look; fi
  if [ -f "$ST/done" ]; then echo "Переезд уже сделан. Второй раз нельзя: старый мир затёр бы новый."; cat "$ST/done"; exit 0; fi
  if systemctl is-active -q monolith 2>/dev/null; then die "здесь уже работает сервер MONOLITH. Если он не нужен: monolith stop, и запусти меня ещё раз"; fi

  say "Переезд MONOLITH на этот сервер"
  local a y mb free
  read -r -p "Адрес СТАРОГО сервера (просто Enter: $NAME): " a; a=${a// /}; a=${a:-$NAME}; a=${a#root@}
  if [[ "$a" =~ ^([^:]+):([0-9]+)$ ]]; then a=${BASH_REMATCH[1]}; port=${BASH_REMATCH[2]}; fi
  [[ "$a" =~ ^[A-Za-z0-9.-]+$ ]] || die "это не похоже на адрес: $a"
  ip=$(first4 "$a"); [ -n "$ip" ] || die "не нашёл адрес $a"
  if ip -4 -o addr 2>/dev/null | grep -F " $ip/" >/dev/null; then die "$a и есть этот новый сервер. Нужен адрес старого"; fi
  if [[ "$ip" =~ ^100\.(6[4-9]|[7-9][0-9]|1[01][0-9]|12[0-7])\. ]]; then die "это адрес Tailscale, а он тоже переезжает. Нужен обычный адрес"; fi

  T=$(mktemp -d /run/pereezd.XXXXXX)
  printf '\nСейчас спросят пароль root от СТАРОГО сервера.\nКогда вводишь, его не видно, это нормально.\n\n'
  ssh -M -S "$T/s" -f -N -p "$port" -o ControlPersist=yes -o ConnectTimeout=20 -o ServerAliveInterval=15 -o ServerAliveCountMax=20 -o StrictHostKeyChecking=accept-new -o UserKnownHostsFile="$T/known" -o LogLevel=ERROR "root@$ip" \
    || { rm -rf "$T"; die "старый сервер не пустил. Проверь адрес и пароль"; }
  trap 'ssh -S "$T/s" -O exit -p "$port" "root@$ip" 2>/dev/null; rm -rf "$T"' EXIT
  r 'bash -s' > "$T/info" <<'R'
u=/etc/systemd/system/monolith.service; a=/etc/systemd/system/monolith-agent.service
[ -f $u ] || { echo bad=service; exit 0; }
d=$(sed -n 's/^WorkingDirectory=//p' $u | head -1); [ -f "$d/server.properties" ] || { echo bad=dir; exit 0; }
echo "dir=$d"; echo "mb=$(du -sm "$d" | cut -f1)"; echo "from=${SSH_CONNECTION%% *}"
echo "agent=$(systemctl is-enabled monolith-agent 2>/dev/null)"; echo "bind=$(sed -n 's/^.*MONOLITH_BIND=\([0-9.]*\).*/\1/p' $a 2>/dev/null | head -1)"
echo "zone=$(timedatectl show -p Timezone --value 2>/dev/null)"
if grep -qs '"_machinekey"' /var/lib/tailscale/tailscaled.state; then echo state=plain; fi
if command -v rsync >/dev/null; then echo rsync=1; fi
R
  case "$(get bad)" in service) die "на том сервере нет службы monolith. Точно тот адрес?";; dir) die "на том сервере нет папки с игрой";; esac
  if r "test -d '$T'"; then die "это один и тот же сервер. Нужен адрес старого"; fi      # своя временная папка видна и там
  dir=$(get dir); [[ "$dir" =~ ^/[A-Za-z0-9._/-]+$ ]] || die "непонятная папка: $dir"
  mb=$(get mb); free=$(df -Pm / | awk 'NR==2{print $4}'); [ "$free" -gt $(( mb + 4000 )) ] || die "мало места: нужно $mb МБ, свободно $free"

  printf '\nСвязь есть. Папка %s, %s МБ.\n' "$dir" "$mb"
  cat <<'M'

Что будет:
 1. Скопирую сервер, пока он работает.
 2. Остановлю старый: игроков выкинет
    на несколько минут.
 3. Докопирую мир и запущу всё здесь.
 4. На старом адресе оставлю указатель:
    кто зайдёт туда, попадёт сюда.
Не заработает здесь: включу старый обратно.
На старом ничего не удаляю.

M
  read -r -p "Напиши да, чтобы начать: " y
  case "$y" in да|Да|ДА|lf|yes|y) ;; *) die "ничего не менял";; esac
  if [ -n "$(ls -A "$dir" 2>/dev/null)" ] && [ ! -f "$ST/began" ]; then a="$dir-было-$(date +%Y-%m-%d_%H-%M)"; mv "$dir" "$a"; echo "Здесь уже была папка $dir, убрал её в $a"; fi

  date > "$ST/began"; rm -f "$ST/result"; : > "$LOG"; cp -- "$0" "$ST/pereezd.sh"
  setsid nohup bash "$ST/pereezd.sh" --work "$T" "$ip" "$port" >> "$LOG" 2>&1 < /dev/null &
  echo $! > "$ST/pid"; trap - EXIT
  printf '\nДальше всё само, телефон можно погасить.\nПосмотреть, как идёт: bash %s\n' "$0"
  look
}

# ---------- работа: идёт сама, даже если телефон отключился ----------
prop(){ sed -n "s/^$1=//p" "$dir/server.properties" | tr -d '\r' | head -1; }
set_prop(){ local f="$dir/server.properties"; if grep "^$1=" "$f" >/dev/null; then sed -i "s|^$1=.*|$1=$2|" "$f"; else echo "$1=$2" >> "$f"; fi; }
copy(){ rsync -a --delete --chown=minecraft:minecraft --exclude=/logs/ --exclude='/link/ask/*' --exclude='/link/answer/*' --exclude='*.part' -e "ssh -S $T/s -o ControlMaster=no -o BatchMode=yes -p $port" "root@$ip:$dir/" "$dir/"; }
agent(){ printf 'header = "Authorization: Bearer %s"\n' "$(cat /etc/monolith/agent.secret)" | curl -fsS --max-time 5 -K - "http://$bind:25580/version" >/dev/null 2>&1; }

inplace(){ [ "$(tailscale ip -4 2>/dev/null | head -1)" = "$bind" ] && tailscale status >/dev/null 2>&1; }

old_on='systemctl disable -q --now monolith-moved 2>/dev/null; [ ! -f /etc/monolith/ts-moved ] || { rm -f /etc/monolith/ts-moved; systemctl enable -q tailscaled; systemctl start tailscaled; }; systemctl enable -q monolith; systemctl start monolith; if [ -f /etc/systemd/system/monolith-agent.service ]; then systemctl enable -q monolith-agent; systemctl start monolith-agent; fi'

back(){
  say "Не получилось. Возвращаю старый сервер"
  systemctl disable -q --now monolith.service monolith.socket monolith-agent.service 2>/dev/null
  if [ "$ts" = moved ]; then systemctl stop tailscaled; rm -f /var/lib/tailscale/tailscaled.state; fi
  if r "$old_on; systemctl stop monolith-return.timer 2>/dev/null; systemctl is-active -q monolith"; then echo "Старый сервер снова работает, игроки могут заходить."
  else echo "Связь со старым сервером пропала. Он включится сам в течение 40 минут."; fi
}
over(){
  local c=$1; trap - EXIT; set +e
  if [ "$c" != 0 ]; then
    case $STAGE in 0) printf '\nНе получилось. Старый сервер я не трогал, он работает.\n';; 1) back;; esac
    printf '\nПришли мне последние строки отсюда:\n  tail -n 60 %s\n' "$LOG"
  fi
  echo "$c" > "$ST/result"; ssh -S "$T/s" -O exit -p "$port" "root@$ip" 2>/dev/null; rm -rf "$T"; exit "$c"
}

work(){
  T=$1; ip=$2; port=$3; trap 'over $?' EXIT
  dir=$(get dir); bind=$(get bind); me=$(get from); me=${me#::ffff:}; local apt="apt-get -qq -o DPkg::Lock::Timeout=600 -o Acquire::Retries=3" i p w a b m f total cur since

  say "1 из 5. Ставлю Java и остальное"
  $apt update
  $apt install -y openjdk-21-jre-headless rsync python3 curl ca-certificates >/dev/null
  java -version 2>&1 | grep -E 'version "2[1-9]' >/dev/null || { echo "Нужна Java 21, а здесь:"; java -version 2>&1; exit 1; }
  if [ "$(get agent)" = enabled ] && [ -n "$bind" ]; then       # бот ходит к серверу по Tailscale: переносим вместе с сервером и его место в этой сети
    command -v tailscaled >/dev/null || curl -fsSL --retry 5 https://tailscale.com/install.sh | sh >/dev/null 2>&1 || true
    if ! command -v tailscaled >/dev/null; then ts=no
    elif [ "$(tailscale status --json 2>/dev/null | python3 -c 'import json,sys; print(json.load(sys.stdin)["BackendState"])' 2>/dev/null)" = Running ]; then ts=own      # уже сам вошёл в сеть, его место не трогаем
    elif [ "$(get state)" = plain ]; then ts=can
    else ts=no; fi
  fi
  id minecraft >/dev/null 2>&1 || useradd --system --home-dir "$dir" --shell /usr/sbin/nologin minecraft
  [ -n "$(get rsync)" ] || r "DEBIAN_FRONTEND=noninteractive apt-get -qq update && DEBIAN_FRONTEND=noninteractive apt-get -qq install -y rsync >/dev/null"

  say "2 из 5. Копирую сервер, он пока работает"
  mkdir -p "$dir"; copy & p=$!
  i=0; while kill -0 $p 2>/dev/null; do sleep 1; i=$((i + 1)); [ $((i % 15)) != 0 ] || echo "  скопировано $(du -sm "$dir" | cut -f1) из $(get mb) МБ"; done
  w=0; wait $p || w=$?; [ $w = 0 ] || [ $w = 24 ] || { echo "Копия оборвалась (rsync $w)"; exit 1; }      # 24: файл исчез на ходу, сервер ещё живёт
  # службы, пульт и секрет агента
  r 'cd / && ls -d etc/systemd/system/monolith.service etc/systemd/system/monolith.service.d etc/systemd/system/monolith.socket etc/systemd/system/monolith-agent.service etc/monolith usr/local/bin/monolith 2>/dev/null | tar -cf - -T -' | tar -C / -xf -
  mkdir -p /etc/systemd/system/monolith.service.d; printf '[Service]\nEnvironment=LC_ALL=C.UTF-8 LANG=C.UTF-8\n' > /etc/systemd/system/monolith.service.d/pereezd.conf
  [ -z "$(get zone)" ] || timedatectl set-timezone "$(get zone)" 2>/dev/null || true
  gp=$(prop server-port); gp=${gp:-25565}

  # виден ли новый сервер снаружи: проверяем до того, как трогать старый
  if ss -ltnH "sport = :$gp" 2>/dev/null | grep . >/dev/null; then echo "Порт $gp здесь уже чем-то занят:"; ss -ltnp "sport = :$gp"; exit 1; fi
  if command -v ufw >/dev/null && ufw status | grep '^Status: active' >/dev/null; then ufw allow "$gp/tcp" >/dev/null; fi
  # стучимся со старого сервера так, как это делает игра: защита хостинга пропускает к порту только похожее на Minecraft
  if r "command -v python3 >/dev/null"; then
    python3 -I "$T/knock.py" serve "$gp" & p=$!
    sleep 2; a=$(r "python3 -I - knock $me $gp" < "$T/knock.py" 2>/dev/null) || true; kill $p 2>/dev/null || true; wait $p 2>/dev/null || true
    [ "$a" = ok ] || { echo "Снаружи не достучаться до $me, порт $gp. Посмотри в панели хостинга, не закрыт ли порт и какой профиль стоит во вкладке DDoS, и запусти меня ещё раз."; exit 1; }
    echo "  снаружи сервер виден"
  fi

  say "3 из 5. Останавливаю старый и докопирую мир"
  r "systemctl stop monolith-return.timer 2>/dev/null; systemctl reset-failed monolith-return.service 2>/dev/null; systemd-run -q --unit=monolith-return --on-active=40min /bin/bash -c '$old_on'"      # подстраховка: пропадёт связь, старый включится сам
  STAGE=1
  r "monolith cmd say Сервер переезжает. Вернёмся через несколько минут, адрес тот же" >/dev/null 2>&1 || true; sleep 8
  r "systemctl stop monolith-agent 2>/dev/null; systemctl stop monolith.service monolith.socket; ! systemctl is-active -q monolith" || { echo "Старый сервер не остановился"; exit 1; }
  copy
  w=$(prop level-name); w=${w:-world}
  a=$(r "sha256sum < '$dir/$w/level.dat'") || true; b=$(sha256sum < "$dir/$w/level.dat") || true; if [ -z "$a" ] || [ "$a" != "$b" ]; then echo "Мир скопировался не целиком"; exit 1; fi

  set_prop max-players "$PLAYERS"; set_prop accepts-transfers true; set_prop server-ip ""
  total=$(awk '/MemTotal/{print int($2/1024)}' /proc/meminfo); if [ "$total" -ge 20000 ]; then m=12288; elif [ "$total" -ge 14000 ]; then m=10240; else m=$(( total * 70 / 100 )); fi
  f=$dir/monolith.env; touch "$f"; if grep '^MEMORY_MB=' "$f" >/dev/null; then sed -i "s/^MEMORY_MB=.*/MEMORY_MB=$m/" "$f"; else echo "MEMORY_MB=$m" >> "$f"; fi
  chown minecraft:minecraft "$dir/server.properties" "$f"; [ ! -f "$dir/agent.py" ] || chown root:root "$dir/agent.py"

  if [ "$ts" = can ]; then
    r "touch /etc/monolith/ts-moved; systemctl stop tailscaled"; systemctl stop tailscaled; ts=moved
    (umask 077; r "cat /var/lib/tailscale/tailscaled.state" > /var/lib/tailscale/tailscaled.state)
    systemctl enable -q tailscaled; systemctl start tailscaled
    for i in $(seq 1 45); do if inplace; then break; fi; sleep 2; done
    if inplace; then
      echo "  место в Tailscale переехало"; sleep 2
      [ -n "$(first4 api.telegram.org)" ] || tailscale set --accept-dns=false || true      # имена сайтов должны находиться и после переезда: без них замолчат боты
    else echo "  связь с ботом сама не переехала, это поправим потом"; systemctl stop tailscaled; rm -f /var/lib/tailscale/tailscaled.state; systemctl start tailscaled; r "rm -f /etc/monolith/ts-moved; systemctl start tailscaled"; ts=no; fi
  fi

  say "4 из 5. Запускаю здесь"
  systemctl daemon-reload; systemctl enable -q monolith.service; since=$(date '+%Y-%m-%d %H:%M:%S'); systemctl start monolith.service
  b=
  for i in $(seq 1 180); do
    if journalctl -u monolith --since "$since" -o cat 2>/dev/null | grep -F 'Done (' >/dev/null; then b=1; break; fi
    if [ "$(systemctl show -p NRestarts --value monolith)" -ge 2 ] || systemctl is-failed -q monolith; then break; fi
    [ $((i % 6)) != 0 ] || echo "  запускается, прошло $((i * 5)) с"; sleep 5
  done
  a=$([ -z "$b" ] || python3 -I "$T/ask.py" "$gp") || true
  if [ -z "$a" ]; then echo "Сервер здесь не запустился. Последнее, что он написал:"; journalctl -u monolith --since "$since" -o cat 2>/dev/null | tail -n 40; exit 1; fi

  b="не был подключён"
  if [ "$(get agent)" = enabled ]; then
    b="не переехал, соедини заново: tailscale up, потом monolith telegram"
    if [ "$ts" = moved ]; then
      systemctl enable -q monolith-agent; systemctl start monolith-agent; b="подключён, но пока молчит. Проверь в боте /server"
      for i in $(seq 1 60); do if agent && [ "$(stat -c %Y "$dir/link/alive" 2>/dev/null || echo 0)" -ge "$(date -d "$since" +%s)" ]; then b="на связи"; break; fi; sleep 2; done
    elif [ "$ts" = own ]; then systemctl disable -q monolith-agent 2>/dev/null || true; b="соедини заново: monolith telegram, и код введи на VPS с сайтом"; fi
  fi

  say "5 из 5. Ставлю указатель на старом адресе"
  STAGE=2; date > "$ST/moved"
  w=; for i in 1 2 3; do
    if r "systemctl stop monolith-return.timer; systemctl disable -q monolith.service monolith-agent.service 2>/dev/null; [ ! -f /etc/monolith/ts-moved ] || systemctl disable -q tailscaled; mkdir -p /opt/monolith-moved && cat > /opt/monolith-moved/sign.py" < "$T/sign.py"; then w=1; break; fi; sleep 10
  done
  if [ -n "$w" ]; then
    r "printf '%s\n' '[Unit]' 'Description=MONOLITH moved: shows players the way to the new address' 'After=network-online.target' '[Service]' 'DynamicUser=yes' 'ExecStart=/usr/bin/python3 -I /opt/monolith-moved/sign.py $me $gp $gp' 'Restart=always' 'RestartSec=5' 'NoNewPrivileges=true' 'PrivateTmp=true' 'ProtectSystem=strict' 'ProtectHome=true' 'MemoryMax=100M' '[Install]' 'WantedBy=multi-user.target' > /etc/systemd/system/monolith-moved.service; systemctl daemon-reload; systemctl enable -q monolith-moved; systemctl restart monolith-moved; sleep 2; systemctl is-active -q monolith-moved" || echo "  указатель не встал, это не страшно"
  fi

  cur=$(first4 "$NAME")
  {
    printf '\n\033[1;32mГОТОВО.\033[0m Сервер работает здесь: %s\n' "$me$([ "$gp" = 25565 ] || echo ":$gp")"
    printf '  %s\n  памяти для игры: %s ГБ\n  Telegram-бот: %s\n' "$a" "$((m / 1024))" "$b"
    if [ "$cur" = "$me" ]; then printf '\nИмя %s уже ведёт сюда.\n' "$NAME"
    else printf '\nОстался один шаг, в Cloudflare:\n  monolith-arsenal.com, DNS, запись play\n  вместо %s впиши %s\n  облако должно остаться серым\n' "${cur:-старого адреса}" "$me"; fi
    if [ -n "$w" ]; then printf '\nСтарый сервер выключен, на нём ничего не удалено.\nПодержи его неделю: он ведёт сюда тех,\nу кого в игре старый адрес.\n'
    else printf '\nВНИМАНИЕ: не смог выключить старый сервер, пропала связь.\nЗайди на него и выполни:\n  systemctl stop monolith-return.timer\n  systemctl disable --now monolith monolith-agent\n'; fi
  } | tee "$ST/done"
}

# ---------- маленькие помощники ----------
helpers(){
  cat > "$T/knock.py" <<'P'
"""Проба порта до переезда. serve ПОРТ: отвечает на вопрос списка серверов, как Minecraft. knock АДРЕС ПОРТ: задаёт этот вопрос и печатает ok."""
import json, socket, struct, sys, time
def var(n):
    o = b""
    while True:
        b = n & 127; n >>= 7; o += bytes([b | (128 if n else 0)])
        if not n: return o
def rvar(f):
    n = 0
    for i in range(5):
        b = f.read(1)[0]; n |= (b & 127) << 7 * i
        if b < 128: return n
    raise ValueError
def packet(i, body=b""): b = var(i) + body; return var(len(b)) + b
if sys.argv[1] == "serve":
    d = json.dumps({"version": {"name": "1.21.11", "protocol": 774}, "players": {"max": 1, "online": 0}, "description": {"text": "MONOLITH"}}).encode(); end = time.time() + 90
    with socket.create_server(("", int(sys.argv[2]))) as s:
        while time.time() < end:
            s.settimeout(max(1, end - time.time()))
            try:
                c, _ = s.accept()
                with c, c.makefile("rb") as f: c.settimeout(8); f.read(rvar(f)); f.read(rvar(f)); c.sendall(packet(0, var(len(d)) + d)); f.read(rvar(f)); c.sendall(packet(1, b"12345678"))
            except (OSError, IndexError, ValueError): pass
else:
    host, port = sys.argv[2], int(sys.argv[3]); h = host.encode()
    for i in range(6):
        try:
            with socket.create_connection((host, port), 6) as s, s.makefile("rb") as f:
                s.settimeout(6); s.sendall(packet(0, var(774) + var(len(h)) + h + struct.pack(">H", port) + var(1)) + packet(0)); rvar(f); rvar(f)
                if json.loads(f.read(rvar(f)))["description"]["text"] == "MONOLITH": s.sendall(packet(1, b"12345678")); print("ok"); break
        except (OSError, IndexError, ValueError, KeyError, TypeError): time.sleep(3)
P
  cat > "$T/ask.py" <<'P'
"""Спрашивает сервер так же, как список серверов в игре."""
import json, socket, struct, sys, time
def var(n):
    o = b""
    while True:
        b = n & 127; n >>= 7; o += bytes([b | (128 if n else 0)])
        if not n: return o
def rvar(f):
    n = 0
    for i in range(5):
        b = f.read(1)[0]; n |= (b & 127) << 7 * i
        if b < 128: return n
    raise ValueError
port = int(sys.argv[1])
for i in range(20):
    try:
        with socket.create_connection(("127.0.0.1", port), 5) as s, s.makefile("rb") as f:
            h = b"\0" + var(774) + b"\x09localhost" + struct.pack(">H", port) + b"\1"; s.sendall(var(len(h)) + h + b"\1\0")
            rvar(f); rvar(f); j = json.loads(f.read(rvar(f)))
        print("Minecraft %s, игроков %d из %d" % (j["version"]["name"], j["players"]["online"], j["players"]["max"])); break
    except (OSError, ValueError, KeyError, IndexError): time.sleep(3)
P
  cat > "$T/sign.py" <<'P'
"""Указатель на старом адресе MONOLITH. В списке серверов показывает новый сервер, а кто заходит, того игра сама переводит туда (пакет Transfer).
sign.py НОВЫЙ_АДРЕС НОВЫЙ_ПОРТ СВОЙ_ПОРТ"""
import io, json, socket, socketserver, struct, sys, threading, time
HOST, PORT, HERE = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]); PROTO = 774        # Minecraft 1.21.11
ROOM = threading.BoundedSemaphore(200); LOCK = threading.Lock(); SEEN = [0.0, None]
MOVED = "Сервер переехал. Новый адрес: %s" % (HOST if PORT == 25565 else "%s:%d" % (HOST, PORT))
def var(n):
    o = b""
    while True:
        b = n & 127; n >>= 7; o += bytes([b | (128 if n else 0)])
        if not n: return o
def rvar(f):
    n = 0
    for i in range(5):
        c = f.read(1)
        if not c: raise EOFError
        n |= (c[0] & 127) << 7 * i
        if c[0] < 128: return n
    raise ValueError
def text(s): b = s.encode(); return var(len(b)) + b
def packet(i, body=b""): b = var(i) + body; return var(len(b)) + b
def read(f, most):
    n = rvar(f)
    if not 0 < n <= most: raise ValueError
    b = f.read(n)
    if len(b) < n: raise EOFError
    return io.BytesIO(b)
def there():
    """Что сейчас отвечает новый сервер. Помним пять секунд, чтобы не дёргать его на каждый вопрос."""
    with LOCK:
        if time.time() - SEEN[0] > 5:
            try:
                with socket.create_connection((HOST, PORT), 4) as s, s.makefile("rb") as f:
                    s.settimeout(4); s.sendall(packet(0, var(PROTO) + text(HOST) + struct.pack(">H", PORT) + var(1)) + packet(0)); b = read(f, 1 << 20); rvar(b); SEEN[1] = json.loads(b.read(rvar(b)))
            except (OSError, ValueError, EOFError): SEEN[1] = None
            SEEN[0] = time.time()
        return SEEN[1] or {"version": {"name": "1.21.11", "protocol": PROTO}, "players": {"max": 0, "online": 0}, "description": {"text": MOVED, "color": "gold"}}
class Guest(socketserver.StreamRequestHandler):
    timeout = 20
    def handle(self):
        if not ROOM.acquire(blocking=False): return
        try: self.talk()
        except (OSError, ValueError, EOFError, struct.error): pass
        finally: ROOM.release()
    def talk(self):
        b = read(self.rfile, 2048)
        if rvar(b): return
        proto = rvar(b); b.read(rvar(b)); b.read(2); want = rvar(b)
        if want == 1:
            read(self.rfile, 64); self.wfile.write(packet(0, text(json.dumps(there(), ensure_ascii=False)))); b = read(self.rfile, 64)
            if rvar(b) == 1: self.wfile.write(packet(1, b.read(8)))
        elif want in (2, 3):
            b = read(self.rfile, 2048)
            if rvar(b): return
            name = b.read(rvar(b)); uuid = b.read(16)
            if proto != PROTO or len(uuid) != 16 or not 0 < len(name) <= 16: self.wfile.write(packet(0, text(json.dumps({"text": MOVED, "color": "gold"}, ensure_ascii=False)))); return
            self.wfile.write(packet(2, uuid + var(len(name)) + name + var(0)))              # «вход принят»: игра переходит к настройке и отвечает 3
            if rvar(read(self.rfile, 2048)) != 3: return
            self.wfile.write(packet(11, text(HOST) + var(PORT))); print(name.decode("ascii", "replace"), "->", HOST, flush=True)
            while self.rfile.read(4096): pass                                              # пусть договорит и уйдёт сама
class Door(socketserver.ThreadingTCPServer): allow_reuse_address = True; daemon_threads = True; request_queue_size = 64
with Door(("", HERE), Guest) as d: d.serve_forever()
P
}

case "${1:-}" in
  --work) T=$2; helpers; work "$2" "$3" "$4";;
  "") talk;;
  *) die "запускай без ничего: bash pereezd.sh";;
esac
