"""Gives mod.sh the password the way the owner does: pasted into a silent prompt. The password is never printed."""
import pexpect, sys
c = pexpect.spawn("sudo", ["bash", "mod.sh"], timeout=1500, encoding="utf-8"); c.logfile_read = sys.stdout
c.expect("Пароль от мода"); c.sendline(open("cargo/pass.txt").read().strip()); c.expect(pexpect.EOF); c.close(); sys.exit(c.exitstatus or 0)
