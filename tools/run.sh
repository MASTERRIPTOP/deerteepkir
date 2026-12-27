#!/bin/bash
# compiles the core and the tools, then runs one of them: tools/run.sh View cam out/x.png 0 0 40 0 20
cd "$(dirname "$0")/.." && mkdir -p build/core out && javac -nowarn -d build/core $(find src/main/java/com/monolith/world/core -name '*.java') tools/*.java 2>&1 | grep -v "^Picked up\|^Note:" ; [ ${PIPESTATUS[0]} -ne 0 ] && exit 1
[ $# -gt 0 ] && java -Xmx3g -Dstdout.encoding=UTF-8 -Dfile.encoding=UTF-8 -cp build/core "$@" 2>&1 | grep -v "^Picked up"
exit 0
