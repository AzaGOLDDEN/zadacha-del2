#!/usr/bin/env python3
"""
Android loyihasiga vidjet va yangi logotipni qo'shadi.

Ishlatish (repo ildizidan):
    python3 widget_patch/apply_widget.py            # android/ papkasini o'zi topadi
    python3 widget_patch/apply_widget.py path/to/android

Skript qayta ishga tushirilsa ham xavfsiz (idempotent).
`npx cap add android` / `npx cap sync` dan KEYIN ishga tushiring.
"""
import os, re, shutil, sys

HERE = os.path.dirname(os.path.abspath(__file__))
OVERLAY = os.path.join(HERE, "overlay")
PKG = "uz.ishlar.widget"

def find_android(arg):
    if arg: return arg
    for p in ("android", "."):
        if os.path.isdir(os.path.join(p, "app", "src", "main")): return p
    sys.exit("android/ papkasi topilmadi. Yo'lni argument sifatida bering.")

def read(p):
    with open(p, encoding="utf-8") as f: return f.read()
def write(p, s):
    with open(p, "w", encoding="utf-8") as f: f.write(s)

def get_namespace(root, manifest):
    for g in ("build.gradle", "build.gradle.kts"):
        gp = os.path.join(root, "app", g)
        if os.path.exists(gp):
            t = read(gp)
            for key in ("namespace", "applicationId"):
                m = re.search(key + r'\s*=?\s*["\']([\w.]+)["\']', t)
                if m: return m.group(1)
    m = re.search(r'package="([\w.]+)"', read(manifest))
    if m: return m.group(1)
    sys.exit("Paket nomi (namespace) topilmadi.")

def patch_manifest(manifest):
    s = read(manifest)
    if "TaskWidgetProvider" in s:
        print("  manifest: allaqachon qo'shilgan"); return
    block = f'''
        <receiver android:name="{PKG}.TaskWidgetProvider" android:exported="true">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data android:name="android.appwidget.provider" android:resource="@xml/task_widget_info" />
        </receiver>
        <service android:name="{PKG}.TaskWidgetService"
            android:permission="android.permission.BIND_REMOTEVIEWS"
            android:exported="false" />
'''
    s = s.replace("</application>", block + "    </application>", 1)
    write(manifest, s); print("  manifest: receiver va service qo'shildi")

def patch_main_activity(java_root):
    target = None
    for dp, _, fs in os.walk(java_root):
        for f in fs:
            if f in ("MainActivity.java", "MainActivity.kt"):
                target = os.path.join(dp, f)
    if not target:
        print("  !! MainActivity topilmadi - README dagi qo'lda qadamni bajaring"); return
    s = read(target)
    if "AndroidWidget" in s:
        print("  MainActivity: allaqachon qo'shilgan"); return
    if target.endswith(".kt"):
        print(f"  !! {target} Kotlin. Qo'lda qo'shing:\n"
              f'     override fun onCreate(b: Bundle?) {{ super.onCreate(b); '
              f'bridge.webView.addJavascriptInterface({PKG}.WidgetBridge(this), "AndroidWidget") }}')
        return
    line = f'getBridge().getWebView().addJavascriptInterface(new {PKG}.WidgetBridge(this), "AndroidWidget");'
    m = re.search(r'(super\.onCreate\([^;]*\);)', s)
    if m:                                           # onCreate bor
        s = s.replace(m.group(1), m.group(1) + "\n        " + line, 1)
    else:                                           # onCreate yo'q
        body = ('\n    @Override\n    public void onCreate(android.os.Bundle savedInstanceState) {\n'
                '        super.onCreate(savedInstanceState);\n        ' + line + '\n    }\n')
        s, n = re.subn(r'(class\s+MainActivity\s+extends\s+\w+\s*\{)\s*\}', r'\1' + body.replace('\\', '\\\\') + '}', s, 1)
        if not n:
            s, n = re.subn(r'(class\s+MainActivity\s+extends\s+\w+\s*\{)', r'\1' + body.replace('\\', '\\\\'), s, 1)
        if not n: print("  !! MainActivity formati nostandart, qo'lda qo'shing"); return
    write(target, s); print(f"  MainActivity: ko'prik ulandi ({os.path.relpath(target)})")

def main():
    root = find_android(sys.argv[1] if len(sys.argv) > 1 else None)
    main_dir = os.path.join(root, "app", "src", "main")
    manifest = os.path.join(main_dir, "AndroidManifest.xml")
    ns = get_namespace(root, manifest)
    print(f"Android loyiha: {root}   namespace: {ns}")

    # 1) resurslar (logotip + vidjet)
    shutil.copytree(os.path.join(OVERLAY, "res"), os.path.join(main_dir, "res"), dirs_exist_ok=True)
    # eski .webp ikonkalar yangisini bosib qolmasin
    for dp, _, fs in os.walk(os.path.join(main_dir, "res")):
        if os.path.basename(dp).startswith("mipmap"):
            for f in fs:
                if f.startswith("ic_launcher") and f.endswith(".webp"):
                    os.remove(os.path.join(dp, f))
    print("  resurslar: logotip va vidjet maketlari nusxalandi")

    # 2) Java
    jdir = os.path.join(main_dir, "java", *PKG.split("."))
    os.makedirs(jdir, exist_ok=True)
    for f in os.listdir(os.path.join(OVERLAY, "java")):
        write(os.path.join(jdir, f), read(os.path.join(OVERLAY, "java", f)).replace("__NS__", ns))
    print("  java: vidjet klasslari yozildi")

    patch_manifest(manifest)
    patch_main_activity(os.path.join(main_dir, "java"))
    print("Tayyor.")

main()
