#!/bin/bash
# Репетиция переезда на настоящих Ubuntu 24.04 с systemd: старый сервер, новый сервер, VPS с сайтом и своя сеть Tailscale (headscale).
# run.sh ПАПКА_С_СЕРВЕРОМ МОД.jar          всё идёт в контейнерах, настоящих серверов владельца репетиция не касается
set -euo pipefail
PACK=$1; JAR=${2:-}; QUICK=${QUICK:-}; HERE=$(dirname "$(readlink -f "$0")"); N=mv; mkdir -p ev
ok(){ echo "MOVETEST ok   $*" | tee -a ev/result.txt; }; bad(){ echo "MOVETEST FAIL $*" | tee -a ev/result.txt; exit 1; }
on(){ docker exec -i "$1" bash -c "$2"; }; addr(){ docker inspect -f "{{(index .NetworkSettings.Networks \"$N\").IPAddress}}" "$1"; }
until_ok(){ local n=$1; shift; for _ in $(seq 1 "$n"); do if "$@" >/dev/null 2>&1; then return 0; fi; sleep 3; done; return 1; }
trap 'r=$?; for c in old new; do docker exec $c journalctl -u monolith -o cat --no-pager > ev/$c-server.log 2>&1 || true; docker exec $c journalctl -u monolith-agent -u tailscaled -u monolith-moved -u monolith-return -o short --no-pager > ev/$c-other.log 2>&1 || true; done; docker exec new cat /var/lib/monolith-pereezd/log.txt > ev/move.log 2>&1 || true; exit $r' EXIT

echo "== three machines and a network of their own"
docker build -q -t vps - <<'D'
FROM ubuntu:24.04
RUN apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq --no-install-recommends systemd systemd-sysv dbus openssh-server iproute2 ca-certificates curl >/dev/null && sed -i 's/^#\?PermitRootLogin.*/PermitRootLogin yes/; s/^#\?PasswordAuthentication.*/PasswordAuthentication yes/' /etc/ssh/sshd_config && systemctl enable ssh >/dev/null 2>&1 && rm -f /etc/machine-id /usr/sbin/policy-rc.d
CMD ["/sbin/init"]
D
docker network create $N >/dev/null
mkdir -p hs && cat > hs/config.yaml <<'Y'
server_url: http://headscale:8080
listen_addr: 0.0.0.0:8080
metrics_listen_addr: 127.0.0.1:9090
grpc_listen_addr: 127.0.0.1:50443
grpc_allow_insecure: false
noise: { private_key_path: /var/lib/headscale/noise_private.key }
prefixes: { v4: 100.64.0.0/10, v6: "fd7a:115c:a1e0::/48", allocation: sequential }
derp: { server: { enabled: false }, urls: [ "https://controlplane.tailscale.com/derpmap/default" ], paths: [], auto_update_enabled: false, update_frequency: 24h }
disable_check_updates: true
ephemeral_node_inactivity_timeout: 30m
database: { type: sqlite, sqlite: { path: /var/lib/headscale/db.sqlite } }
log: { level: info, format: text }
dns: { magic_dns: false, override_local_dns: false, base_domain: tail.test, nameservers: { global: [], split: {} }, search_domains: [], extra_records: [] }
policy: { mode: file, path: "" }
unix_socket: /var/run/headscale/headscale.sock
unix_socket_permission: "0770"
Y
docker run -d --name headscale --hostname headscale --network $N --tmpfs /var/run/headscale --tmpfs /var/lib/headscale -v "$PWD/hs:/etc/headscale" headscale/headscale:0.26.1 serve >/dev/null
vps(){ docker run -d --name "$1" --hostname "$1" --network $N --privileged --cgroupns=private --tmpfs /run --tmpfs /run/lock --tmpfs /tmp "${@:3}" vps >/dev/null; until_ok 20 docker exec "$1" systemctl is-active ssh || bad "$1 did not start"; echo "root:$2" | docker exec -i "$1" chpasswd; }
vps old oldpass; vps site sitepass
vps new newpass --add-host "play.monolith-arsenal.com:$(addr old)"          # Enter вместо адреса ведёт на старый сервер репетиции, а не на настоящий
OLD=$(addr old); NEW=$(addr new); echo "old $OLD, new $NEW"
until_ok 20 docker exec headscale headscale users list || { docker logs headscale; bad "headscale"; }
docker exec headscale headscale users create monolith; K=$(docker exec headscale headscale preauthkeys create --user 1 --reusable --expiration 24h | tail -1); [ -n "$K" ] || bad "no key"
for c in old site; do on $c "curl -fsSL https://tailscale.com/install.sh | sh >/dev/null 2>&1; systemctl enable -q --now tailscaled; sleep 3; tailscale up --login-server http://headscale:8080 --auth-key $K --hostname $c --accept-dns=false --timeout 60s"; done
TS=$(on old "tailscale ip -4"); echo "old in the private network: $TS"

