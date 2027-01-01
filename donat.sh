#!/usr/bin/env bash
# MONOLITH: донат на сайте и в КПК. Одна команда на оба сервера, она сама понимает, где её запустили:
#     bash <(curl -fsSL https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra/donat.sh)
#   1. на сервере сайта: на странице «Поддержка» появляются четыре статуса с кнопкой «Купить». Файлы сайта не меняются.
#   2. на сервере игры:  в КПК у статусов появляются цены и кнопка «Открыть сайт» ведёт в магазин. Сервер не перезапускается.
#     Другой адрес магазина: та же команда и в конце https://АДРЕС      Убрать: та же команда и в конце --undo
set -euo pipefail
export LC_ALL=C.UTF-8
V=1.0; SUM=2233b0b999ac559e81ea23f135d82721d00af01a05a531f12e14255fb276a655; SRC=${DN_SRC:-https://raw.githubusercontent.com/MASTERRIPTOP/deerteepkir/delivery-ultra}
SHOP=https://monolitharsenal.easydonate.ru
WWW=${DN_WWW:-/var/www/monolith-arsenal}; CONF=${DN_CONF:-/etc/nginx/conf.d/monolith-donat.conf}; HOST=${DN_HOST:-monolith-arsenal.com}; GAME=${MONOLITH_DIR:-/opt/monolith}
say(){ printf '\n\033[1;31m☢\033[0m %s\n' "$*"; }
W=; die(){ printf '\nСТОП: %s\n' "$*"; [ -z "$W" ] || rm -rf "${W:?}"; exit 1; }
[ "$(id -u)" = 0 ] || die "нужен root"
UNDO=; case "${1:-}" in "") ;; --undo) UNDO=1;; http*) SHOP=${1%/};; *) die "не понимаю «$1»";; esac
[[ "$SHOP" =~ ^https://[a-z0-9.-]+$ ]] || die "адрес магазина должен быть вида https://имя.easydonate.ru"

# ================================================================= сервер сайта
# Страница, как её отдаёт сам nginx: через https, а если его здесь нет, то просто так.
page(){ { curl -fsSk --max-time 10 --resolve "$HOST:443:127.0.0.1" "https://$HOST/shop.html" 2>/dev/null || true; curl -fsS --max-time 10 -H "Host: $HOST" "http://127.0.0.1/shop.html" 2>/dev/null || true; } ; }
reload(){ nginx -t 2>"${W:-/tmp}/donat-nginx.txt" && { systemctl reload nginx 2>/dev/null || nginx -s reload; }; }
site(){
  if [ -n "$UNDO" ]; then
    [ -f "$CONF" ] || [ -d "$WWW/donat" ] || die "статусов на сайте нет, убирать нечего"
    rm -f "$CONF"; rm -rf "${WWW:?}/donat"; reload || die "nginx ругается: $(tail -n 2 /tmp/donat-nginx.txt)"; echo; echo "Убрал. Страница «Поддержка» такая же, как была."; return 0
  fi
  say "Сервер сайта: страница «Поддержка»"
  command -v nginx >/dev/null || die "здесь нет nginx"; local at=
  for a in '<div class="goal" id="goalBox"' '<form id="supportForm"' '<section id="shop"'; do if [ "$(grep -cF "$a" "$WWW/shop.html")" = 1 ]; then at=$a; break; fi; done
  [ -n "$at" ] || die "страница поддержки не такая, как я жду. Ничего не менял, напиши мне об этом"
  W=$(mktemp -d /var/tmp/monolith-donat.XXXXXX); chmod 700 "$W"
  curl -fsSL --retry 5 --retry-delay 3 -o "$W/a.tgz" "$SRC/donat-$V.tgz" || die "не скачалось, попробуй ещё раз"
  [ "$(sha256sum < "$W/a.tgz" | cut -c1-64)" = "$SUM" ] || die "файл скачался не целиком, попробуй ещё раз"
  mkdir "$W/x"; tar -xzf "$W/a.tgz" -C "$W/x" --no-same-owner; [ -f "$CONF" ] && cp -a "$CONF" "$W/conf.was"
  rm -rf "${WWW:?}/donat"; mkdir "$WWW/donat"; for f in donat.js 1.webp 2.webp 3.webp 4.webp; do install -m 644 "$W/x/$f" "$WWW/donat/$f"; done; chmod 755 "$WWW/donat"; chown -R --reference="$WWW/shop.html" "$WWW/donat"
  cat > "$CONF" <<N
# MONOLITH: статусы на странице «Поддержка». Поставил donat.sh, убрать: donat.sh --undo. Файлы сайта не меняются.
sub_filter '$at' '<div id="mlDonat" data-shop="$SHOP"></div><script src="/donat/donat.js?v=$V" defer></script>$at';
sub_filter_once on;
sub_filter_last_modified on;
N
  back(){ if [ -f "$W/conf.was" ]; then cp -a "$W/conf.was" "$CONF"; else rm -f "$CONF"; rm -rf "${WWW:?}/donat"; fi; nginx -t 2>/dev/null && { systemctl reload nginx 2>/dev/null || nginx -s reload; } || true; }
  if ! reload; then local why; why=$(tail -n 3 "$W/donat-nginx.txt"); back; die "nginx не принял настройку, вернул как было. Покажи мне: $why"; fi
  local i ok=; for i in $(seq 1 10); do if page | grep -F "data-shop=\"$SHOP\"" >/dev/null; then ok=1; break; fi; sleep 1; done
  if [ -z "$ok" ]; then back; die "страница не поменялась, вернул как было. Напиши мне об этом"; fi
  rm -rf "${W:?}"; W=
  printf '\n\033[1;32mГОТОВО.\033[0m Открой https://%s/shop.html: четыре статуса и кнопка «Купить».\nКнопка ведёт в магазин %s\n' "$HOST" "$SHOP"
}

# ================================================================= сервер игры
game(){
  say "Сервер игры: КПК"
  local f=$GAME/monolith/donate.json; [ -f "$f" ] || die "нет $f. Сначала поставь мод и запусти сервер один раз"
  python3 - "$f" "${UNDO:+-}$SHOP" <<'P' || die "не смог записать адрес магазина, файл остался как был"
import json, os, shutil, sys
f, shop = sys.argv[1:3]; d = json.load(open(f, encoding="utf-8")); off = shop.startswith("-"); shop = shop.lstrip("-")
price = {"volunteer": "99 ₽", "veteran": "199 ₽", "guard": "399 ₽", "legend": "799 ₽"}
if off:
    if d.get("site") == shop: d["site"] = ""
else:
    d["site"] = shop
    for t in d.get("tiers") or []:
        if t.get("id") in price and not str(t.get("price") or "").strip(): t["price"] = price[t["id"]]
if not os.path.exists(f + ".before-shop"): shutil.copy2(f, f + ".before-shop")
s = os.stat(f); t = f + ".new"; open(t, "w", encoding="utf-8").write(json.dumps(d, ensure_ascii=False, indent=2) + "\n"); os.chmod(t, s.st_mode & 0o777); os.chown(t, s.st_uid, s.st_gid); os.replace(t, f)
P
  if monolith cmd monolith reload >/dev/null 2>&1; then echo "  сервер прочитал настройки"; else echo "  сервер сейчас не отвечает: прочитает сам, когда запустится"; fi
  if [ -n "$UNDO" ]; then echo; echo "Убрал адрес магазина из КПК."; return 0; fi
  printf '\n\033[1;32mГОТОВО.\033[0m В игре: КПК → «Киты», вкладка «Статус»: цены и кнопка «Открыть сайт», она ведёт в %s\n' "$SHOP"
}

if [ -f "$WWW/shop.html" ]; then site; elif [ -d "$GAME/mods" ]; then game; else die "не понимаю, где я: нет ни сайта ($WWW), ни сервера игры ($GAME)"; fi
