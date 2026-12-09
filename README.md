<div align="center">

# 🧲 ChunkLoaderFix

**Vanilla chunk loaders on Paper: ender pearls, portals, minecarts and working farms**

[![Paper](https://img.shields.io/badge/Paper-26.3-blue?style=for-the-badge)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-25-orange?style=for-the-badge)](https://adoptium.net/)
[![License](https://img.shields.io/badge/License-GPL--3.0-green?style=for-the-badge)](LICENSE)
[![Release](https://img.shields.io/github/v/release/MrFanzi/ChunkLoaderFix?style=for-the-badge)](https://github.com/MrFanzi/ChunkLoaderFix/releases/latest)

[![Support me on Ko-fi](https://img.shields.io/badge/Support_the_author-Ko--fi-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/mrfanzi)

Made by **MrFanzi** · server-side only · [Русский ниже](#русский)

</div>

---

## ❓ Why chunk loaders break on Paper

We built identical chunk loaders on a **vanilla 26.3** server and on **Paper 26.3** and compared them. There are two causes:

| Cause | What breaks |
|---|---|
| `misc.legacy-ender-pearl-behavior: true` in the Paper config | ender pearls don't load chunks at all, stasis loaders stop working |
| Entity activation range (`spigot.yml`) | the chunk is loaded, but mobs in it "sleep": farms stop, chickens don't lay eggs |

**ChunkLoaderFix** brings back vanilla behaviour without turning off Paper's optimizations server-wide.

## ✨ Features

### 🟣 Ender pearls
- A flying or stasis pearl keeps its chunk fully loaded and neighbouring chunks lazily loaded, like vanilla.
- Works with **any** `legacy-ender-pearl-behavior` value.
- Only while the pearl's **owner is online**, like vanilla (configurable).

### 🌀 Portals: minecarts, items, mobs
- An entity that passes through a portal keeps a **3×3** area loaded at the exit for **15 seconds**, like the vanilla portal ticket.
- Portal loaders built with minecarts, items and mobs work.

### 🐔 Farms in loaded chunks
- Mobs and items in chunks held by chunk loaders tick like in vanilla.
- Optionally also in `/forceload` chunks.
- Activation range is **not** turned off server-wide: only entities in loader-held chunks are kept awake.

### 🔔 Extras
- Admins get a chat message when a new version (with bug fixes) is released.
- 🌐 Messages in English and Russian (auto-detected from each player's game language).

## 🧪 Tested on Paper 26.3

| Test (no players nearby) | Without the plugin | With ChunkLoaderFix |
|---|:---:|:---:|
| Pearl stasis with `legacy-ender-pearl-behavior: true` | ❌ chunk unloads | ✅ chunk stays loaded |
| Minecart portal loader | ✅ | ✅ |
| Chicken laying eggs in a loaded chunk | ❌ asleep | ✅ like vanilla |
| Pearl owner logs out | — | ✅ loading stops, like vanilla |

---

## 📜 Commands

Main command `/chunkloaderfix`, alias `/clf`.

| Command | Description |
|---|---|
| `/clf status` | status, statistics and update info |
| `/clf info` | what keeps the chunk you stand in loaded |
| `/clf pearls true\|false` | ender pearl chunk loaders |
| `/clf portals true\|false` | portal chunk loaders |
| `/clf activation true\|false` | mobs and farms working in loaded chunks |
| `/clf reload` | reload `config.yml` |
| `/clf help` | list of commands |

## 🔑 Permissions

| Permission | Default | Description |
|---|---|---|
| `chunkloaderfix.admin` | OP | access to `/chunkloaderfix` and update notifications |

## ⚙️ Config

`plugins/ChunkLoaderFix/config.yml`
```yaml
ender-pearls:
  enabled: true
  require-owner-online: true   # like vanilla: only while the owner is online
  ticket-ticks: 40             # how long to keep the chunk (vanilla: 40)

portals:
  enabled: true
  ticket-ticks: 300            # 300 ticks = 15 seconds, like vanilla

activation:
  enabled: true
  include-forceloaded: true    # also keep entities awake in /forceload chunks

language: auto                 # auto | en | ru
check-for-updates: true        # tell admins in chat about new versions
```

## ⚠️ Good to know
- Chunks are loaded like vanilla, not more. If an empty server is paused (`pause-when-empty-seconds`), loaders pause too, just like in vanilla.
- The "farms in loaded chunks" feature uses Paper internals. If a future Paper build changes them, that feature turns itself off with a console warning, while pearls and portals keep working.

---

## 📦 Installation
1. Download the jar from the [latest release](https://github.com/MrFanzi/ChunkLoaderFix/releases/latest).
2. Put it into your Paper 26.3 server's `plugins` folder.
3. Restart the server.

## 🛠️ Building
Requires **JDK 25**.
```bash
git clone https://github.com/MrFanzi/ChunkLoaderFix.git
cd ChunkLoaderFix
./gradlew build
```

---

<a name="русский"></a>
## 🇷🇺 Русский

**ChunkLoaderFix** — плагин для Paper 26.3 от игрока **MrFanzi**, который возвращает ванильные чанклоадеры.

- 🟣 **Эндер-жемчуг** в полёте или стазисе держит свой чанк загруженным, даже при `legacy-ender-pearl-behavior: true`. Как в ваниле, только пока владелец онлайн.
- 🌀 **Порталы**: вагонетка, предмет или моб, прошедшие через портал, держат загруженными чанки 3×3 на 15 секунд.
- 🐔 **Фермы**: мобы в чанках, которые держат загрузчики (и в `/forceload`), не засыпают из-за activation range Paper.
- 🔔 Админам приходит сообщение в чат о новой версии. 🌐 Сообщения на русском и английском.

**Команды:** `/clf status|info|pearls|portals|activation|reload|help`. **Право:** `chunkloaderfix.admin` (по умолчанию у операторов).

---

<div align="center">

Made with ❤️ by **MrFanzi** · [Support me on Ko-fi](https://ko-fi.com/mrfanzi) · [GPL-3.0](LICENSE)

</div>