echo "== the old server, installed the way its owner did it"
docker cp -q "$PACK" old:/root/ms; [ -z "$JAR" ] || docker cp -q "$JAR" old:/root/ms/mods/
on old "DEBIAN_FRONTEND=noninteractive apt-get install -y -qq python3 >/dev/null 2>&1; mkdir -p /opt/monolith && printf 'MEMORY_MB=3500\nKEEP=7\nEVERY_HOURS=6\n' > /opt/monolith/monolith.env && bash /root/ms/install.sh --accept-eula --online-mode false" > ev/install.log 2>&1 || { tail -30 ev/install.log; bad "install"; }
started(){ on "$1" "journalctl -u monolith -o cat --no-pager | grep -c 'Done ('" | grep -qx "$2"; }
until_ok 200 started old 1 || bad "the old server did not start"
on old "monolith cmd scoreboard objectives add moved dummy; monolith cmd scoreboard players set mark moved 4242; monolith cmd whitelist add OldFriend; monolith cmd forceload add 0 0; monolith cmd setblock 0 200 0 minecraft:diamond_block; mkdir -p /opt/monolith/config/monolith; echo secret-of-the-owner > /opt/monolith/config/monolith/marker.key; chown -R minecraft:minecraft /opt/monolith/config/monolith; chmod 600 /opt/monolith/config/monolith/marker.key" >/dev/null
on old "ls /opt/monolith /opt/monolith/mods; grep -c . /opt/monolith/whitelist.json"
CODE=$(on old "monolith telegram" | tail -1 | base64 -d); URL=http://${CODE%:*}; SECRET=${CODE##*:}
cat > bot.sh <<B
while true; do curl -s -m 30 -o /dev/null -H "Authorization: Bearer $SECRET" "$URL/events?after=0&boot=x"; sleep 2; done
B
docker cp -q bot.sh site:/root/bot.sh; docker exec -d site bash /root/bot.sh
bot(){ on site "curl -fsS -m 10 -H 'Authorization: Bearer $SECRET' $URL/$1"; }
until_ok 30 bot status || bad "the bot does not reach the old server"; bot status | head -c 400; echo; ok "the old server runs, the bot talks to it at $URL"

LINE="apt-get update -qq && apt-get install -y -qq curl >/dev/null; curl -fsSLo pereezd.sh $RAW/pereezd.sh && bash pereezd.sh"
if [ -z "$QUICK" ]; then
echo; echo "== first try: on the new machine the game cannot start, the old one must come back"
on new "mkdir -p /etc/systemd/system/monolith.service.d; printf '[Service]\nExecStart=\nExecStart=/bin/false\n' > /etc/systemd/system/monolith.service.d/zz-broken.conf"
python3 "$HERE/phone.py" "$NEW" newpass "$LINE" oldpass fail | tee ev/phone1.txt; grep -q "MOVETEST ok" ev/phone1.txt || bad "phone 1"
until_ok 200 started old 2 || bad "the old server did not come back"
[ "$(on old 'systemctl is-active monolith; systemctl is-enabled monolith; systemctl is-active monolith-agent; systemctl is-active tailscaled' | xargs)" = "active enabled active active" ] || bad "services of the old one after the return"
[ "$(on new 'systemctl is-active monolith; systemctl is-enabled monolith; ls /var/lib/tailscale/tailscaled.state 2>/dev/null | wc -l' | xargs)" = "inactive disabled 0" ] || bad "the new one is not quiet after the return"
on old "systemctl list-timers --all --no-pager" | grep monolith-return && bad "the timer of the return is still there"
until_ok 40 bot status || bad "the bot lost the old server after the return"; ok "a failed move: the old server is back, the bot too, no timer left"
fi

echo; echo "== second try, for real; the phone goes dark in the middle"
[ -n "$QUICK" ] || on new "rm /etc/systemd/system/monolith.service.d/zz-broken.conf; systemctl daemon-reload"
python3 "$HERE/phone.py" "$NEW" newpass "$([ -z "$QUICK" ] && echo "bash pereezd.sh" || echo "$LINE")" oldpass drop | tee ev/phone2.txt; grep -q "MOVETEST ok" ev/phone2.txt || bad "phone 2"
sleep 5; python3 "$HERE/phone.py" "$NEW" newpass "bash pereezd.sh" oldpass done | tee ev/phone3.txt; grep -q "MOVETEST ok" ev/phone3.txt || bad "phone 3"

