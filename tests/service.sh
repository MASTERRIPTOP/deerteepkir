#!/bin/bash
# A make-believe game server for the script: systemctl, journalctl and monolith that only pretend. tests/service.sh [test]
set -u; here=$(cd "$(dirname "$0")/.." && pwd); W=$(mktemp -d); trap 'rm -rf $W' EXIT; mkdir -p $W/bin $W/m/mods; export PATH=$W/bin:$PATH W MONOLITH_DIR=$W/m WORKS_WAIT=0; touch $W/m/mods/monolith-aviation-pilot-9.1.0.jar $W/log; made=; [ -f /etc/systemd/system/monolith.service ] || { mkdir -p /etc/systemd/system; touch /etc/systemd/system/monolith.service; made=1; }
cat > $W/bin/systemctl <<'S'
#!/bin/bash
echo "systemctl $*" >> $W/calls
case "$1" in start) echo on > $W/state; echo "Loading mods" >> $W/log; ls $W/m/mods | sed 's/monolith-works.*/ - monolith_works 1/' >> $W/log; if [ -f $W/refuse ] && ls $W/m/mods/monolith-works-*.jar >/dev/null 2>&1; then echo "Exception: no" >> $W/log; echo 5 > $W/n; else echo "Done (3.1s)! For help" >> $W/log; fi;; stop) echo off > $W/state; : > $W/log; echo 0 > $W/n;; show) cat $W/n 2>/dev/null || echo 0;; is-failed) [ "$(cat $W/n 2>/dev/null || echo 0)" -gt 3 ];; is-active) [ "$(cat $W/state 2>/dev/null)" = on ];; esac
S
printf '#!/bin/bash\ncat $W/log\n' > $W/bin/journalctl; printf '#!/bin/bash\necho "monolith $*" >> $W/calls\n' > $W/bin/monolith; chmod +x $W/bin/*
S=$here/zavod.sh; export WORKS_URL=file://$here/zavod.bin; ok(){ [ "$1" = "$2" ] && echo "ok   $3" || { echo "BAD  $3: $1, not $2"; bad=1; }; }; bad=0; jar(){ ls $W/m/mods | grep works || echo none; }
echo on > $W/state; WORKS_PW=wrong bash $S > $W/o 2>&1; ok $? 1 "a wrong password"; ok "$(jar)" none "and nothing is laid"; ok "$(cat $W/state)" on "and the server runs on"
export WORKS_PW="$1"; sed 's/^V=.*BOX=.*/V=1; SUM=0; BOX=0/' $S > $W/s.sh; bash $W/s.sh > $W/o 2>&1; ok $? 1 "a spoiled file"; ok "$(jar)" none "and nothing is laid"
touch $W/refuse; bash $S > $W/o 2>&1; ok $? 1 "a server that does not like it"; ok "$(jar)" none "is as before"; grep -q "работает как раньше" $W/o; ok $? 0 "and says so"
touch $W/m/mods/monolith-works-0.9.0.jar; rm $W/refuse; echo 9 > $W/n; bash $S > $W/o 2>&1; ok $? 0 "an update"; ok "$(jar)" "$(ls $here/built | head -1)" "the new one alone"; cmp -s $W/m/mods/monolith-works-*.jar $here/built/*.jar; ok $? 0 "byte for byte"; tail -4 $W/o
bash $S > $W/o 2>&1; ok $? 0 "once more"; grep -q "уже стоит" $W/o; ok $? 0 "nothing to do"
mv $W/m/mods/monolith-works-*.jar $W/m/mods/monolith-works-0.9.0.jar; touch $W/refuse; sed -i 's/for i in $(seq 1 100)/for i in $(seq 1 3)/' $W/s.sh; bash $S > $W/o 2>&1; ok $? 1 "an update that fails"; ok "$(jar)" monolith-works-0.9.0.jar "gives the old one back"
grep -c "monolith cmd say" $W/calls | sed 's/^/players were warned /'; [ -n "$made" ] && rm -f /etc/systemd/system/monolith.service; [ $bad = 0 ] && echo "ALL RIGHT" || { cat $W/o; exit 1; }
