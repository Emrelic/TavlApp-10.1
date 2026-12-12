# TavlApp kontrol listesi (Antigravity için)

Dal: `katlama-kilidi-ve-istatistik`. Görevin **kontrol etmek ve rapor yazmak**; kodu değiştirme, commit/push yapma.

## Kurallar

- Testleri yalnızca **emülatörde** çalıştır. Gerçek telefonda çalıştırma.
- Telefondaki uygulamayı kaldırma, verisini silme. Oyun geçmişi silinir.
- Depo herkese açık. Anahtar, parola, `google-services` gibi dosyaları ekleme.

## 1. Otomatik testler

```
./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

İkinci komuttan önce `adb devices` listesinde sadece emülatör olmalı. `connectedDebugAndroidTest` iş bitince uygulamayı cihazdan kaldırır.

## 2. Elle denenecekler

Her satır için GEÇTİ / KALDI yaz; kaldıysa adımları ve ekran görüntüsünü ekle.

### Katlama
- [ ] KATLA'ya basılınca cevap (KABUL / PES / İPTAL) verilmeden zar atılamıyor, puan yazılamıyor, ekran kapatılamıyor.
- [ ] İPTAL küpü eski değerine ve eski sahibine döndürüyor.
- [ ] PES edilince puan, katlamadan önceki küp değeri kadar yazılıyor.
- [ ] Crawford elinde KATLA kapalı, sonraki elde açık.

### Tekli maç zar setleri
- [ ] 5 puanlık, zar atıcısı açık Modern maçta "Zar Setleri" listesinde 9 oyun var.
- [ ] Zar ekranını kapatıp "Zar At" ile dönünce açılış tekrarlanmıyor, oyun kaldığı yerden sürüyor.
- [ ] Sırası olmayan oyuncu basınca zar atılmıyor, uyarı çıkıyor.
- [ ] Geri Al ile önceki ele dönünce o elin zarları kaldığı yerden sürüyor.
- [ ] Geleneksel modda da aynı düzen çalışıyor.

### İleriki zarlar
- [ ] Pes sonrası soru çıkıyor. "Hayır" deyince sonuç hemen yazılıyor.
- [ ] "Evet" deyince zarlar açılıyor; kapatınca puan yalnızca bir kez yazılıyor.
- [ ] Bakılan zarlar istatistiğe eklenmiyor.
- [ ] Tekli maçta, rövanşta ve taraf değiştirilmişken doğru oyuncunun zarları geliyor.

### Rövanş
- [ ] İkinci turda aynı zarlar karşı oyuncuya geliyor.
- [ ] Süre bitince rakip 1 puan alıyor (küp 2 olsa bile).

### Geçmiş
- [ ] Parti adı "Mustafa-Emre 12 Aralık 2026 partisi" biçiminde görünüyor; uzun isimlerde ekran bozulmuyor.
- [ ] Maç detayında her elde kimin kaç zar kullandığı yazıyor.
- [ ] Geri alınan el geçmişte ve istatistikte kalmıyor.
- [ ] Pes edilen el doğru kazanana yazılıyor.

## 3. Kodda bakılacak yerler

- `DatabaseHelper.kt`: sürüm 11 → 12 → 13 geçişi; hiçbir tablo silinmemeli.
- `SimpleIntegratedScreen.kt`: `takeNextDice`, `rollLocked`, kaldığı yerden devam.
- `MatchDiceGame.kt`: `upcomingDice`, katlayan zarını atmış ama oynamamışsa.
- `DiceActivity.kt` / `GameScoreActivity.kt`: pes sonucu iki kez yazılabilir mi?

## Rapor

Bulguları önem sırasıyla yaz: ne oldu, nasıl tekrarlanır, hangi dosya ve satır. Emin olmadığını ayrıca belirt.
