# Catatan Diskusi — Mod Titan Kolosal 60M (Forge 1.7.10)

## Permintaan user
- Mod Titan Kolosal untuk Minecraft Forge 1.7.10
- **Ringan** (tidak bikin lag), **texture bagus**, dan **ada ledakan saat berubah (transformasi)**

## Kondisi awal repo
- Repo: `rahma450450-ops/titan-kolosal-60m-1-7-10`, branch kerja: `claude/mod-titan-kolosal-q2pz8n`
- Seluruh mod sebelumnya di-generate inline dari `.github/workflows/build.yml` (Python di dalam YAML)
- Build CI pakai ForgeGradle 1.2 (fork anatawa12), Gradle 5.6.4, JDK 8 — run terakhir di `main` SUKSES
- Container Claude tidak bisa akses maven.minecraftforge.net → build diverifikasi lewat GitHub Actions

## Penyebab lag di versi lama (yang diperbaiki)
- Hitbox 16x60 + pathfinding vanilla → PathFinder cek ±17x61x17 blok per node (sangat berat)
- Cek air/lava tiap tick di seluruh hitbox (~15.000 blok/tick)
- Partikel vanilla banyak tiap tick, petir + ledakan power 12 + api
- Stomp menghancurkan 13x13x4 blok tiap 36 tick
- Texture 512x512 berupa noise yang tidak pas dengan UV model

## Rencana / desain versi baru
- Source code ditaruh sebagai file asli di repo (bukan di YAML), workflow cuma build
- Gerak titan custom: noClip + "menapak" ke permukaan tanah (heightmap), tanpa pathfinding
- AI custom sederhana: cari target → putar badan → jalan lurus → ayunan tangan AoE
- Partikel uap custom (sistem sendiri, batch render, tekstur asap halus), hormati setting partikel
- Suara pakai suara vanilla (jar lebih ringan, tanpa .ogg)
- Model baru ~17 kotak, texture 512x512 dilukis per-sisi sesuai UV (otot, gigi, mata, tulang rusuk)
- Lapisan mata menyala (glow) saat transformasi/uap
- **Ledakan transformasi**: petir visual + ledakan + gelombang kejut uap + kolom api + kawah (config)
  - Titan "tumbuh" dari kecil ke 60m setelah ledakan
- Item:
  1. Kristal Pemanggil Titan → titan liar (muncul 28 blok di depan pemain)
  2. Serum Titan → **pemain berubah jadi Titan Kolosal** (naik di kepala, WASD jalan,
     klik kiri pukul, klik kanan uap panas, Shift keluar → titan menguap)
  3. Pedang ODM → dash, bonus damage tengkuk (nape)
- Tengkuk (nape) = titik lemah (x5, x8 dengan pedang ODM); tubuh lain damage x0.45
- Config Forge: HP, damage, radius ledakan/kawah, injak blok, jumlah partikel
- Command `/titankolosal`

## Struktur file (versi 2.0.0)
- `src/main/java/com/titan/kolosal/`
  - `TitanKolosalMod.java` (registrasi item/entity/resep/packet), `TitanConfig.java`, `TitanEvents.java`
  - `entity/EntityTitanKolosal.java` — inti: gerak ringan, AI, ledakan, kawah, tengkuk, mode ditunggangi
  - `client/model/ModelTitanKolosal.java` — model 62 unit (=60 blok), texture 128x128 unit @4px
  - `client/render/RenderTitanKolosal.java` — skala, tumbang saat mati, lapisan glow mata
  - `client/fx/TitanFX.java` — sistem partikel uap/api kustom (batch render)
  - `client/ClientEvents.java` — klik serang tengkuk (raytrace kustom), kontrol titan, kamera F5 jauh
  - `proxy/ClientProxy.java` — efek ledakan transformasi, debu injakan, uap
  - `network/PacketTitan.java`, `command/CommandSummonTitan.java`, `item/*`
- `tools/generate_assets.py` — generator texture (hasil PNG sudah di-commit)
- `.github/workflows/build.yml` — sekarang hanya build (JDK 8 + Gradle 5.6.4)

## Kontrol saat jadi titan
WASD jalan | klik kiri pukul | klik kanan uap panas | Shift keluar (titan menguap) | F5 kamera jauh

## Status
- [x] Tulis source Java + aset (texture dicek lewat preview 3D)
- [x] Push & build GitHub Actions SUKSES (run 47621382281). Sempat gagal 1x: getFlag/setFlag bentrok dengan Entity → diganti getTitanFlag/setTitanFlag
- [ ] Download JAR: https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/actions/runs/47621382281 (bagian Artifacts) → artifact `TitanKolosal60M-1.7.10-JAR`
- [ ] User tes in-game, kasih feedback (kecepatan, damage, ukuran ledakan, dll)

---

# Addon Nuklir 1.7.10 (mod kedua, satu JAR)

