import cv2, os
G="/home/claude/hundred/src/main/resources/assets/monolith_f35b/textures/gui/menu/"
for n in ("hangar","field","strip"):
    a=cv2.imread("/tmp/rt/%s.png"%n)[:,:,:3]; b=cv2.fastNlMeansDenoisingColored(a,None,2.2,2.2,5,15)
    print(n,a.shape,os.path.getsize(G+n+".png")); cv2.imwrite(G+n+".png",b,[cv2.IMWRITE_PNG_COMPRESSION,9]); print("  ->",os.path.getsize(G+n+".png"))
cv2.imwrite("/tmp/rt/crop.png",cv2.imread(G+"field.png")[400:700,1100:1600])
