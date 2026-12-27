#!/bin/bash
# Runs the dedicated server in ./sv and types the commands of a file into its console.
# In that file: "#wait N" sleeps N seconds, "#until TEXT" waits until TEXT is in the log, anything else is a command.
cd sv || exit 1
rm -f in.fifo; mkfifo in.fifo
timeout ${2:-900} java -Xmx3G -jar s.jar nogui < in.fifo > ../ev/server.log 2>&1 &
PID=$!
exec 3> in.fifo
for i in $(seq 1 300); do grep -q 'Done (' ../ev/server.log && break; kill -0 $PID 2>/dev/null || break; sleep 1; done
while IFS= read -r line; do
  case "$line" in
    "#wait "*) sleep "${line#\#wait }";;
    "#until "*) pat="${line#\#until }"; for i in $(seq 1 600); do grep -q "$pat" ../ev/server.log && break; kill -0 $PID 2>/dev/null || break; sleep 1; done;;
    "#"*|"") ;;
    *) echo "$line" >&3;;
  esac
done < "$1"
echo stop >&3
wait $PID
exit 0
