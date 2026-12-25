#!/usr/bin/env bash
# Ставит на сайт MONOLITH новые страницы «Что в моде» и «Лор», ссылки на них и новый первый экран главной. Запускать на VPS с сайтом.
#     bash sait.sh           поставить (сначала копия, при любой ошибке всё вернётся)
#     bash sait.sh --undo    вернуть как было
# Бота, базу, новости, пароли и настройки не трогает.
set -euo pipefail
export LC_ALL=C.UTF-8
W=${SITE_DIR:-/var/www/monolith-arsenal}; KEEP=${SITE_KEEP:-/root/monolith-v35-backup}; SUM=58af33ef1103d9100b6aef392e8c4548e3ea0e7f361b310f4728d8b987864006
SRC=${SITE_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/20646d4d7ccb51cb98e7591e330f7e735f42d5e5/site.tgz}
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
die(){ printf '\nСТОП: %s\n' "$*"; exit 1; }
[ "$(id -u)" = 0 ] || die "нужен root"
[ -f "$W/index.html" ] && grep -q 'id="menu"' "$W/index.html" || die "здесь нет сайта MONOLITH. Это точно VPS с сайтом?"
undo(){
  [ -f "$KEEP/old.tgz" ] || die "копии нет, возвращать нечего"
  while IFS= read -r f; do rm -f -- "$W/$f"; done < "$KEEP/new.txt"; rmdir "$W/img/mod" 2>/dev/null || true
  tar -C "$W" -xpzf "$KEEP/old.tgz"
}
case "${1:-}" in --undo) undo; echo "Вернул как было."; exit 0;; "") ;; *) die "не понимаю $1";; esac
free=$(df -Pm "$W" | awk 'NR==2{print $4}'); [ "$free" -ge 60 ] || die "мало места: $free МБ"

T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
say "Скачиваю"
curl -fsSL --retry 5 --retry-delay 3 -o "$T/site.tgz" "$SRC" || die "не скачалось, попробуй ещё раз"
[ "$(sha256sum < "$T/site.tgz" | cut -c1-64)" = "$SUM" ] || die "файл скачался битым, попробуй ещё раз"
tar -C "$T" -xzf "$T/site.tgz"

if [ ! -f "$KEEP/old.tgz" ]; then
  say "Копия нынешнего сайта: $KEEP"
  mkdir -p "$KEEP"; chmod 700 "$KEEP"
  (cd "$T/www" && find . -type f) | sed 's#^\./##' | while IFS= read -r f; do [ -e "$W/$f" ] || printf '%s\n' "$f"; done > "$KEEP/new.txt"
  (cd "$W" && { find . -maxdepth 1 -name '*.html' -print0; for f in search.json sitemap.xml mod.css mod.js lore.css lore.js; do [ ! -e "$f" ] || printf './%s\0' "$f"; done; } | tar --null -T - -cpzf "$KEEP/old.tmp"); mv "$KEEP/old.tmp" "$KEEP/old.tgz"
fi
trap 'r=$?; rm -rf "$T"; if [ $r != 0 ]; then echo; echo "Не получилось, возвращаю как было"; undo || true; echo "Старый сайт на месте. Пришли мне этот экран."; fi' EXIT

say "Кладу новые страницы и правлю меню"
own=$(stat -c '%U:%G' "$W/index.html")
mkdir -p "$W/img/mod"; chown "$own" "$W/img" "$W/img/mod"; chmod 755 "$W/img/mod"
(cd "$T/www" && find . -type f) | sed 's#^\./##' | while IFS= read -r f; do install -m 644 -o "${own%:*}" -g "${own#*:}" "$T/www/$f" "$W/$f"; done
python3 "$T/patch.py" "$W"

say "Проверяю"
get(){ if [ -n "${SITE_CHECK:-}" ]; then curl -sS --max-time 10 "$SITE_CHECK$1" "${@:2}"; else curl -ksS --max-time 10 --resolve monolith-arsenal.com:443:127.0.0.1 "https://monolith-arsenal.com$1" "${@:2}"; fi; }
for p in / /mod.html /lore.html /arsenal.html /world.html /shop.html /mod.css /mod.js /lore.css /lore.js /img/mod/head.webp /img/mod/forms.webp /img/mod/lore.webp /search.json /sitemap.xml; do
  c=$(get "$p" -o /dev/null -w '%{http_code}'); [ "$c" = 200 ] || { echo "страница $p отвечает $c"; exit 1; }
done
get /mod.html > "$T/m"; grep -q 'id="v-t90m"' "$T/m" || { echo "новая страница открывается не та"; exit 1; }
trap 'rm -rf "$T"' EXIT
printf '\n\033[1;32mГОТОВО.\033[0m На сайте новые страницы:\n  https://monolith-arsenal.com/mod.html    вся техника мода\n  https://monolith-arsenal.com/lore.html   лор и тест на фракцию\n\nВ меню: Арсенал, «Что в моде» и Мир, «Лор».\nВернуть как было: bash sait.sh --undo\n'
