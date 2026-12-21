import sys, re, xml.etree.ElementTree as ET
path=sys.argv[1] if len(sys.argv)>1 else "ui1.xml"
root=ET.parse(path).getroot()
for n in root.iter("node"):
    t=n.get("text",""); cd=n.get("content-desc",""); b=n.get("bounds","")
    if t or cd:
        print(b, "|", (t or cd)[:80], "|", n.get("class","").split(".")[-1])
