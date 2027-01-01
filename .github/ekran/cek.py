import json, os, re, subprocess, time, xml.etree.ElementTree as ET
PKG="me.alideniz.kivrim"; OUT="/tmp/ekran"; os.makedirs(OUT,exist_ok=True)
def adb(*a):
    return subprocess.run(["adb",*a],capture_output=True,timeout=120).stdout
def sh(c): return adb("shell",c).decode(errors="replace")
def nodes():
    for _ in range(4):
        sh("uiautomator dump /sdcard/u.xml")
        try: return list(ET.fromstring(adb("exec-out","cat","/sdcard/u.xml")).iter("node"))
        except ET.ParseError: time.sleep(1)
    return []
def tap(t,wait=2):
    for n in nodes():
        if t in (n.get("text") or "") or t in (n.get("content-desc") or ""):
            a,b,c,d=map(int,re.findall(r"\d+",n.get("bounds")))
            sh(f"input tap {(a+c)//2} {(b+d)//2}"); time.sleep(wait); return True
    print("YOK",t); return False
def shot(n): open(f"{OUT}/{n}.png","wb").write(adb("exec-out","screencap","-p"))
def chat(i,title,turns,ago):
    rows=[dict(query=q,code=c,answer=a,complete=True,model="Örnek metin",mode="AUTO") for q,c,a in turns]
    head=dict(version=1,title=title,count=len(rows),updated=int((time.time()-ago)*1000))
    u=f"0000000{i}-1111-4222-8333-444444444444"
    open(f"/tmp/{u}.chat","w").write(json.dumps(head,ensure_ascii=False)+"\n"+json.dumps(rows,ensure_ascii=False))
    adb("push",f"/tmp/{u}.chat","/data/local/tmp/"); sh(f"chmod 644 /data/local/tmp/{u}.chat")
    sh(f"run-as {PKG} mkdir -p no_backup/chats"); sh(f"run-as {PKG} cp /data/local/tmp/{u}.chat no_backup/chats/")
A="""Gökkuşağı, güneş ışığının yağmur damlalarında kırılmasıyla oluşur. Işık damlaya girerken bükülür, arka yüzeyden yansır ve çıkarken bir kez daha kırılır.

Her rengin kırılma açısı farklıdır. Bu yüzden kırmızı en üstte, mor en altta görünür. Görmek için güneşi arkana alman gerekir."""
B="""Listeyi bir kez dolaşmak yeter:

```kotlin
fun enUzun(sözler: List<String>): String? {
    // boş listede null döner
    return sözler.maxByOrNull { it.length }
}

val s = listOf("ışık", "çığ", "gökkuşağı")
println(enUzun(s)) // gökkuşağı
```

Eşitlik olursa ilk bulunan sözcük kalır."""
adb("root"); time.sleep(3); sh("settings put system show_touches 0"); sh("settings put global hide_error_dialogs 1")
for who in("sonra",):
    adb("uninstall",PKG); print(adb("install","-t",f"/tmp/{who}.apk").decode())
    chat(1,"Gökkuşağı nasıl oluşur?",[("Gökkuşağı nasıl oluşur?",False,A)],60)
    chat(2,"En uzun sözcüğü bul",[("Kotlin’de listedeki en uzun sözcüğü bulan işlev yaz",True,B)],7200)
    chat(3,"Şiir için İç Anadolu sözcükleri",[("Örnek",False,"Örnek")],90000)
    sh("logcat -c"); sh(f"am start -W -n {PKG}/.MainActivity"); time.sleep(6)
    shot(who+"-1-karsilama")
    tap("Menüyü aç"); shot(who+"-2-menu")
    tap("Gökkuşağı",3); shot(who+"-3-sohbet")
    tap("Menüyü aç"); tap("En uzun",3); shot(who+"-4-kod")
    tap("Menüyü aç"); tap("Modeller",3); shot(who+"-5-modeller"); tap("Kapat")
    tap("Menüyü aç"); tap("Sohbeti sil, Şiir"); shot(who+"-6-pencere"); tap("Vazgeç")
    sh("settings put system font_scale 1.3"); time.sleep(5); shot(who+"-7-buyuk-yazi"); sh("settings put system font_scale 1.0"); time.sleep(3)
    print(who,"COKME:",sh("logcat -d -b crash"))
