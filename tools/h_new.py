"""python3 h_new.py <id> [...]: builds machines of the second hundred with proper bodies, whichever file they are in; with no id, all of them."""
import sys,time
a_=sys.argv[1:]; sys.argv=["x"]
import h_auto
for m in("h_auto2","h_auto3","h_auto4","h_auto5","h_auto6"):
    try: __import__(m)
    except ModuleNotFoundError as e:
        if e.name!=m: raise
for k in(a_ or h_auto.A_): t=time.time(); h_auto.build(k); print(k,"%.0f s"%(time.time()-t),flush=True)
