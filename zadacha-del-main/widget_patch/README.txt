IShlar ilovasi: vidjet + yangi logotip
=====================================
1) Bu papkani repo ildiziga "widget_patch" nomi bilan qo'ying.
2) index.html ni (veb fayllaringiz turgan joyda: odatda www/ yoki dist/) shu yangisi bilan almashtiring.
3) APK yig'ishdan OLDIN (npx cap sync android dan keyin) ishga tushiring:
       python3 widget_patch/apply_widget.py
   GitHub Actions bo'lsa, workflow ga shu qadamni qo'shing:
       - run: python3 widget_patch/apply_widget.py
4) Telefonda: bosh ekranni uzoq bosing -> Vidjetlar -> "Ishlar" -> qo'ying.
