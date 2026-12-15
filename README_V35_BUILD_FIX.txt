V35 build fix

Sorun:
app/src/main/java/com/example/gymbuddy/ui/theme/WorkoutSummaryActivity.kt içinde eski/bozuk WorkoutSummaryActivity kalmış.
Bu dosya hem doğru WorkoutSummaryActivity ile redeclaration yapıyor hem de eski fonksiyon imzaları yüzünden unresolved reference hatası çıkarıyordu.

Çözüm:
- Doğru activity: app/src/main/java/com/example/gymbuddy/WorkoutSummaryActivity.kt
- ui/theme altındaki eski dosya nötrlendi/boşaltıldı.

Zip'i proje köküne çıkarıp dosyaların üzerine yazdır.
Sonra Build > Clean Project ve Build > Rebuild Project yap.
