#!/bin/bash
# The mod 7.1.0 goes onto a server with the owner's own set of mods and a world made by the old one; then a real game with the pack from that server joins.
set -uo pipefail; mkdir -p ev; NEWJAR=monolith-aviation-pilot-7.1.0.jar
ok(){ echo "SETTEST ok   $*" | tee -a ev/result.txt; }; bad(){ echo "SETTEST FAIL $*" | tee -a ev/result.txt; FAILED=1; }; FAILED=
until_ok(){ local n=$1; shift; for _ in $(seq 1 "$n"); do if "$@" >/dev/null 2>&1; then return 0; fi; sleep 3; done; return 1; }
j(){ sudo journalctl -u monolith -o cat --no-pager --since "$1"; }
keep(){ sudo journalctl -u monolith -o short --no-pager > ev/server.log 2>&1; sudo cat /root/mod-oshibka.txt > ev/mod-oshibka.txt 2>/dev/null; sudo cp -r /opt/monolith/crash-reports ev/ 2>/dev/null; sudo chown -R "$USER" ev; }
trap keep EXIT
echo "== the server as it is now"
sudo mkdir -p /opt/monolith/config/monolith_server; printf 'MEMORY_MB=5000\nKEEP=7\nEVERY_HOURS=6\n' | sudo tee /opt/monolith/monolith.env >/dev/null; echo '{"password":"off","telegram":false}' | sudo tee /opt/monolith/config/monolith_server/config.json >/dev/null
S0=$(date '+%F %T'); sudo bash cargo/pack/install.sh --accept-eula --online-mode false > ev/install.log 2>&1 || { tail -20 ev/install.log; bad "install"; exit 1; }
started(){ j "$1" | grep -F 'Done ('; }; until_ok 200 started "$S0" || { bad "the old set does not start"; exit 1; }; ok "the old set runs"; ls /opt/monolith/mods | sed 's/^/  /'
cmd(){ sudo monolith cmd "$@" 2>&1 | tail -3; }
cmd forceload add 0 0 32 32; cmd setblock 0 200 0 minecraft:diamond_block; for e in $(cat t/old-things.txt); do cmd summon "$e" 8 201 8; done | cut -c1-200 > ev/summoned.txt; cat ev/summoned.txt | wc -l; sleep 3; cmd save-all flush
echo "== mod.sh, the way the owner runs it"
S1=$(date '+%F %T'); python3 t/answer.py 2>&1 | tee ev/mod.txt; [ "${PIPESTATUS[0]}" = 0 ] && grep -q "ГОТОВО" ev/mod.txt && ok "mod.sh says it is done" || { bad "mod.sh"; exit 1; }
ls /opt/monolith/mods | sort | xargs; [ -f /opt/monolith/mods/$NEWJAR ] && [ "$(ls /opt/monolith/mods | grep -c -E 'monolith-(aviation|physics)')" = 1 ] && ok "one jar of the vehicles, no second physics" || bad "the mods folder"
cmd execute if block 0 200 0 minecraft:diamond_block run say the block is here | grep -q "the block is here" && ok "the world is the same" || bad "the world"
j "$S1" | grep -E -i 'mixin apply|InvalidMixin|MixinTransformerError|NoSuchMethod|NoClassDef|Exception|\bERROR\b|missing (entries|registr)|Unknown registry' | grep -v -i 'authlib\|yggdrasil' | cut -c1-240 | sort | uniq -c | sort -rn | head -60 > ev/server-errors.txt; echo "error lines after the change: $(wc -l < ev/server-errors.txt)"
echo "== the pack for a player and a real game"
sudo python3 t/pack.py && sudo chown -R "$USER" pack pack.zip || { bad "the pack"; exit 1; }
unzip -tqq pack.zip && ok "the pack from the server is whole: $(du -m pack.zip | cut -f1) MB"; ls pack/mods | sed 's/^/  /'
S2=$(date '+%F %T'); (cd mod && xvfb-run -a -n 77 -s "-screen 0 1280x720x24" timeout 1500 gradle playThere > ../ev/game.log 2>&1) & P=$!
shot(){ sudo DISPLAY=:77 XAUTHORITY="$(sudo find /tmp -name Xauthority 2>/dev/null | head -1)" import -window root "ev/$1.png" 2>/dev/null; sudo chown "$USER" "ev/$1.png" 2>/dev/null; }
in_(){ j "$S2" | grep -E 'joined the game|logged in with entity id'; }
if until_ok 420 in_; then ok "a real game with this pack is on the server"; else shot stuck; tail -40 ev/game.log; bad "the game did not join"; kill $P; exit 1; fi
sleep 25; shot 1-joined; N=$(j "$S2" | grep -oE '[A-Za-z0-9_]+\[/[0-9.:]+\] logged in' | head -1 | sed 's/\[.*//'); echo "player $N"
cmd op "$N"; cmd gamemode creative "$N"; cmd time set day; cmd weather clear; cmd execute as "$N" at @s run tp @s ~ ~4 ~ 0 25; sleep 4; for e in $(cat t/new-things.txt); do cmd execute as "$N" at @s run summon "$e" ^ ^1 ^14; done | cut -c1-200 > ev/summoned-new.txt; sleep 8; shot 2-vehicle
for c in $(cat t/give.txt); do cmd give "$N" "$c"; done | cut -c1-200 > ev/given.txt; sleep 4; shot 3-items
for i in 1 2 3 4 5 6; do sleep 10; done; shot 4-later
j "$S2" | grep -q "$N left the game\|$N lost connection" && bad "the game fell off the server" || ok "after two minutes the game is still there"
cmd list; sudo monolith cmd tick query 2>&1 | tail -6 | tee ev/tick.txt
find mod/build/playthere \( -name latest.log -o -name 'crash-*.txt' \) -exec cp {} ev/ \; 2>/dev/null; [ -z "$(ls ev | grep '^crash-')" ] && ok "no crash report" || bad "crash report"
grep -E -i 'mixin apply|InvalidMixin|MixinTransformerError|NoSuchMethod|NoClassDef|Exception|/ERROR\]' ev/latest.log 2>/dev/null | cut -c1-240 | sort | uniq -c | sort -rn | head -60 > ev/client-errors.txt; echo "error lines in the game: $(wc -l < ev/client-errors.txt)"
kill $P 2>/dev/null; pkill -f KnotClient; [ -z "$FAILED" ] && echo "SETTEST ALL DONE" | tee -a ev/result.txt; [ -z "$FAILED" ]
