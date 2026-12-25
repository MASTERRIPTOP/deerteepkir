"""Делает то же, что владелец с телефона: заходит по ssh на новый сервер, вставляет строку, отвечает на вопросы.
phone.py АДРЕС ПАРОЛЬ СТРОКА СТАРЫЙ_ПАРОЛЬ чем_кончить          чем_кончить: drop (телефон отключился на копировании), done (ждём ГОТОВО), fail (ждём отката), again (уже сделан)"""
import sys, time, pexpect
host, pw, line, oldpw, end = sys.argv[1:6]
c = pexpect.spawn("ssh", ["-o", "StrictHostKeyChecking=no", "-o", "UserKnownHostsFile=/dev/null", "-o", "LogLevel=ERROR", "root@" + host], encoding="utf8", dimensions=(30, 52), timeout=60)
c.logfile_read = sys.stdout
c.expect("assword:"); c.sendline(pw); c.expect("[#$] $"); c.sendline(line)
def ask():
    i = c.expect(["Адрес СТАРОГО сервера", "Переезд уже идёт", "Переезд уже сделан"], timeout=240)
    if i == 0:
        c.sendline(""); c.expect("assword:"); c.sendline(oldpw); c.expect("Напиши да", timeout=60); c.sendline("да")
    return i
i = ask()
if end == "drop":
    c.expect("2 из 5", timeout=900); time.sleep(3); c.close(force=True); print("\nMOVETEST ok   the phone went dark while the copy ran")
elif end == "done":
    c.expect("ГОТОВО", timeout=1500); c.expect("[#$] $", timeout=60); print("\nMOVETEST ok   done is on the screen, asked again: %s" % (i == 1))
elif end == "fail":
    c.expect("Возвращаю старый сервер", timeout=1500); c.expect("Старый сервер снова работает", timeout=120); c.expect("[#$] $", timeout=60); print("\nMOVETEST ok   the phone was told that the old server is back")
elif end == "again":
    assert i == 2, i
    c.expect("ГОТОВО", timeout=30); print("\nMOVETEST ok   a second move is refused and the result is shown again")