## Permintaan user
Urutan efek yang diminta:
1. **Bola api raksasa**
2. **Gelombang kejut** yang mematikan elektronik (EMP)
3. **Gelombang api** yang menghancurkan apa pun yang dilewati, kecepatan **8 km/jam**
4. **Awan jamur**
5. **Radiasi panas**

## Konversi kecepatan
8 km/jam = 2,222 m/detik = **0,111 blok/tick**. Radius 70 blok ditempuh ~31 detik.
Lambat = dramatis DAN ringan (kerusakan tersebar ke ratusan tick, bukan sekaligus).

## Kunci supaya RINGAN (masalah utama mod nuklir = lag saat meledak)
- Radius 70 = 4,2 juta blok kalau diproses sebagai bola. Tidak mungkin sekaligus.
- **Solusi: sapuan per kolom.** Tiap kolom (x,z) diproses **tepat sekali** saat gelombang
  melewatinya, langsung dari atas ke bawah. Total kerja = jumlah kolom (±15.400), bukan volume.
- Urutan kolom di-**sort sekali** saat meledak (key = jarak di bit atas → `Arrays.sort`),
  tiap tick tinggal maju pointer. Tanpa scan ulang area.
- **Budget blok per tick** (default 6000) → server tidak pernah nge-freeze walau radius besar.
- Pakai `world.setBlock(...,2)` = kirim ke client tanpa neighbor update (Forge membatch
  jadi multi-block-change / full chunk packet otomatis).
- Kolom di chunk yang belum dimuat dilewati (nuklir tidak memaksa load chunk).
- EMP jalan **per chunk** (bukan per blok), lewati chunk-section kosong.
- Partikel: sistem batch sendiri (`NukeFX`), 1 draw call, ikut setting partikel Minecraft.

## Desain efek
| Fase | Isi |
|---|---|
| Kilatan | layar putih + suara, jarak jauh |
| Bola api | bola additive membesar cepat (2,5 blok/tick) sampai radius 22, menguapkan semua |
| Radiasi panas | semua entity dalam garis pandang terbakar + damage 1/d² |
| Gelombang kejut / EMP | kubah transparan, jalan 8x lebih cepat, radius 2,5x, merusak redstone/mesin |
| Gelombang api | front 8 km/jam, meratakan yang dilewati, kawah di tengah, api tersisa |
| Awan jamur | batang naik + topi torus menggulung, dari partikel |
| Fallout | zona radiasi 5 menit: damage tembus armor + wither/lemas/mual |

## Isi mod
- Block **Bom Nuklir** (redstone / flint & steel / detonator, dengan sumbu mundur)
- Item **Detonator** (ledakkan semua bom dalam 64 blok)
- Entity `EntityNukePrimed` (hitung mundur) dan `EntityNukeBlast` (otak semua efek)
- Command `/nuklir [radius]`
- Config: kecepatan km/jam, radius, kawah, EMP, fallout, jumlah partikel, budget blok/tick

## Status addon nuklir
- [x] Kode + aset selesai, build GitHub Actions SUKSES (run 47646357596)
- Error yang sempat muncul: `canBeAttackedWithItem` tidak ada di Entity 1.7.10 -> dihapus
- Bug yang ketangkap sebelum build: pack jarak cuma 14 bit (maks 255 blok), radius EMP bisa 480 -> dinaikkan 20 bit
- Bug yang ketangkap sebelum build: detonator awalnya scan 1,6 juta blok -> diganti TileEntity penanda
- [ ] User tes in-game: cek FPS/TPS saat meledak, apakah 8 km/jam kecepatannya pas,
      radius 70 cukup besar atau mau dinaikkan, EMP perlu nambah blok mod lain atau tidak
- Download JAR: https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/actions (artifact TitanKolosal60M-1.7.10-JAR)

---

# Update 3 — Awan tebal, timer ledak, badai api tebal + getaran, Titan Rod Reis

Permintaan user (verbatim):
> Update / Awan jamur kurang tebal gua mau kasih tebel / Dan bisa atur waktu ledak
> 10s-30s-1menit-3-menit / Gitu / Gelombang badai api harus tebal bng ada getaran dikit lah /
> Dan tambahkan titan rod reis / 40m merankah dan berdiri 120m

## 1. Awan jamur lebih tebal
- `NukeFX.MAX` 2600 -> **4200** partikel.
- Batang jamur dibuat **3 lapis** (`layer = i % 3`), radius 0,10–0,95 x radius bola api,
  13 partikel/tick saat muda, 4 saat tua, umur 110–200 tick.
- Topi jamur: `kind = i % 4`. kind 3 = cincin kerah (collar) di bawah topi,
  kind 0–2 isi kubah pakai `rr = capR * sqrt(u)` biar rata (bukan numpuk di tengah),
  umur 220–390 tick, alpha 0,80.
