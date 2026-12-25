"""Делает то же, что владелец с телефона, когда прощается со старым сервером.
bye.py СТАРЫЙ ЕГО_ПАРОЛЬ ПАРОЛЬ_НОВОГО СЛОВО ЧТО_ДОЛЖНО_ПОЯВИТЬСЯ_В_КОНЦЕ          DROP: телефон отключается сразу после слова"""
import sys, time, pexpect
host, pw, newpw, word, end = sys.argv[1:6]
c = pexpect.spawn("ssh", ["-o", "StrictHostKeyChecking=no", "-o", "UserKnownHostsFile=/dev/null", "-o", "LogLevel=ERROR", "root@" + host], encoding="utf8", dimensions=(40, 60), timeout=60)
c.logfile_read = sys.stdout; c.expect("assword:"); c.sendline(pw); c.expect("[#$] $"); c.sendline("bash ubrat.sh"); asked = 0
while True:
    i = c.expect([end, "assword:", "Напиши слово удалить:", "СТОП", "напиши слово дальше:", pexpect.EOF, "[#$] $"], timeout=600)
    if i == 0: break
    if i == 1: c.sendline(newpw); asked += 1
    elif i == 2:
        c.sendline(word)
        if end == "DROP": time.sleep(0.15); c.close(force=True); break
    elif i == 3: c.expect([end], timeout=20); break
    elif i == 4: c.sendline("нет" if word == "нет" else "дальше")
    else: print("\nBYE did not see:", end); sys.exit(1)
print("\nBYE saw:", end)
