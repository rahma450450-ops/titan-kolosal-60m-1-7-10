# Titan Kolosal 60M — Forge 1.7.10

Mod Titan Kolosal setinggi **60 meter** untuk Minecraft Forge **1.7.10** (10.13.4.1614).
Fokusnya **ringan**, **texture HD**, dan **ledakan dahsyat saat transformasi**.

## Fitur
- **Ledakan transformasi**: petir, bola api, kolom api, awan jamur, gelombang kejut debu, dan kawah.
  Setelah meledak, titan "tumbuh" dari kecil sampai 60 m di tengah uap tebal.
- **Berubah jadi titan sendiri** (Serum Titan Kolosal):
  - `WASD` jalan, **klik kiri** pukul, **klik kanan** semburan uap panas, **Shift** keluar
  - Kamera orang ketiga otomatis dijauhkan (F5), kepala titan disembunyikan di orang pertama
  - Kamu kebal ledakan/jatuh/sesak blok selama di dalam titan; keluar → titan menguap
- **Titan liar** (Kristal Pemanggil / command): mengejar pemain & villager, ayunan tangan AoE,
  injakan yang meratakan pohon/rumah kayu, semburan uap panas saat terluka, regenerasi.
- **Tengkuk (nape) = titik lemah**: damage x5 (x8 dengan Pedang ODM, x3 untuk panah).
  Bagian tubuh lain hanya menerima 45% damage.
- **Pedang ODM**: klik kanan untuk dash, jangkauan +2.5 blok ke titan.
- Mati: titan tumbang perlahan, menghantam tanah, lalu menguap.

## Kenapa ringan
| Versi lama | Versi ini |
|---|---|
| Pathfinding vanilla untuk entity 16x60 (cek ±17.000 blok per node) | AI kustom: putar badan & jalan lurus |
| Cek tabrakan & air/lava di seluruh hitbox tiap tick | noClip + menapak permukaan tanah via heightmap |
| Partikel vanilla 7–30 per tick, petir + ledakan power 12 + api | Partikel uap kustom dalam 1 batch render, ikut setting partikel |
| File suara .ogg sintetis | Suara vanilla (jar lebih kecil) |
| Texture 512x512 noise yang tidak pas UV | Texture 512x512 dilukis per sisi sesuai UV + lapisan mata menyala |

## Item & resep
| Item | Resep (crafting table) |
|---|---|
| Kristal Pemanggil Titan | Redstone Block di 4 sudut, Ghast Tear di 4 sisi, Diamond di tengah |
| Serum Titan Kolosal | Blaze Powder (atas), Gold Ingot – Glass Bottle – Gold Ingot (tengah), Emerald (bawah) |
| Pedang ODM | Iron Ingot diagonal 2 + Stick (seperti pedang miring) |

## Command
- `/titankolosal` atau `/titankolosal liar` → panggil titan liar di depanmu
- `/titankolosal ubah` → kamu langsung berubah jadi titan

## Config (`config/titankolosal.cfg`)
HP titan, damage, radius ledakan & kawah (0 = tanpa kawah), injak blok, petir, dan jumlah partikel
(`particleAmount`: 0 mati, 0.5 hemat, 1 normal, 2 banyak). Kawah & injakan ikut gamerule `mobGriefing`.

## Build
Otomatis lewat GitHub Actions setiap push. Download JAR dari tab **Actions** → run terbaru →
artifact **TitanKolosal60M-1.7.10-JAR**, lalu taruh di folder `mods`.

Build lokal: JDK 8 + Gradle 5.6.4 → `gradle build` (hasil di `build/libs/`).
Texture dibuat oleh `tools/generate_assets.py` (hasilnya sudah ada di repo, build tidak butuh Python).

---

# Addon Nuklir (modid: `nuklir`)

Mod kedua di dalam JAR yang sama. Bisa dipakai tanpa ada hubungannya dengan Titan Kolosal.

## Urutan ledakan
1. **Kilatan + bola api raksasa** — bola membara mekar cepat sampai radius 22, semua di dalamnya menguap.
2. **Radiasi panas** — semua makhluk yang punya garis pandang langsung ke titik ledak langsung terbakar,
   damage berkurang sesuai jarak. Yang berlindung di balik blok selamat dari tahap ini.
3. **Gelombang kejut (EMP)** — kubah transparan menyebar 8x lebih cepat sampai 2,5x radius ledakan,
   merusak semua elektronik: redstone, repeater, comparator, piston, hopper, dispenser, rel, tuas, lampu.
   Mesin dari mod lain bisa ditambahkan lewat config.
4. **Gelombang api 8 km/jam** — front api merayap keluar dan meratakan semua yang dilewatinya.
   Makin jauh makin lemah: dekat pusat semua hancur, di tepi cuma daun, kaca, dan tanaman.
   Meninggalkan kawah, tanah gosong, dan api.
5. **Awan jamur** — batang asap naik dan tersedot ke tengah, topinya menggulung keluar di puncak.
6. **Radiasi sisa** — zona fallout 5 menit: damage tembus armor + mual, lemas, lapar, wither.

## Kenapa tidak lag
Radius 70 itu 4,2 juta blok. Kalau diproses sekaligus, server pasti berhenti. Jadi:
- Kerusakan disapu **per kolom**, tiap kolom (x,z) diproses **tepat sekali** saat gelombang melewatinya.
  Total kerja = jumlah kolom (±15.400), bukan volume.
