#!/bin/bash
# The locked mod goes onto a server with the owner's own set of mods and a world made by the old one, the way the owner puts it there.
# Then a real game with the pack from that server joins: before the password its models are shut, after it they open. The same game on a server without a permit: shut.
set -uo pipefail; mkdir -p ev; NEWJAR=monolith-aviation-pilot-9.0.0.jar; export XAUTH=/tmp/xauth77
ok(){ echo "SETTEST ok   $*" | tee -a ev/result.txt; }; bad(){ echo "SETTEST FAIL $*" | tee -a ev/result.txt; FAILED=1; }; FAILED=
until_ok(){ local n=$1; shift; for _ in $(seq 1 "$n"); do if "$@" >/dev/null 2>&1; then return 0; fi; sleep 3; done; return 1; }
j(){ sudo journalctl -u monolith -o cat --no-pager --since "$1"; }
keep(){ sudo journalctl -u monolith -o short --no-pager > ev/server.log 2>&1; sudo cat /root/mod-oshibka.txt > ev/mod-oshibka.txt 2>/dev/null; sudo cp -r /opt/monolith/crash-reports ev/ 2>/dev/null; sudo chown -R "$USER" ev; }
trap keep EXIT
x(){ DISPLAY=:77 XAUTHORITY=$XAUTH "$@"; }
shot(){ x import -window root -quality 85 "ev/$1.jpg" 2>>ev/shot.txt; }
say_(){ x xdotool search --name "Minecraft" windowfocus 2>>ev/shot.txt; sleep 1; x xdotool key slash; sleep 1; x xdotool type --delay 60 "$1"; sleep 1; shot "typed-$2"; x xdotool key Return; }
# types a line and presses Enter until the log of the game shows that it went off: a window may be open, Escape shuts it (or opens the pause, and the next try shuts that)
line(){ local i; for i in 1 2 3 4 5; do x xdotool search --name "Minecraft" windowfocus 2>>ev/shot.txt; x xdotool key Escape; sleep 1.5; x xdotool key t; sleep 1; x xdotool type --delay 50 "$1"; sleep .7; x xdotool key Return; sleep 3; [ "$(client "CHAT.*$1")" -ge 1 ] && return 0; done; return 1; }
cmd(){ sudo monolith cmd "$@" 2>&1 | tail -3; }
play(){ rm -rf mod/build/playthere/logs; (cd mod && for t in 1 2 3 4 5 6; do xvfb-run -n 77 -f $XAUTH -s "-screen 0 1280x720x24" timeout 1500 gradle playThere > ../ev/game-$1.log 2>&1; grep -q "status code 429" ../ev/game-$1.log || break; sleep 45; done) & P=$!; }
stopplay(){ pkill -f KnotClient; sleep 3; kill $P 2>/dev/null; pkill Xvfb; wait $P 2>/dev/null; cp mod/build/playthere/logs/latest.log "ev/client-$1.log" 2>/dev/null; cp mod/build/playthere/crash-reports/*.txt ev/ 2>/dev/null; sleep 2; }
in_(){ j "$S" | grep -E 'joined the game|logged in with entity id'; }
who(){ j "$S" | grep -oE '[A-Za-z0-9_]+\[/[0-9.:]+\] logged in' | tail -1 | sed 's/\[.*//'; }
client(){ grep -c "$1" mod/build/playthere/logs/latest.log 2>/dev/null; }
machines(){ cmd execute at "$1" rotated as "$1" run summon monolith_f35b:t90m '^-5' '^' '^13' '{"fabric:attachments":{"monolith_f35b:livery":{flag:"ru",camo:"emr"}}}'; cmd execute at "$1" rotated as "$1" run summon monolith_f35b:himars '^6' '^' '^15'; cmd execute at "$1" rotated as "$1" run summon monolith_f35b:ka52 '^0' '^6' '^26'; cmd execute at "$1" rotated as "$1" run summon monolith_f35b:marshrut '^-13' '^' '^20'; cmd execute at "$1" rotated as "$1" run summon monolith_f35b:kaplya '^13' '^' '^20'; }

echo "== the server as it is now"
sudo mkdir -p /opt/monolith/config/monolith_server; printf 'MEMORY_MB=5000\nKEEP=7\nEVERY_HOURS=6\n' | sudo tee /opt/monolith/monolith.env >/dev/null; echo '{"password":"on","telegram":false,"sessionHours":0}' | sudo tee /opt/monolith/config/monolith_server/config.json >/dev/null
S0=$(date '+%F %T'); sudo bash cargo/pack/install.sh --accept-eula --online-mode false > ev/install.log 2>&1 || { tail -20 ev/install.log; bad "install"; exit 1; }
started(){ j "$1" | grep -F 'Done ('; }; until_ok 200 started "$S0" || { bad "the old set does not start"; exit 1; }; ok "the old set runs"
cmd forceload add 0 0 32 32; cmd setblock 0 200 0 minecraft:diamond_block; for e in $(cat t/old-things.txt); do cmd summon "$e" 8 201 8; done | cut -c1-200 > ev/summoned.txt; sleep 3; cmd save-all flush

python3 t/fake_tg.py & TG=$!; sudo mkdir -p /opt/monolith/monolith; echo '{"telegram_token":"123456789:TESTtestTESTtestTESTtestTESTtest123","telegram_api":"http://127.0.0.1:8088"}' | sudo tee /opt/monolith/monolith/bridge.json >/dev/null; echo '{"rooms":[{"kind":"tg","id":"-100500","scope":"all","chat":true,"news":true,"name":"Test"}],"friends":{}}' | sudo tee /opt/monolith/monolith/bridge-data.json >/dev/null; sudo chown -R minecraft:minecraft /opt/monolith/monolith
echo "== mod.sh, the way the owner runs it"
S1=$(date '+%F %T'); python3 t/answer.py 2>&1 | tee ev/mod.txt; [ "${PIPESTATUS[0]}" = 0 ] && grep -q "ГОТОВО" ev/mod.txt && ok "mod.sh says it is done" || { bad "mod.sh"; exit 1; }
ls /opt/monolith/mods | sort | xargs; [ -f /opt/monolith/mods/$NEWJAR ] && [ "$(ls /opt/monolith/mods | grep -c -E 'monolith-(aviation|physics)')" = 1 ] && ok "one jar of the vehicles, no second physics" || bad "the mods folder"
sudo unzip -l /opt/monolith/mods/$NEWJAR | grep -q 'META-INF/jars/monolith-physics' && ok "the physics of bodies rides inside" || bad "no physics of bodies in the jar"
j "$S1" | grep -q "server permit loaded" && ok "the server opened its permit" || bad "the permit"
[ "$(sudo stat -c '%U %a' /opt/monolith/config/monolith/server_key.dat)" = "minecraft 600" ] && ok "the key file is closed" || bad "the key file"
cmd execute if block 0 200 0 minecraft:diamond_block run say the block is here | grep -q "the block is here" && ok "the world is the same" || bad "the world"

echo "== the pack for a player"
sudo python3 t/pack.py && sudo chown -R "$USER" pack pack.zip || { bad "the pack"; exit 1; }
unzip -tqq pack.zip && ok "the pack from the server is whole: $(du -m pack.zip | cut -f1) MB"
python3 - <<'P' && ok "in the pack every shape, skin and cabin is noise" || bad "something in the pack is open"
import zipfile, sys
z = zipfile.ZipFile("pack/mods/monolith-aviation-pilot-9.0.0.jar"); n = bad = 0
for i in z.namelist():
    p = i.removeprefix("assets/monolith_f35b/")
    if p.startswith("meshes/") and p.endswith(".obj") or p.startswith("cabins/") and p.endswith(".bin") or p.startswith("textures/entity/") and p.endswith(("_mesh.skin", "_mesh.png")):
        n += 1; bad += z.read(i)[:6] != b"MSEAL\x01"
print("  locked files:", n, "open:", bad, "| keys in the pack:", [i for i in z.namelist() if "permit" in i or i.endswith(".key")]); sys.exit(n < 500 or bad > 0)
P

echo "== a real game with this pack"
S=$(date '+%F %T'); play 1; until_ok 420 in_ || { shot stuck; tail -40 ev/game-1.log; bad "the game did not join"; exit 1; }
N=$(who); ok "a real game with this pack is on the server"; echo "player $N"; cmd time set day; cmd weather clear; sleep 12; machines "$N"; sleep 14; shot 1-before-password
[ "$(client 'техника открыта')" = 0 ] && ok "before the password there is no key" || bad "the key came before the password"
[ "$(client 'техника закрыта')" = 0 ] && ok "and nobody scares him while he types" || bad "it says locked while he types"
[ "$(client 'Ты уже вошёл')" = 0 ]; say_ "register secret12 secret12" 1; sleep 9; shot 2-after-password; j "$S" | grep -iE "secret12" && bad "the password stands in the log"
[ "$(client 'техника открыта')" -ge 1 ] && ok "the password is right: the key is here" || bad "no key after the password"
line "tank u mosta 4242"; sleep 3; shot 2b-chat; grep -q "sendMessage.*tank u mosta 4242" ev/telegram.log && ok "a line of the ordinary chat goes to Telegram" || bad "the chat does not reach Telegram"
[ "$(grep -c 'sendMessage.*tank u mosta 4242' ev/telegram.log)" = 1 ] && ok "and goes there once" || bad "it goes there more than once"; [ "$(client 'CHAT.*tank u mosta 4242')" = 1 ] && ok "in the game it stands once" || bad "in the game it stands $(client 'CHAT.*tank u mosta 4242') times"
echo "privet iz telegrama 777" > /tmp/tg_say; sleep 5; [ "$(client 'CHAT.*privet iz telegrama 777')" = 1 ] && ok "a line from Telegram stands in the game" || bad "nothing from Telegram in the game"; shot 2c-from-telegram; machines "$N"; sleep 8; shot 2d-machines
cmd op "$N"; cmd gamemode creative "$N"; for c in $(cat t/give.txt); do cmd give "$N" "$c"; done | cut -c1-200 > ev/given.txt; sleep 5; shot 3-items; x xdotool key F5; sleep 6; shot 4-third; x xdotool key F5; x xdotool key F5
cmd execute as "$N" at @s run tp @s '~' '~14' '~-6' 0 35; sleep 6; shot 5-above; sleep 25; j "$S" | grep -q "$N left the game\|$N lost connection" && bad "the game fell off the server" || ok "after a minute and a half the game is still there"
# a gunman of the Zone and a husk at the wheel of a car: his bullets have to come in through the windows, and pit bikes stand beside them
cmd execute at "$N" run fill '~4' '~5' '~4' '~26' '~14' '~42' minecraft:air; cmd execute at "$N" run fill '~4' '~4' '~4' '~26' '~4' '~42' minecraft:stone; cmd execute at "$N" run summon monolith_f35b:taiga '~14' '~5.4' '~28' '{Tags:["glass"],Passengers:[{id:"minecraft:husk",Tags:["behind"],PersistenceRequired:1b}]}'
i=0; for b in komar osa yula bloha kabanchik motylek sarancha sverchok; do cmd execute at "$N" run summon "monolith_f35b:$b" "~$((8 + i * 2))" '~5.2' '~22'; i=$((i + 1)); done >> ev/given.txt; cmd execute at "$N" run summon monolith_zone:stalker '~16' '~5' '~14' '{Tags:["gunman"]}' | tee ev/glass.txt; cmd execute as "$N" at @s run tp @s '~15' '~8' '~16' 0 25; for i in 1 2 3 4 5 6 7 8 9; do H=$(cmd data get entity '@e[tag=behind,limit=1]' Health); { echo "$H"; cmd data get entity '@e[tag=glass,limit=1]' damage; cmd data get entity '@e[tag=glass,limit=1]' '"fabric:attachments"'; } >> ev/glass.txt; [ $((i % 2)) = 0 ] && shot "5b-glass-$i"; [ $i -gt 3 ] && echo "$H" | grep -q "No entity" && break; sleep 2; done
cat ev/glass.txt | cut -c1-260; grep -q 'monolith_f35b:glass' ev/glass.txt && ok "the bullets of the Zone make holes in windows" || bad "no hole in the windows"; { grep -q "No entity" ev/glass.txt || [ "$(grep -oE '[0-9.]+f' ev/glass.txt | sort -u | wc -l)" -gt 1 ]; } && ok "and reach whoever sits behind them" || bad "whoever sits behind the glass is unhurt"
sudo monolith cmd tick query 2>&1 | tail -6 | tee ev/tick.txt
K=(t90m m1a2 btr82 himars marshrut kaplya mi24 f16); for i in $(seq 0 39); do cmd execute at "$N" run summon "monolith_f35b:${K[$((i % 8))]}" "~$((i % 8 * 16 - 56))" '~1' "~$((i / 8 * 18 + 30))"; done > ev/crowd.txt; sleep 40; shot 7-crowd
sudo monolith cmd tick query 2>&1 | tail -6 | tee ev/tick-crowd.txt      # forty machines about one player
cp mod/build/playthere/options.txt ev/options.txt 2>/dev/null; stopplay 1
grep -E -i 'failed to read mesh|\] cabin |paint .*:|mixin apply|InvalidMixin|NoSuchMethod|NoClassDef|locked monolith' ev/client-1.log | cut -c1-240 | sort | uniq -c | sort -rn | head -40 > ev/client-errors.txt; [ -s ev/client-errors.txt ] && { bad "errors in the game: $(wc -l < ev/client-errors.txt)"; head -5 ev/client-errors.txt; } || ok "no model, cabin or paint failed"

echo "== the same pack on a server that is not the owner's"
cmd kill @e[type=!player]; sudo mkdir -p /root/away; sudo sh -c 'mv /opt/monolith/config/monolith/server_* /root/away/'; S2=$(date '+%F %T'); sudo systemctl restart monolith; until_ok 200 started "$S2" || { bad "no start without a permit"; exit 1; }
S=$(date '+%F %T'); play 2; until_ok 420 in_ || { shot stuck2; bad "the game did not join the second time"; exit 1; }
N=$(who); sleep 12; machines "$N"; sleep 12; say_ "register secret12 secret12" 2; sleep 12; shot 6-stranger; [ "$(client 'техника закрыта')" -ge 1 ] && [ "$(client 'техника открыта')" = 0 ] && ok "a stranger's server opens nothing" || bad "a stranger's server"
stopplay 2; ls ev | grep -q '^crash-' && bad "crash report" || ok "no crash report"
kill $TG 2>/dev/null; j "$S1" | grep -E -i 'mixin apply|InvalidMixin|MixinTransformerError|NoSuchMethod|NoClassDef|Exception|\bERROR\b|missing (entries|registr)|Unknown registry' | cut -c1-240 | sort | uniq -c | sort -rn | head -60 > ev/server-errors.txt; echo "error lines of the server: $(wc -l < ev/server-errors.txt)"
[ -z "$FAILED" ] && echo "SETTEST ALL DONE" | tee -a ev/result.txt; [ -z "$FAILED" ]
