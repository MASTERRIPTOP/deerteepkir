#!/bin/bash
# Runs the dedicated server in ./sv and types the commands of a file into its console.
# Usage: server_test.sh <script> [seconds] [log name]        SV_DIR=<folder of the server, sv if not said>
# In that file: "#wait N" sleeps N seconds, "#until TEXT" waits until TEXT is in the log, anything else is a command.
cd "${SV_DIR:-sv}" || exit 1
rm -f in.fifo; mkfifo in.fifo
LOG=../ev/${3:-server.log}
timeout ${2:-900} java -Xmx3G ${TRIAL:+-Dmonolith.trial=1} -jar s.jar nogui < in.fifo > $LOG 2>&1 &
PID=$!
exec 3> in.fifo
for i in $(seq 1 300); do grep -q 'Done (' $LOG && break; kill -0 $PID 2>/dev/null || break; sleep 1; done
while IFS= read -r line; do
  case "$line" in
    "#wait "*) sleep "${line#\#wait }";;
    "#until "*) pat="${line#\#until }"; for i in $(seq 1 600); do grep -q "$pat" $LOG && break; kill -0 $PID 2>/dev/null || break; sleep 1; done;;
    "#"*|"") ;;
    *) echo "$line" >&3;;
  esac
done < "$1"
echo stop >&3
wait $PID
exit 0
