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