echo; echo "== is everything there"
on new "monolith cmd scoreboard players get mark moved" | tee ev/mark.txt; grep -q 4242 ev/mark.txt && ok "the world came along" || bad "the world"
on new "monolith cmd execute if block 0 200 0 minecraft:diamond_block run say the block is here" | grep -q "the block is here" && ok "the block is where it was" || bad "the block"
on new "grep -qi OldFriend /opt/monolith/whitelist.json" && ok "the whitelist came along" || bad "whitelist"
[ "$(on new "stat -c '%U %a' /opt/monolith/config/monolith/marker.key; cat /opt/monolith/config/monolith/marker.key" | xargs)" = "minecraft 600 secret-of-the-owner" ] && ok "the key files came along and are closed" || bad "key file"
on new 'tr "\0" " " < /proc/$(systemctl show -p MainPID --value monolith)/cmdline; echo' | tee ev/java.txt; T=$(on new "awk '/MemTotal/{print int(\$2/1024)}' /proc/meminfo"); echo "memory of the machine: $T"; grep -q -- "-Xmx$([ "$T" -ge 20000 ] && echo 12288 || { [ "$T" -ge 14000 ] && echo 10240 || echo $((T * 70 / 100)); })M" ev/java.txt && ok "memory for the game" || bad "memory"
[ "$(on new "ls /opt/monolith/mods | sort | xargs")" = "$(on old "ls /opt/monolith/mods | sort | xargs")" ] && ok "the mods are the same" || bad "mods"
[ "$(on new "tailscale ip -4")" = "$TS" ] && until_ok 40 bot status && ok "the bot talks to the new server at the old private address" || bad "bot after the move"
bot status | head -c 400; echo; [ "$(bot whitelist | grep -ci OldFriend)" = 1 ] || bad "the bot does not see the whitelist"
[ "$(on old 'systemctl is-active monolith monolith-agent tailscaled monolith-moved; systemctl is-enabled monolith monolith-agent tailscaled monolith-moved' | xargs)" = "inactive inactive inactive active disabled disabled disabled enabled" ] && ok "the old one is off and stays off" || { on old 'systemctl is-active monolith monolith-agent tailscaled monolith-moved; systemctl is-enabled monolith monolith-agent tailscaled monolith-moved'; bad "the old one"; }
on old "systemctl list-timers --all --no-pager" | grep monolith-return && bad "the timer of the return is still there"
on old "test -f /opt/monolith/world/level.dat && ls /opt/monolith/mods | wc -l" && ok "nothing was deleted on the old one"
python3 "$HERE/guest.py" "$OLD" 25565 "$NEW:25565" | tee -a ev/result.txt | grep -q "MOVETEST ok" || bad "the signpost"
python3 "$HERE/phone.py" "$NEW" newpass "bash pereezd.sh" oldpass again | tee ev/phone4.txt; grep -q "MOVETEST ok" ev/phone4.txt || bad "phone 4"

if [ -z "$QUICK" ]; then
echo; echo "== the address for new packs, on the machine with the site"
for u in monolith-api monolith-bot; do printf '[Service]\nExecStart=/bin/sh -c "echo addr=$MC_ADDRESS; sleep infinity"\n' | docker exec -i site tee /etc/systemd/system/$u.service >/dev/null; done; on site "systemctl daemon-reload; systemctl start monolith-api monolith-bot"
docker cp -q "$HERE/../../adres.sh" site:/root/adres.sh; on site "bash /root/adres.sh; sleep 1; journalctl -u monolith-api -u monolith-bot -o cat --no-pager | grep addr=" | tee ev/site.txt; [ "$(grep -c 'addr=play.monolith-arsenal.com' ev/site.txt)" = 2 ] && ok "the site and the bot hand out the name instead of the number" || bad "site address"

echo; echo "== a real game goes to the old address"
if [ -d mod ]; then
  (cd mod && PLAY_AT="$OLD:25565" xvfb-run -a -s "-screen 0 1280x720x24" timeout 1500 gradle playThere > ../ev/game.log 2>&1 || true) & P=$!
  joined(){ on new "journalctl -u monolith -o cat --no-pager | grep -E 'joined the game|зашёл|logged in with entity id'"; }
  if until_ok 420 joined; then joined | tee -a ev/result.txt; on old "journalctl -u monolith-moved -o cat --no-pager | tail -3" | tee -a ev/result.txt; sleep 8; ok "a real game that knocked at the old address plays on the new server"; else tail -60 ev/game.log; bad "the real game did not arrive"; fi
  pkill -f KnotClient || true; kill $P 2>/dev/null || true; wait $P 2>/dev/null || true
fi
fi