- Urutan kolom di-sort **sekali saja** waktu meledak, tiap tick tinggal maju pointer.
- Ada **batas blok per tick** (default 6000), jadi server tidak pernah berhenti walau radius dibesarkan.
- Kolom di chunk yang belum dimuat dilewati — nuklir tidak memaksa dunia ter-load.
- EMP jalan per chunk dan melewati chunk-section kosong.
- Partikel digambar dalam satu batch dan ikut setting partikel Minecraft.

Karena gelombangnya lambat (8 km/jam = 0,111 blok/tick), radius 70 butuh ~31 detik — dramatis sekaligus ringan.

## Isi
| Benda | Cara pakai |
|---|---|
| **Bom Nuklir** (blok) | Klik kanan tangan kosong = ganti timer (**10 detik / 30 detik / 1 menit / 3 menit**). Nyalakan dengan redstone, flint & steel, atau detonator. |
| **Detonator Jarak Jauh** | Klik kanan: nyalakan semua bom nuklir di seluruh dunia (dimensi yang sama), sejauh apa pun, walau chunk-nya tidak dimuat. Maks 64 bom per klik. |
| `/nuklir [radius]` | Langsung meledak di tempatmu. Bawaan 100 blok (100 m) dengan lubang kawah lebar 120 m, maksimal 4000. |
| `/nuklir bom [detik]` | Jatuhkan bom yang sedang menghitung mundur. |

Resep: **Bom** = 4 TNT di sudut, 4 Redstone di sisi, 1 Gold Block di tengah.
**Detonator** = Redstone (kiri atas), Iron–Redstone–Iron, Iron–Stone Button–Iron.

## Config (`config/nuklir.cfg`)
`waveSpeedKmh` (default 8), `radiusLedakanBlok` (default 100), `tinggiAwanJamurBlok` (default 800),
`lubangPersenRadius`/`lubangKedalamanBlok` (lubang kawah), `jangkauanDetonatorBlok`, `bolaApiPersenRadius`, `bolaApiKecepatan`,
`empRadiusMultiplier`/`speedMultiplier`/`extraBlocks`, `thermalMultiplier`, `falloutSeconds`,
`maxBlockOpsPerTick`, `particleAmount`, `screenFlash`, `destroyBlocks`,
`fuseOptionsSeconds` (pilihan timer), `cloudDensity` (ketebalan awan jamur), `cameraShake`.
Kerusakan blok ikut gamerule `mobGriefing`.

## Titan Rod Reis

Titan raksasa yang **merangkak setinggi 40 blok** dan bisa **berdiri setinggi 120 blok**.
Satu model dengan tulang punggung berantai, posenya di-lerp jadi perubahannya mulus.

| | |
|---|---|
| HP / damage | 6000 / 26 |
| Merangkak | badan rendah, kepala menyeret di tanah, tangan menarik, blok di depan remuk |
| Berdiri | bangkit sampai 120 blok, lalu **menghantam** (AoE radius 30, getaran kamera) |
| Titik lemah | **tengkuk** (part index 5), damage x5 (x8 pakai Pedang ODM) |

Panggil pakai **Kristal Pemanggil Titan Rod Reis**
(resep: Tulang di 4 sudut, Ghast Tear di 4 sisi, Nether Star di tengah) — muncul 40 blok di depanmu.

Config `config/titankolosal.cfg` section `rodreis`:
`rodReisHealth`, `rodReisDamage`, `rodReisSpeed`, `rodReisSlamRadius`, `rodReisStandCooldown`.

Wujudnya (update 6, mengikuti video referensi): **badan kotak pipih berwarna daging pucat**, punggung penuh
tulang rusuk + ruas tulang belakang, **perut terbuka** memperlihatkan rongga organ/usus, wajah kecil merah,
lengan & kaki panjang kurus.

## Titan Ymir Fritz

Titan pertama, **60 blok**, wanita berambut pirang panjang, mata menyala biru muda.
Badan, AI, tengkuk, injakan, uap panas, dan ledakan transformasinya sama dengan Titan Kolosal.

Panggil pakai **Relik Pemanggil Titan Ymir Fritz**
(resep: Blok Emas di 4 sudut, Tulang di 4 sisi, Nether Star di tengah) atau `/titankolosal ymir`.

### Ledakan besar (radius sampai 4 km)
- Awan jamur (bawaan 800 m), bola api, dan dinding api terlihat sampai ~12 km, tidak terpotong jarak pandang.
- Dentuman sampai belakangan sesuai kecepatan suara (dari 3 km sekitar 9 detik setelah kilatan).
- Gelombang api 8 km/jam: radius 100 m butuh ~45 detik, radius 3 km ~22 menit.
- **Kerusakan blok hanya terjadi di chunk yang sedang dimuat** (di sekitar pemain). Chunk yang
  jauh tidak dimuat atau digenerate paksa, karena memuat ~110 ribu chunk akan membuat server berhenti.

## Panas titan
- Tiap langkah Titan Kolosal dan tiap tarikan tangan Rod Reis menggetarkan kamera dan mengepulkan uap panas.
- **Rod Reis memancarkan panas**: dalam 24 blok dari kulitnya kamu kena damage api (makin dekat makin
  sakit, dan terbakar kalau dekat sekali), layar membara oranye, dan daun/kayu di dekatnya terbakar.
  Potion Fire Resistance melindungi. Atur di config section `rodreis` (`heatRadius`, `heatDamage`, `igniteBlocks`).
