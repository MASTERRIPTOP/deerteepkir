#!/bin/bash
# Other mods of ours ride along in the released jar and in the tests, and they are not public. This machine makes a key that never leaves it
# and shows the public half in the release; whoever holds those mods seals them for that key alone and pushes the sealed file to the branch
# cargo-ultra. Nobody else can open it, and the key is gone when the machine is.    bash .github/door.sh <name of the job>
set -e
T="$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT-$1"; D="$RUNNER_TEMP/door"; mkdir -p "$D"
openssl req -x509 -newkey rsa:3072 -nodes -keyout "$D/key.pem" -out "$D/door-$T.pem" -days 2 -subj "/CN=door-$T" 2>/dev/null
gh release view ${SHELF:-dev-ultra} >/dev/null 2>&1 || gh release create ${SHELF:-dev-ultra} --prerelease --target "$GITHUB_SHA" --title ${SHELF:-dev-ultra} --notes "Sealed test files." || true
for i in 1 2 3 4 5; do gh release upload ${SHELF:-dev-ultra} "$D/door-$T.pem" --clobber && break; sleep 10; done
got=""
for i in $(seq 1 120); do
  if git fetch -q --depth 1 origin ${CARGO:-cargo-ultra} 2>/dev/null && git cat-file -e "FETCH_HEAD:cargo-$T.bin" 2>/dev/null; then got=1; break; fi
  sleep 15
done
gh release delete-asset ${SHELF:-dev-ultra} "door-$T.pem" -y || true
[ -n "$got" ] || { echo "nobody answered the door"; exit 1; }
git cat-file blob "FETCH_HEAD:cargo-$T.bin" > "$D/cargo.bin"
openssl cms -decrypt -binary -inform DER -in "$D/cargo.bin" -inkey "$D/key.pem" -recip "$D/door-$T.pem" -out "$D/cargo.zip"
unzip -qo "$D/cargo.zip" -d .
# Large files that are not public lie on the cargo branch once, each locked with a key of its own, so that they need not be sealed anew for every
# machine: the cargo names them, brings their keys and says what they must add up to.
if [ -f .private-assets ]; then
  while read -r name key sum; do
    [ -n "$name" ] || continue
    git cat-file blob "FETCH_HEAD:$name" | openssl enc -d -aes-256-ctr -K "$key" -iv 00000000000000000000000000000000 > "$D/large.tar"
    echo "$sum  $D/large.tar" | sha256sum -c - >/dev/null || { echo "a large file did not open as it should"; exit 1; }
    tar -xf "$D/large.tar" -C . && rm -f "$D/large.tar"
  done < .private-assets
  rm -f .private-assets
fi
rm -rf "$D"
echo "on board:"; find extra testrun/mods build -maxdepth 1 -name '*.jar' 2>/dev/null | sed 's/^/  /'
