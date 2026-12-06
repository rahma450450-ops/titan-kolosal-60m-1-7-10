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
