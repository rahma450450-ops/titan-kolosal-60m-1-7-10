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

## Status: SEDANG DIKERJAKAN