- Config baru `performa.cloudDensity` (default 1.0) -> pengali jumlah partikel,
  turunkan kalau FPS drop, naikkan kalau mau lebih pekat lagi.

## 2. Timer ledak 10s / 30s / 1 menit / 3 menit
- `NuklirConfig.fuseTicks` (angka tunggal) diganti **`fuseOptions = {10, 30, 60, 180}` detik**
  di key config `ledakan.fuseOptionsSeconds` (boleh diubah/ditambah user).
- **Metadata blok = index timer.** Klik kanan blok (tangan kosong) = ganti timer,
  muncul chat "Waktu ledak: 3 menit". Klik pakai flint & steel / detonator = nyalakan.
- `damageDropped(int) -> 0` supaya di-drop tetap satu item.
- `ItemBlockNuke` baru: tooltip daftar pilihan timer.

## 3. Badai api lebih tebal + getaran kamera
- Gelombang api sekarang dispawn dalam **pita (band)**, bukan satu garis:
  `band = wave - rnd * max(6, wave * 0.18)` -> dindingnya punya ketebalan.
- `kind = i % 5`: 3 api, 1 asap kanopi di atas, 1 debu di bawah -> tembok api bertingkat.
- **`com/modfx/CameraShake.java`** (dipakai 2 mod):
  - Forge 1.7.10 TIDAK punya `EntityViewRenderEvent.CameraSetup` (ini error build #47649392116).
  - Solusi: geser `rotationPitch/Yaw` + `prevRotationPitch/Yaw` di `RenderTickEvent` fase START,
    lalu dikembalikan di fase END. `restore()` jalan duluan tanpa syarat tiap render tick
    jadi offset tidak pernah menumpuk dan aim pemain tidak rusak.
  - `addAt(x,y,z,kekuatan,jangkauan,peluruhan)` = getaran yang melemah menurut jarak.
  - Saat detonasi 1.1F, saat front api dalam 45 blok dari pemain getar terus.
  - Config `performa.cameraShake` untuk mematikan.

## 4. Titan Rod Reis (merangkak 40 m / berdiri 120 m)
File baru:
- `entity/ITitanBody.java` — interface `getPartBoxes()` + `canPlayerReach()`.
  `EntityTitanKolosal` dan `EntityTitanRodReis` sama-sama pakai, jadi raytrace di
  `ClientEvents` dan `PacketTitan` cukup satu jalur (`instanceof ITitanBody`, jangkauan 140).
- `entity/EntityTitanRodReis.java` — HP 6000, damage 26, 9 part box, **nape = index 5**.
  DataWatcher: 16 flag, 17 stand(x100), 18 gigit, 19 hantam.
  `PARTS_CRAWL` dan `PARTS_STAND` di-lerp pakai `standFactor()` jadi hitbox ikut berubah pose.
- `client/model/ModelTitanRodReis.java` — tulang punggung berantai hips→s1..s5→neck→head→jaw.
  Satu model, dua pose, di-lerp. 1 unit model = 1 blok (`BASE_SCALE 16`).
- `client/render/RenderTitanRodReis.java` — pass glow additive + `rotateCorpse` rebah 70 derajat.
- `item/ItemRodReisSpawner.java` — spawn 40 blok di depan. Resep: tulang + ghast tear + nether star.

### Angka pose (hasil verifikasi preview 3D Python, bukan tebakan)
| | Sudut tiap sendi (rad) | Hasil |
|---|---|---|
| MERANGKAK | s1..s5 = 0.70/0.60/0.40/0.20/0.05, neck -0.10, head -0.60 | puncak punggung **~40 blok**, kepala + rahang nempel tanah di depan, tangan menjulur ke depan sebagai penarik, kaki terseret ke belakang |
| BERDIRI | 0.10/0.06/0.04/0.02/-0.04/-0.06/-0.12 | ujung kepala **121 blok**, telapak kaki pas di tanah |

- `HIP_CRAWL = 8`, `HIP_STAND = 33`.
- Jarak antar ruas tulang punggung 13 (box tinggi 15) -> tumpang tindih 2 blok, tidak ada celah.
  Awalnya 14 dan tinggi berdiri jadi 127 blok (kelebihan 7) -> dirapatkan.
- `getEyeHeight() = 12 + 102 * standFactor()`.
- `crushAhead()` meremukkan blok di depan (maju 50..96, samping ±16, budget 1100 ops/tick).
- Event entity: `EV_BITE 50`, `EV_SLAM 51`, `EV_DRAG 52`, `EV_RISE 53` -> partikel + getaran
  di `ClientProxy.onRodReisEvent` (slam = shake 1.0F radius 220 + 90 debu + 30 uap).
- Config baru section `rodreis`: `rodReisHealth 6000`, `rodReisDamage 26`, `rodReisSpeed 0.22`,
  `rodReisSlamRadius 30`, `rodReisStandCooldown 420`.

### Tekstur
- `tools/generate_assets.py` ditambah `ROD_BOXES` (atlas 256x256), `check_rod_layout()`
  (assert tidak ada UV yang tumpang tindih / keluar atlas), `rod_face()`, `rod_glow()`.
- **Penting:** saat merangkak, face `"back"` yang menghadap langit -> di situ ridge tulang
  punggung + retakan menyala digambar. Berlian nape di `neck`/`back`.
- Hasil: `titan_rodreis.png` 666 KB, `titan_rodreis_glow.png` 5,8 KB.

## Error yang sudah diperbaiki di update ini
1. Build #47649392116: `cannot find symbol: class CameraSetup` -> CameraShake ditulis ulang pakai RenderTickEvent.
2. `ModelTitanRodReis` punya baris placeholder `hips = box(...)` memanggil method yang tidak ada -> dihapus.
3. `generate_assets.py` NameError `build_rodreis` -> blok `if __name__ == "__main__"` nyangkut di tengah file, dipindah ke paling bawah.
4. Pose awal salah: merangkak puncaknya 48 blok (harusnya 40) dan berdiri 127 blok (harusnya 120) -> sudut & jarak ruas dihitung ulang.

## Status
- [x] Semua kode + aset ada di disk, pose diverifikasi lewat render 3D
- [x] Build GitHub Actions **SUKSES** (run 47651313611 commit 5bf11da, lalu commit 9e8be7c juga sukses)
- [ ] User tes in-game: cek apakah tinggi 40/120 terasa pas, awan jamur sudah cukup tebal,
      getaran kamera kekencengan atau kurang, timer ledak jalan semua

## Download JAR
https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/actions
-> run terbaru -> artifact **TitanKolosal60M-1.7.10-JAR**
Satu JAR berisi 2 mod: `titankolosal` (Titan Kolosal 60 m + Titan Rod Reis) dan `nuklir`.

---

# Update 4 — Nuke 3 km + visual tebal, Rod Reis melayang, langkah titan getar + uap panas

Permintaan user (verbatim):
> perbaiki nuke harus tebal visual nya jarak ledakan 3km
> Perbaiki titan rodreis mya melayang
> Setiap lamgkah titan ads getaran dan asap panas contoh Rodreis panas jika mendekat

(Catatan: user memanggil skill `unreal-skill`, tapi itu skill Unreal Engine dan tidak cocok di sini. Permintaannya dikerjakan langsung di mod.)

## A. Rod Reis melayang — PENYEBAB & FIX
- `RenderLiving` vanilla selalu `glTranslatef(0, -1.5078125, 0)` karena model vanilla menapak di y = 24 px.
- Model Rod Reis menapak di y = 0, dan renderernya men-scale 16x di `preRenderCallback`
  -> geseran 1,5 ikut jadi 24 blok -> titan melayang ~24 blok.
- Fix: `preRenderCallback` setelah `glScalef(16)` tambah `glTranslatef(0, 1.5078125F, 0)` (membatalkan geseran).
- Titan Kolosal TIDAK kena: modelnya pakai konvensi vanilla (kaki di y=24).

## B. Langkah titan: getaran + uap panas
- Titan Kolosal: tiap `EV_STOMP_L/R` -> `CameraShake.addAt(kaki, 0.42, 150 blok)` + 12 kepulan uap panas di telapak.
- Rod Reis: tiap `EV_DRAG` (satu tarikan tangan, kiri-kanan bergantian) -> getaran 0.36 radius 170 di posisi tangan + 18 uap panas.
- Kalau kita sendiri yang jadi titan, getarannya dikurangi jadi 45%.
- `hotSteam()` = uap putih kekuningan yang naik cepat + bara kecil menyala.
- Config `performance.stepShake`.

## C. Rod Reis panas kalau didekati
- Server, tiap 10 tick: entity dalam `heatRadius` (24 blok) dari KULITNYA (jarak ke part box terdekat, bukan ke pusat).
  `f = 1 - jarak/24`, damage `0.5 + heatDamage*0.5*f²` (heatDamage 5/detik), terbakar kalau f > 0.4.
- DamageSource baru `titanHeat` (fire damage -> Potion Fire Resistance melindungi). Titan lain kebal.
- Tiap detik 14 percobaan menyulut api di daun/kayu/rumput dekat badannya (ikut mobGriefing, config `igniteBlocks`).
- Client: uap panas naik dari tanah di sekeliling badan; layar membara oranye (vignette + rona, berdenyut) makin pekat makin dekat.
- Config section `rodreis`: `heatRadius`, `heatDamage`, `igniteBlocks`.
- Error build saat itu: `@Override` nyasar di atas field `rodReisLeft` -> diperbaiki. Build sukses (run 47711846595).

## D. Nuke 3 km — kenapa tidak bisa cuma ganti angka
| Masalah di radius 3000 | Solusi |
|---|---|
| Array kolom tersortir = 28 juta long (~226 MB), pack dx cuma ±512 | `RingWalker`: cincin demi cincin, memori 1 cincin (~19 ribu titik). Diuji: radius 0..300 sama persis dengan brute force, 28 juta kolom = 221 ms |
| Entity hanya dikirim ke pemain dalam jarak pandang (~150 blok) | `PacketNukeState` (SimpleNetworkWrapper channel `nuklir`) ke semua pemain dalam `max(1500, 3x radius)` tiap 10 tick; client meneruskan sendiri di antaranya |
| Far plane kamera ~2x render distance -> awan terpotong | `FarClip`: `GL_DEPTH_CLAMP` (proyeksi tidak diubah, jadi gunung tetap menutupi awan; yang di luar far plane dijepit ke kedalaman terjauh). Fallback tanpa depth clamp: far plane proyeksi dijauhkan |
| Chunk pusat unload kalau pemain jauh -> ledakan berhenti | `ForgeChunkManager` tiket ENTITY 5x5 chunk di pusat, dilepas saat selesai |
| `getEntitiesWithinAABB` kotak 6x6 km = 140 ribu chunk per cek | Loop `loadedEntityList` |
| Rumah cuma kehilangan atap (ground = blok solid teratas) | `findTerrain`: cari tanah alami dulu, semua di atasnya diratakan sesuai kekuatan |
| Kolom di chunk tak dimuat | dilewati gratis (tidak memuat/menggenerate chunk). **Kerusakan blok hanya di chunk yang dimuat** |

Angka bawaan baru (kunci config lama dibuang otomatis supaya nilai 3 km berlaku):
- `radiusKehancuranBlok` 3000 (maks 4000)
- `bolaApiPersenRadius` 0.12 -> bola api 360 blok
- `kawahPersenRadius` 0.06 -> kawah 180 blok, `kawahKedalamanBlok` 28
- `bolaApiKecepatan` 8 blok/tick
- Gelombang api tetap **8 km/jam** -> 3 km butuh ~22,5 menit (permintaan awal user)
- EMP 2,5x = 7,5 km, radiasi panas 1,6x = 4,8 km

## E. Visual nuke lebih tebal
- Awan dibagi kolam terpisah: `MAX_CLOUD 3800` + `MAX_GROUND 2800` -> awan raksasa tidak menghabiskan jatah dinding api.
- Semua dimensi awan ikut skala `S = bolaApi/22` (3 km ~16x); kecepatan & umur partikel x `sqrt(S)`.
  Puncak awan `fireR*0.8 + min(R*1.9, 400 + R*0.75)` -> ~2900 blok untuk 3 km; topi s/d 3,5x bola api (~1260 blok).
- **Base surge** baru: rok debu tebal menggelinding keluar di kaki batang jamur.
- **Dinding api hanya di busur yang terlihat pemain** (`arcSpan`): keliling 19 km tidak disebar rata lagi -> jauh lebih rapat.
  Dekat (<=200 blok): 48/tick, lidah api setinggi 12, pilar api 10-25, kanopi asap hitam 8-32, debu.
  Jauh (<=2,6 km): dinding api + asap raksasa di cakrawala, kelihatan mendekat.
- Bola api 3 kulit berlapis. Haze: awan berkilometer jauhnya memudar ke warna langit.
- **Dentuman datang telat sesuai kecepatan suara** (343 m/s -> 3 km ~9 detik) + getaran gelombang tekanan saat itu.
- Suara api + gemuruh saat dinding api mendekat.

## F. Verifikasi visual nuke (simulasi Python yang meniru persis sistem partikelnya)
Skrip: menjalankan rumus spawn/fisika yang sama tick demi tick, dirender dari 3 km dan 15 km.
Hasil percobaan pertama -> 2 masalah nyata (ternyata juga ada di nuke kecil versi lama):
1. **Kolam awan penuh di detik ke-10** (3787/3800) -> partikel baru ditolak acak, batang & topi menipis.
   Fix: laju spawn dibagi `sqrt(skala)` (umur partikel dikali `sqrt(skala)`), jumlah stabil ~2700 di bawah batas.
2. **Topi melebar ~4 km dan bolong**: dorongan keluar `pull -0.014` dengan drag 0.978 = kecepatan terminal
   2,5 blok/tick x umur 1500 tick. Fix: `-0.0016` (topi), `-0.0010` (kerah).
3. Topi tercoreng vertikal (gumpalan tinggi): partikel topi tidak lagi naik terus (lift 0), sebaran vertikal
   lebih tipis, umur lebih pendek supaya menempel di puncak yang sedang naik. Batang dibuat lebih gemuk.
Hasil akhir dari 15 km di detik ke-100: jamur klasik (topi lebar pipih + batang + rok debu).

## Status update 4
- [x] Titan (A, B, C): build sukses (run 47711846595)
- [x] Nuke 3 km (D, E) versi pertama: build sukses (run 47712467906)
- [x] Perbaikan bentuk awan (F): build sukses (run 47712909107, commit 398ff7d)
- [ ] User tes in-game: FPS saat awan jamur penuh (kalau berat turunkan `cloudDensity`), apakah Rod Reis
      sudah menapak, apakah panasnya kekencengan, apakah getaran langkah pas

## Download (update 4)
https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/actions/runs/47712909107
-> scroll paling bawah -> Artifacts -> TitanKolosal60M-1.7.10-JAR (harus login GitHub, buka di browser/desktop site)

## Catatan penting untuk user
- **Hapus atau biarkan config lama** — kunci radius lama dibuang otomatis, jadi nilai 3 km langsung berlaku.
- Kerusakan blok hanya di chunk yang dimuat. Visual (awan, dinding api) tetap kelihatan sampai ~9 km.
- Gelombang api 8 km/jam -> ke tepi 3 km butuh ~22 menit (sesuai permintaan awal). Bisa dinaikkan di `waveSpeedKmh`.
- Belum ada yang dites di game sungguhan; build lolos kompilasi, bentuk awan dicek lewat simulasi.


---

# Update 5 — Nuke 100 m berlubang, awan jamur 800 m, detonator jangkauan sangat jauh

Permintaan user (verbatim):
> Jelek nuklir mya aku mau liat awan jamur malah terlalu tinggi sama ledakan di kurangi buat lebih berlubang 100m aja jgan luas
> Kurangi dikit bng awan jamur tinggi 800m
> Buat lebih luas jangkauan tombol nuklir biar jauh sangat bisa

Tafsiran yang dipakai (bilang kalau salah):
- "100 m berlubang" = radius ledakan 100 m, dengan LUBANG kawah besar dan dalam (radius 60, lebar 120 m, dalam 40 blok di tengah).
- "tombol nuklir" = item Detonator.

## Perubahan
| | Sebelum | Sesudah |
|---|---|---|
| Radius ledakan | 3000 | **100** (`radiusLedakanBlok`) |
| Lubang kawah | 6% radius, dalam 28 | **60% radius (lebar 120 m), dalam 40** (`lubangPersenRadius`, `lubangKedalamanBlok`) |
| Tinggi awan jamur | ikut radius (~2900) | **800**, terpisah dari radius (`tinggiAwanJamurBlok`) |
| Detonator | 64 blok, cuma bom di chunk dimuat | **1.000.000 blok (seluruh dimensi)** (`jangkauanDetonatorBlok`) |
| Jangkauan visual | max(1500, 3x radius) | max(12000, 3x radius) — awan kelihatan walau diledakkan dari jauh |
| Kilatan / dentuman | ikut radius | minimal 5 km |

Kunci config lama (`radiusKehancuranBlok`, `kawahPersenRadius`, `kawahKedalamanBlok`) dibuang otomatis -> nilai baru langsung berlaku.

## Awan 800 m tidak tergantung radius
- Ukuran awan diambil dari tingginya: `cloudR = tinggi / 8,1` (rasio bentuk yang sudah diverifikasi di update 4) -> 800 m = ~99 blok.
- Bola api yang terlihat = max(bola api perusak, cloudR x 0,55) supaya sebanding dengan awannya.
- Paket `PacketNukeState` ditambah field `cloudH`.
- Simulasi: puncak 800 tercapai ~25 detik; dari 1,5 km awan jamur utuh masuk layar.

## Detonator sangat jauh
- `NukeBombRegistry` (WorldSavedData per dimensi, "nuklir_bombs"): posisi semua bom.
  Dicatat saat blok dipasang (`onBlockAdded`) dan saat TileEntity dimuat (`validate`, jadi bom lama ikut tercatat);
  dihapus di `breakBlock`. Pack posisi diuji sampai batas dunia +-30 juta.
- Detonator: gabungan daftar tersimpan + TileEntity yang dimuat; chunk bom dimuat sebentar, bom dinyalakan,
  maksimal 64 bom per klik. Entry yang bomnya sudah hilang dibersihkan.
- `EntityNukePrimed.holdChunks()`: tiket ForgeChunkManager 5x5 chunk selama hitung mundur, supaya bom yang
  dinyalakan dari jauh tidak membeku. Ledakan dibuat dulu (pegang tiket sendiri) baru tiket bom dilepas.

## Status update 5
- [x] Build SUKSES (Actions run 47739240458, commit 163603a)
  Download: https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/actions/runs/47739240458 -> bagian Artifacts (login GitHub dulu)
- [ ] User tes in-game (belum dites di game sungguhan)
- Bisa diatur di config/nuklir.cfg: `radiusLedakanBlok`, `tinggiAwanJamurBlok`, `lubangPersenRadius`, `lubangKedalamanBlok`, `jangkauanDetonatorBlok`

---

# Update 6 — Perbarui sesuai video + Titan Ymir Fritz

Permintaan user (verbatim): "Perbarui Tambahkan titan ymir frizt" + 2 video referensi:
1. Video ledakan nuklir (green screen): kubah bola api putih duduk di tanah + rok debu rendah melebar ->
   bola api naik jadi jamur putih-kuning -> oranye -> topi gelap coklat/hitam dengan bara oranye menyala di dalam,
   batang tebal gelap, awan debu dasar coklat abu besar.
2. Video "rod reiss titan" (model blok gaya Minecraft): merangkak telungkup, badan pipih lebar,
   punggung penuh tulang rusuk/tulang belakang, perut terbuka (organ merah gelap), wajah kecil merah di dada atas
   (wajah menghadap tanah), lengan & kaki panjang kurus. Saat berdiri: badan kotak tinggi, perut terbuka, kaki pendek-kurus.

Tafsiran: "Perbarui" = (a) visual nuklir dibuat mirip video 1, (b) model/texture Rod Reis mirip video 2,
(c) tambah titan baru Ymir Fritz (Titan Pendiri: wanita, rambut panjang, tubuh tanpa kulit/otot terlihat).

## Yang dikerjakan (update 6)
### a. Nuklir seperti video 1 (proxy/ClientProxy.java nukeTick + NukeRender)
- Bola api = KUBAH putih duduk di tanah (setengah bola) selama `fireballHold`, lalu terangkat (smoothstep 150q tick)
  jadi kepala jamur yang masih menyala; partikel bola api ikut naik ke puncak awan.
- Topi: awalnya api kuning->oranye (partikel glow, peluang = 1 - umur/(rise*0.75)), lalu asap coklat-hitam.
- Bara oranye menyala di dalam topi gelap (glow additive, kelihatan menembus asap) sampai rise*2.6.
- Batang lebih gelap coklat-abu; ujung atas batang membara saat masih muda.
- Rok debu dasar lebih besar, coklat, menggumpal lebih tinggi; tepi awal membara oranye.
### b. Rod Reis seperti video 2
- Ruas punggung s1..s5 semua 24 lebar x 14 tebal (kotak pipih), kepala kecil 10x10x10, rahang 9x3x9,
  lengan 6/5, kaki 6/5 (lebih kurus). Pose & panjang tidak diubah (supaya tidak melayang lagi).
- Texture baru: daging pucat pink, rusuk melintang di punggung + ruas tulang belakang, perut s1..s4 =
  satu rongga terbuka menyambung berisi usus (bingkai hanya kiri-kanan), wajah kecil merah, glow redup di rongga.
### c. Titan Ymir Fritz (baru)
- `EntityTitanYmir extends EntityTitanKolosal` (60 m, AI/tengkuk/uap/ledakan transformasi sama, suara lebih tinggi).
- `ModelTitanYmir extends ModelTitanKolosal`: kotak diganti (ramping, pinggul lebar, dada), + rambut panjang
  (atas, belakang 24 unit, samping kiri-kanan) anak dari kepala; rambut belakang tetap menjuntai saat kepala menunduk.
- Texture `titan_ymir.png` (+glow mata biru muda) dari `tools/generate_assets.py` (`YMIR_BOXES`, `build_ymir`).
- `RenderTitanKolosal` sekarang menerima nama texture (dipakai ulang untuk Ymir).
- Item `ymir_spawner` (Relik Pemanggil Titan Ymir Fritz), resep: Blok Emas sudut, Tulang sisi, Nether Star tengah.
- Perintah `/titankolosal ymir`. Entity id 2 "TitanYmir". Lang EN/ID ditambah.

## Status update 6
- [x] Build SUKSES (Actions run 48034068438, commit a9f75a1)
  Download: https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/actions/runs/48034068438 -> Artifacts
- [ ] User tes in-game

---

# Cara download (masalah: "link enggak ada download-nya")
- Penyebab: bagian Artifacts di halaman Actions cuma muncul kalau sudah login GitHub, dan sering tidak tampil di HP.
- Solusi: workflow `.github/workflows/build.yml` sekarang juga mengunggah JAR ke GitHub Release "terbaru"
  (`permissions: contents: write`, tag `terbaru` di-force ke commit terakhir, asset diganti `--clobber`).
- **Link download langsung (tanpa login, selalu versi terbaru):**
  https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/releases/download/terbaru/TitanKolosal60M-1.7.10.jar
- Halaman rilis: https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/releases/tag/terbaru
- File .jar (1,1 MB) taruh di `.minecraft/mods` (Forge 1.7.10). JANGAN diekstrak.

---

# Update 7 — Shader pack 1.7.10 "Realistik Super Max"

Permintaan user (verbatim): "Oi buatkan Shader 1.7.10 / Render G4las 2.1 / G99 / No bug / Realistic Super max / Water Dan shadow dan sky"

Tafsiran: shader pack untuk Minecraft 1.7.10, GLSL 1.20 (= OpenGL 2.1, "G4las 2.1" dibaca GLSL 2.1),
fokus realistis: air, bayangan, langit. "G99" tidak jelas -> diabaikan (tanyakan ke user kalau penting).

- Butuh: Forge 1.7.10 + GLSL Shaders Mod (ShadersModCore 2.3.x karyonix). OptiFine 1.7.10 TIDAK bisa shader.
- Sumber: `tools/generate_shaderpack.py` -> `shaderpack/RealistikSuperMax/shaders/` (30 file .vsh/.fsh) + `BACA-SAYA.txt`.
  Kode bersama (langit/bayangan/ombak) disalin ke tiap file karena ShadersMod 1.7.10 tidak dukung #include.
- Alur: gbuffers (albedo->colortex0, normal->colortex2, lightmap+material->colortex4) -> shadow (distorsi) ->
  composite (cahaya deferred: matahari/bulan + bayangan PCF 12 sampel Poisson berotasi, ambient langit, obor,
  benda menyala, kilau air, kabut + kabut tepi chunk, bawah air) -> composite1 (pantulan air SSR 30 langkah +
  fallback langit + fresnel, god rays 28 sampel) -> final (bloom, exposure otomatis gua/malam, ACES, vignette).
- Material (colortex4.b x5): 0 padat, 1 daun/tanaman, 2 menyala, 3 air, 4 tangan, 5 awan/garis.
- Langit vanilla dibuang (kubah hitam), bintang & bulan dipertahankan, matahari digambar sendiri (cakram HDR).
- Air: warna laut dalam, 6 gelombang sinus (normal dari posisi dunia), tidak membuat bayangan.
- Daun bergoyang selalu; rumput/bunga hanya bila `mc_midTexCoord` didukung (kalau tidak: diam, tidak melayang).
- Semua 30 file lolos glslangValidator (GLSL 120). Nilai langit/exposure disetel lewat pratinjau Python
  (siang biru, senja oranye-ungu, malam gelap kebiruan). BELUM dites di Minecraft asli.
- Download: zip ikut diunggah otomatis ke Release "terbaru":
  https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/releases/download/terbaru/RealistikSuperMax-1.7.10.zip
  Taruh zip (jangan diekstrak) di `.minecraft/shaderpacks`, pilih di Options > Shaders.
- [x] Build SUKSES (run 48038637968); zip 25 KB ada di Release "terbaru". [ ] Belum dites user in-game.

---

# Update 7b — Shader hitam di renderer GL4ES (Android), jalan di Vulkan/Zink
Keluhan user (screenshot PojavLauncher): "kalo render vulkan bisa tapi ini render enggak bisa" -> blok hitam, langit muncul.
- "Render G4las 2.1" = renderer **GL4ES** (OpenGL 2.1 di atas GLES2), "G99" = chip HP **Helio G99** (Mali-G57).
- Penyebab: pack biasa = deferred, menulis 3 buffer (MRT: warna, normal, lightmap). GL4ES/GLES2 cuma 1 buffer
  -> normal & lightmap kosong -> semua blok tanpa cahaya = hitam. Buffer HDR 16-bit juga jatuh ke 8-bit.
- Solusi: pack baru **RealistikSuperMax-GL4ES** (`tools/generate_shaderpack_gl4es.py`, `shaderpack/RealistikSuperMax-GL4ES/`):
  FORWARD rendering, 1 buffer 8-bit: cahaya + bayangan (4 sampel, 1024px, 96 blok) + kabut + air (ombak, fresnel
  pantulan langit, kilau) + tonemap ACES dihitung langsung di gbuffers; langit dihitung per piksel di skybasic;
  tanpa composite (lebih ringan untuk HP). Bayangan bisa dimatikan: hapus `#define SHADOWS`.
- Aturan GLSL ES: tanpa konversi int->float otomatis, tanpa array constructor, tanpa mat3(mat4).
  Semua 26 file lolos glslangValidator GLSL 120, dan semua .fsh lolos juga sebagai GLSL ES 1.00.
- Download: https://github.com/rahma450450-ops/titan-kolosal-60m-1-7-10/releases/download/terbaru/RealistikSuperMax-GL4ES-1.7.10.zip
- Pack lama (deferred, lebih lengkap) tetap untuk Vulkan/Zink & PC: RealistikSuperMax-1.7.10.zip
- [x] Build SUKSES, zip GL4ES ada di Release 'terbaru'. [ ] Belum dites user di HP.
