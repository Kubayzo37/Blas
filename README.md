# Kubo Blok

Jednoduchý časovač blokace telefonu.

- Nastav čas **od–do** (třeba 7:00–7:01 nebo 21:50–22:00) a dny. Pátek, sobota a neděle jsou ve výchozím nastavení vypnuté.
- Nebo zablokuj hned na 1 / 10 / 30 / 60 minut.
- Během blokace: telefon se zamkne (Device Admin `lockNow`), po odemčení se ukáže blokovací obrazovka s odpočtem a telefon se znovu zamkne, otevření jiné aplikace telefon vrátí na blokovací obrazovku a znovu zamkne (hlídání přes přístup k používání aplikací, bez přístupnosti). Nouzový hovor jde vždy.
- Restart telefonu blokaci nezruší (pokračuje po zapnutí). Odinstalovat nejde, dokud se nevypne správce zařízení.

## Limity (poctivě)
Úplně neobejitelné to na vlastním telefonu není: nouzový režim, tovární nastavení, ADB z počítače nebo vypnutí oprávnění mimo blokaci to umí zrušit. Bez zapnutého správce zařízení appka telefon nezamkne.

## Sestavení
Push do GitHubu spustí `.github/workflows/build.yml`, APK je v artefaktu `KuboBlok-APK`.

