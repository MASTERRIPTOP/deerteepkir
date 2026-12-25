#!/bin/bash
# The scripts of the owner's server are not public. This machine makes a key that never leaves it and shows the public half in the release;
# whoever holds the scripts seals them for that key alone and pushes the sealed file to the branch cargo-move.
set -e
T="$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT"; D="$RUNNER_TEMP/door"; mkdir -p "$D"; SHELF=dev-move
openssl req -x509 -newkey rsa:3072 -nodes -keyout "$D/key.pem" -out "$D/door-$T.pem" -days 2 -subj "/CN=door-$T" 2>/dev/null
gh release view $SHELF >/dev/null 2>&1 || gh release create $SHELF --prerelease --target "$GITHUB_SHA" --title $SHELF --notes "Sealed test files." || true
for i in 1 2 3 4 5; do gh release upload $SHELF "$D/door-$T.pem" --clobber && break; sleep 10; done
got=""; for i in $(seq 1 80); do if git fetch -q --depth 1 origin cargo-move 2>/dev/null && git cat-file -e "FETCH_HEAD:cargo-$T.bin" 2>/dev/null; then got=1; break; fi; sleep 10; done
gh release delete-asset $SHELF "door-$T.pem" -y || true
[ -n "$got" ] || { echo "nobody answered the door"; exit 1; }
git cat-file blob "FETCH_HEAD:cargo-$T.bin" > "$D/cargo.bin"
openssl cms -decrypt -binary -inform DER -in "$D/cargo.bin" -inkey "$D/key.pem" -recip "$D/door-$T.pem" -out "$D/cargo.zip"
unzip -qo "$D/cargo.zip" -d .; rm -rf "$D"; echo "on board: $(find oldpack -type f | wc -l) files"
