<div align="center">

# 🧲 ChunkLoaderFix

**Ванильные чанклоадеры на Paper: эндер-жемчуг, порталы, вагонетки и работающие фермы**

[![Paper](https://img.shields.io/badge/Paper-26.3-blue?style=for-the-badge)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-25-orange?style=for-the-badge)](https://adoptium.net/)
[![License](https://img.shields.io/badge/License-GPL--3.0-green?style=for-the-badge)](LICENSE)
[![Release](https://img.shields.io/github/v/release/MrFanzi/ChunkLoaderFix?style=for-the-badge)](https://github.com/MrFanzi/ChunkLoaderFix/releases/latest)

Плагин от игрока **MrFanzi** · только сервер · [English below](#english)

</div>

---

## ❓ Почему чанклоадеры не работают на Paper

Мы собрали одинаковые чанклоадеры на **ванильном сервере 26.3** и на **Paper 26.3** и сравнили. Нашлись две причины:

| Причина | Что ломается |
|---|---|
| `misc.legacy-ender-pearl-behavior: true` в конфиге Paper | эндер-жемчуг вообще не грузит чанки, стазис-загрузчики не работают |
| Entity activation range (`spigot.yml`) | чанк загружен, но мобы в нём «спят»: фермы стоят, курицы не несутся |

**ChunkLoaderFix** возвращает ванильное поведение, при этом не нужно отключать оптимизации Paper для всего сервера.

## ✨ Возможности

### 🟣 Эндер-жемчуг
- Летящий или висящий в стазисе жемчуг держит свой чанк полностью загруженным, а соседние частично, как в ваниле.
- Работает при **любом** значении `legacy-ender-pearl-behavior`.
- Жемчуг грузит чанки, только пока **владелец онлайн**, как в ваниле. Это можно отключить в конфиге.

### 🌀 Порталы: вагонетки, предметы, мобы
- Сущность, прошедшая через портал, держит загруженными чанки **3×3** в точке выхода **15 секунд**, как ванильный портальный тикет.
- Работают портальные загрузчики на вагонетках, предметах и мобах.

### 🐔 Фермы в загруженных чанках
- Мобы и предметы в чанках, которые держат загрузчики, работают как в ваниле.
- По желанию то же работает для чанков из `/forceload`.
- Activation range **не** отключается на всём сервере: будятся только сущности в чанках, которые держат загрузчики.

## 🧪 Проверено на Paper 26.3

| Тест (без игроков рядом) | Без плагина | С ChunkLoaderFix |
|---|:---:|:---:|
| Стазис жемчуга при `legacy-ender-pearl-behavior: true` | ❌ чанк выгружается | ✅ чанк держится |
| Портальный загрузчик на вагонетке | ✅ | ✅ |
| Курица несётся в загруженном чанке | ❌ спит | ✅ как в ваниле |
| Владелец жемчуга вышел | — | ✅ загрузка прекращается, как в ваниле |

---

## 📜 Команды

Основная команда `/chunkloaderfix`, короткая `/clf`.

| Команда | Описание |
|---|---|
| `/clf status` | статус и статистика |
| `/clf info` | что держит загруженным чанк, где вы стоите |
| `/clf pearls true\|false` | чанклоадеры на эндер-жемчуге |
| `/clf portals true\|false` | чанклоадеры на порталах |
| `/clf activation true\|false` | работа мобов и ферм в загруженных чанках |
| `/clf reload` | перечитать `config.yml` |
| `/clf help` | список команд |

## 🔑 Права

| Право | По умолчанию | Описание |
|---|---|---|
| `chunkloaderfix.admin` | OP | доступ к команде `/chunkloaderfix` |

## ⚙️ Конфиг

`plugins/ChunkLoaderFix/config.yml`
```yaml
ender-pearls:
  enabled: true
  require-owner-online: true   # как в ванили: только пока владелец онлайн
  ticket-ticks: 40             # сколько тиков держать чанк (ваниль: 40)

portals:
  enabled: true
  ticket-ticks: 300            # 300 тиков = 15 секунд, как в ванили

activation:
  enabled: true
  include-forceloaded: true    # будить сущности и в чанках из /forceload
```

## ⚠️ Полезно знать
- Плагин грузит чанки как ваниль, но не сильнее. Если пустой сервер ставится на паузу (`pause-when-empty-seconds`), загрузчики тоже стоят, как в ванильной игре.
- Функция «фермы в загруженных чанках» использует внутренности Paper. Если в будущей сборке Paper они изменятся, функция отключится с предупреждением в консоли, а жемчуг и порталы продолжат работать.

---

## 📦 Установка
1. Скачайте jar из [последнего релиза](https://github.com/MrFanzi/ChunkLoaderFix/releases/latest).
2. Положите его в папку `plugins` сервера Paper 26.3.
3. Перезапустите сервер.

## 🛠️ Сборка из исходников
Нужна **JDK 25**.
```bash
git clone https://github.com/MrFanzi/ChunkLoaderFix.git
cd ChunkLoaderFix
./gradlew build
```
Готовый jar появится в `build/libs/`.

---

<a name="english"></a>
## 🇬🇧 English

**ChunkLoaderFix** is a Paper 26.3 plugin by **MrFanzi** that brings vanilla chunk loaders back to Paper.

- **Ender pearls.** Flying and stasis pearls keep their chunk loaded like in vanilla, even with `legacy-ender-pearl-behavior: true`. Only while the owner is online (configurable).
- **Portals.** Any entity (minecart, item, mob) that passes through a portal keeps a 3×3 area loaded at the exit for 15 seconds, like the vanilla portal ticket.
- **Farms in loaded chunks.** Paper's entity activation range puts mobs far from players to sleep, so farms in loaded chunks stop. Entities in loader-held chunks (and optionally `/forceload` chunks) now tick like in vanilla. Activation range is not turned off server-wide.

**Commands:** `/clf status|info|pearls|portals|activation|reload|help`.
**Permission:** `chunkloaderfix.admin` (OP by default).
**Requirements:** Paper 26.3, Java 25, server-side only.

---

<div align="center">

Made with ❤️ by **MrFanzi** · [GPL-3.0](LICENSE)

</div>
