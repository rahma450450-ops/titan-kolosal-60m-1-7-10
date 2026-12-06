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
