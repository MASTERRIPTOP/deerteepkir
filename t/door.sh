#!/bin/bash
# The owner's server mods are not public. This machine makes a key that never leaves it; whoever holds the mods seals them for that key alone.
set -e
T="$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT"; D="$RUNNER_TEMP/door"; mkdir -p "$D"; SHELF=dev-move
openssl req -x509 -newkey rsa:3072 -nodes -keyout "$D/key.pem" -out "$D/door-$T.pem" -days 2 -subj "/CN=door-$T" 2>/dev/null
for i in 1 2 3 4 5; do gh release upload $SHELF "$D/door-$T.pem" --clobber && break; sleep 10; done
got=""; for i in $(seq 1 90); do if git ls-remote origin "refs/heads/cargo-$T" | grep -q .; then got=1; break; fi; sleep 10; done
gh release delete-asset $SHELF "door-$T.pem" -y || true
[ -n "$got" ] || { echo "nobody answered the door"; exit 1; }
git fetch -q --depth 1 origin "cargo-$T"; git ls-tree --name-only FETCH_HEAD | grep '^part' | sort | while read -r f; do git cat-file blob "FETCH_HEAD:$f"; done > "$D/cargo.bin"
openssl cms -decrypt -binary -inform DER -in "$D/cargo.bin" -inkey "$D/key.pem" -recip "$D/door-$T.pem" -out "$D/cargo.zip"
unzip -qo "$D/cargo.zip" -d .; rm -rf "$D"; echo "on board: $(find cargo -type f | wc -l) files"