echo; echo "== farewell to the old server"
bye(){ python3 "$HERE/bye.py" "$@" 2>&1 | tee "ev/bye-$NR.txt"; }; NR=0; whole(){ on old "test -f /opt/monolith/world/level.dat && test -f /etc/systemd/system/monolith-moved.service && systemctl is-active -q monolith-moved"; }
for c in new site; do docker cp -q "$HERE/../../ubrat.sh" $c:/root/ubrat.sh; on $c "bash /root/ubrat.sh; echo code \$?" | tee ev/bye-$c.txt; grep -q "это не старый сервер" ev/bye-$c.txt && grep -q "code 1" ev/bye-$c.txt || bad "it did not stop on $c"; done
[ "$(on new 'systemctl is-active monolith')" = active ] && ok "on the wrong machine the farewell does nothing"
docker cp -q "$HERE/../../ubrat.sh" old:/root/ubrat.sh; on old "mkdir -p /root/notes /home/somebody; echo keep-me-4242 > /root/notes/n.txt; echo hidden-4242 > /root/.secret-note"
docker exec -d old python3 -m http.server 8081; sleep 2; NR=1; bye "$OLD" oldpass newpass нет "оставил всё как есть" || bad "bye 1"; grep -q "порт 8081/tcp, программа python3" ev/bye-1.txt || bad "it did not name the program"; whole && ok "a program that is not ours: it is named, and without a yes nothing happens" || bad "deleted beside a stranger's program"
on old "pkill -f 'http.server 8081'"; NR=2; bye "$OLD" oldpass wrongpass удалить "не вошёл на новый сервер" || bad "bye 2"; whole && ok "a wrong password: nothing deleted" || bad "a wrong password"
on new "systemctl stop monolith"; NR=3; bye "$OLD" oldpass newpass удалить "игра сейчас не работает" || bad "bye 3"; whole && ok "the new one does not play: nothing deleted" || bad "the new one does not play"; n=$(on new "journalctl -u monolith -o cat --no-pager | grep -c 'Done ('"); on new "systemctl start monolith"; until_ok 200 started new $((n + 1)) || bad "the new one did not start again"
NR=4; bye "$OLD" oldpass newpass да "Ничего не стёр" || bad "bye 4"; whole && ok "another word than the one asked for: nothing deleted" || bad "another word"
docker commit old twin >/dev/null; docker run -d --name old2 --hostname old2 --network $N --privileged --cgroupns=private --tmpfs /run --tmpfs /run/lock --tmpfs /tmp twin >/dev/null; until_ok 20 docker exec old2 systemctl is-active monolith-moved || bad "the twin did not start"
gone(){ for _ in $(seq 1 30); do [ "$(docker inspect -f '{{.State.Running}}' $1)" = false ] && break; sleep 2; done; [ "$(docker inspect -f '{{.State.Running}}' $1)" = false ] || return 1
  for p in /opt/monolith /etc/monolith /opt/monolith-moved /var/lib/tailscale /root/ms /root/notes /home/somebody /etc/systemd/system/monolith.service /etc/systemd/system/monolith-moved.service; do ! docker cp -q $1:$p /tmp/gone 2>/dev/null || { echo "still there: $p"; return 1; }; done; }
NR=drop; bye "$(addr old2)" oldpass newpass удалить DROP || bad "bye drop"; gone old2 && ok "the phone went dark right after the word: all is erased all the same and the machine is off" || { docker exec old2 journalctl -b --no-pager -o short | tail -30; bad "the twin"; }
docker exec -d old python3 -m http.server 8082; sleep 2; NR=5; bye "$OLD" oldpass newpass удалить "ГОТОВО" || bad "bye 5"; gone old && ok "the old machine is off, nothing of ours is left on it" || { docker exec old journalctl -b --no-pager -o short | tail -30; bad "the old machine"; }
AR=$(on new "ls /root/staryy-server-*.tar.gz | tail -1"); on new "stat -c '%a %U' $AR; mkdir -p /tmp/x; tar -C /tmp/x -xzf $AR; cat /tmp/x/root/notes/n.txt /tmp/x/root/.secret-note /tmp/x/opt/monolith/config/monolith/marker.key; test -s /tmp/x/opt/monolith/world/level.dat && echo world; test -s /tmp/x/etc/monolith/agent.secret && echo agent; rm -rf /tmp/x" | tee ev/archive.txt | xargs; [ "$(xargs < ev/archive.txt)" = "600 root keep-me-4242 hidden-4242 secret-of-the-owner world agent" ] && ok "the last copy is on the new server, whole and closed" || bad "the last copy"
on new "monolith cmd scoreboard players get mark moved" | grep -q 4242 && until_ok 40 bot status && [ "$(on new 'tailscale ip -4')" = "$TS" ] && ok "the new server plays on, the bot still talks to it" || bad "the new one after the farewell"
echo "MOVETEST ALL DONE" | tee -a ev/result.txt
