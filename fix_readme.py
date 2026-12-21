from pathlib import Path
p=Path("README.md"); s=p.read_text(encoding="utf-8")
s=s.replace("состо��т","состоит").replace("  WidgetPreviewActivity.java  — предпросмотр\n","")
p.write_text(s,encoding="utf-8"); print("fixed", "состоит" in s)
