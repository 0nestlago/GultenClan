# 🛡️ GultenClan — Clan Management Plugin

> **v1.1.0 | Paper 1.21+ | Free & Open Source**

---

## 🇬🇧 English

### A lightweight, performance-friendly clan management plugin with bank, leveling, and claim integration.

GultenClan allows players to form clans, deposit money to a shared bank, level up their clans for perks, toggle friendly fire, and seamlessly integrate with the GultenClaim plugin for shared land protection.

---

### ✨ Features
- **Clan Leveling System:** Accumulate Clan EXP to upgrade your clan level and increase member capacity.
- **Shared Clan Bank:** Members can deposit/withdraw money (Vault integration).
- **Friendly Fire Toggle:** Prevent or allow PvP between clan members using `/clan pvp`.
- **Clan Chat:** Private communication channel for clan members via `/clan chat`.
- **GultenClaim Integration:** Clans can claim chunks under the clan's name (requires GultenClaim). Clan members automatically receive build permissions in clan claims.
- **PlaceholderAPI Placeholders:**
  - `%gultenclan_name%` - Name of the clan
  - `%gultenclan_tag%` - Tag of the clan
  - `%gultenclan_level%` - Clan level
  - `%gultenclan_exp%` - Current EXP
  - `%gultenclan_bank%` - Clan bank balance
  - `%gultenclan_has_clan%` - Yes/No indicator if player is in a clan
- **GUI System:** Fully localized inventory menus for managing members, stats, and upgrades.

---

### 📋 Commands & Permissions
- `/clan` (aliases: `/c`, `/klan`)
  - `create <tag> <name>` - Create a new clan
  - `disband` - Disband the clan (Owner only)
  - `invite <player>` - Invite a player to join
  - `join <tag/name>` - Join a clan if invited
  - `leave` - Leave your current clan
  - `kick <player>` - Kick a member from the clan
  - `info [clan]` - View stats/details of a clan
  - `members` - List all members of the clan
  - `bank <deposit|withdraw|balance> [amount]` - Manage clan bank
  - `pvp` - Toggle friendly fire
  - `chat` - Toggle clan chat mode
  - `upgrade` - Upgrade clan level using exp and money
  - `top` - View top clans by level/exp
  - `setrank <player> <owner|officer|member>` - Set a member's rank

- **Permissions:**
  - `gultenclan.use` - Basic clan operations (Default: true)
  - `gultenclan.admin` - Admin bypass and commands (Default: OP)

---

### 🐛 Issues & Support
Found a bug or have a feature request? Please use the [GitHub Issues](https://github.com/0nestlago/GultenClan/issues) page to report it.

---
---

## 🇹🇷 Türkçe

### Banka, Seviye, Sıralama ve GultenClaim entegrasyonu barındıran, performans dostu klan yönetim plugini.

GultenClan, oyuncuların klanlar kurmasına, ortak bir bankaya para yatırmasına, avantajlar elde etmek için klan seviyelerini yükseltmesine, dost ateşini açıp kapatmasına ve klan arazilerini korumak için GultenClaim plugini ile sorunsuz bir şekilde entegre olmasına olanak tanır.

---

### ✨ Özellikler
- **Klan Seviye Sistemi:** Klan EXP'si biriktirerek klan seviyesini yükseltin ve üye kapasitesini artırın.
- **Ortak Klan Bankası:** Üyeler ortak bankaya para yatırabilir/çekebilir (Vault gereklidir).
- **Dost Ateşi (PvP) Ayarı:** `/clan pvp` komutuyla klan üyeleri arasındaki savaşı açın veya kapatın.
- **Klan Sohbeti (Chat):** `/clan chat` komutuyla sadece klan üyelerinin görebileceği özel sohbet moduna geçin.
- **GultenClaim Entegrasyonu:** Klanlar, klan adına arazi claim'leyebilir (GultenClaim gereklidir). Klan üyeleri klan claim'lerinde otomatik inşa yetkisine sahip olur.
- **PlaceholderAPI Desteği:**
  - `%gultenclan_name%` - Klan adı
  - `%gultenclan_tag%` - Klan etiketi
  - `%gultenclan_level%` - Klan seviyesi
  - `%gultenclan_exp%` - Mevcut EXP miktarı
  - `%gultenclan_bank%` - Bankadaki para miktarı
  - `%gultenclan_has_clan%` - Oyuncunun klanda olup olmadığı (Evet/Hayır)
- **GUI Menü Sistemi:** Üyeleri, istatistikleri ve yükseltmeleri yönetmek için tamamen özelleştirilebilir envanter menüleri.

---

### 📋 Komutlar ve Yetkiler
- `/clan` (Kısayollar: `/c`, `/klan`)
  - `create <etiket> <isim>` - Yeni bir klan oluşturur
  - `disband` - Klanı dağıtır (Sadece Sahibi)
  - `invite <oyuncu>` - Bir oyuncuyu klana davet eder
  - `join <klan>` - Davet edildiyseniz klana katılır
  - `leave` - Klandan ayrılır
  - `kick <oyuncu>` - Bir üyeyi klandan atar
  - `info [klan]` - Klanın istatistiklerini ve detaylarını gösterir
  - `members` - Klan üyelerini listeler
  - `bank <deposit|withdraw|balance> [miktar]` - Klan bankasını yönetir
  - `pvp` - Dost ateşini açıp kapatır
  - `chat` - Klan sohbet modunu açıp kapatır
  - `upgrade` - Seviye ve para kullanarak klanı yükseltir
  - `top` - En yüksek seviyeli klanları sıralar
  - `setrank <oyuncu> <owner|officer|member>` - Bir üyenin rütbesini belirler

- **Yetkiler (Permissions):**
  - `gultenclan.use` - Temel klan komutlarını kullanma izni (Varsayılan: Herkes)
  - `gultenclan.admin` - Yönetici komutları ve bypass yetkisi (Varsayılan: OP)

---

### 🐛 Hata Bildirimi & Destek
Bir hata (bug) bulduysanız veya yeni bir özellik öneriniz varsa, lütfen [GitHub Issues](https://github.com/0nestlago/GultenClan/issues) sayfasını kullanarak bildirin.
