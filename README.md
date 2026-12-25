# Переезд сервера MONOLITH

`pereezd.sh` переносит игровой сервер Minecraft (Java Edition 1.21.11, Fabric) на новый VPS одной командой. Запускать на новом сервере от root:

    bash pereezd.sh

Мир, моды, настройки, список игроков и связь с Telegram-ботом переходят сами. На старом сервере ничего не удаляется: не поднялось на новом, старый включается обратно.
На старом адресе остаётся указатель: кто заходит туда, того игра сама переводит на новый сервер.

`adres.sh` запускать на VPS с сайтом: в сборках для игроков вместо номера сервера будет имя `play.monolith-arsenal.com`.

`.github/rehearsal` репетирует переезд на настоящих Ubuntu 24.04 в контейнерах, с настоящей игрой в конце.

**In English:** moves the owner's own Minecraft server to a new machine, with a way back; the rehearsal does the whole move on throw-away machines.
