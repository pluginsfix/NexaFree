# NexaFree

Плагин настраиваемого меню бесплатных наград для серверов **Paper / Folia 1.21+** с поддержкой **Vault** и **PlaceholderAPI**.

## Возможности
- Полностью кастомизируемое GUI-меню (`/free`): заголовок, размер, информационный предмет, кнопка закрытия, заполнитель и произвольное количество наград.
- Три визуальных состояния для каждой награды:
  - `claimed` — награда уже получена.
  - `available` — условия выполнены, награду можно забрать.
  - `locked` — условия ещё не выполнены.
- Два типа условий получения:
  - `PLAYTIME` — по наигранному времени на сервере (встроенная статистика `PLAY_ONE_MINUTE`).
  - `CONDITION` — по праву (`permission`) и/или значению из `PlaceholderAPI` (`placeholder` + `equals`).
- Выдача валюты через **Vault** и выполнение консольных команд (`%player%`).
- Хранение прогресса в локальной базе **SQLite** (`plugins/NexaFree/data.db`) с асинхронной загрузкой и кэшированием.
- Поддержка HEX-цветов (`&#RRGGBB`) и legacy-цветов (`&`).
- Полная совместимость с **Folia** и **Paper 1.21+**.

## Команды
| Команда | Алиасы | Описание | Право |
| --- | --- | --- | --- |
| `/free` | `/rewards`, `/freerewards` | Открыть меню бесплатных наград | `nexafree.use` |
| `/nexafree reload` | — | Перезагрузить `config.yml` и `messages.yml` | `nexafree.admin` |
| `/nexafree reset <игрок> [id_награды]` | — | Сбросить все или конкретную награду игрока | `nexafree.admin` |

## Права (Permissions)
- `nexafree.use` — доступ к команде `/free` (по умолчанию: `true`).
- `nexafree.admin` — доступ к админ-командам `/nexafree` (по умолчанию: `op`).

## Плейсхолдеры

### Информационный предмет (`menu.info-item`)
- `%player%` — ник игрока.
- `%playtime%` — отформатированное наигранное время.
- `%claimed%` — количество полученных наград.
- `%total%` — общее количество наград.

### Награды (`rewards.<id>.states.<state>`)
- `%player%` — ник игрока.
- `%required_minutes%` — сколько минут нужно отыграть.
- `%remaining_minutes%` — сколько минут осталось отыграть.
- `%money%` — сумма валюты Vault.

### Консольные команды (`rewards.<id>.commands`)
- `%player%` — ник игрока.

При установленном **PlaceholderAPI** любые сторонние плейсхолдеры также поддерживаются в названиях, описаниях (lore) и условиях `CONDITION`.

## Настройка наград (`config.yml`)

### Награда за наигранное время (`PLAYTIME`)
```yaml
rewards:
  reward_1:
    slot: 10
    type: PLAYTIME
    required-minutes: 15
    vault-money: 15000.0
    commands:
      - "crate give %player% free 1"
    states:
      claimed:
        material: LIME_DYE
        amount: 1
        glow: false
        name: "&#55FF55✔ Награда #1 &7(Получено)"
        lore:
          - "&#55FF55Подарок уже забран!"
      available:
        material: EXPERIENCE_BOTTLE
        amount: 1
        glow: true
        name: "&#FFAA00★ Награда #1 &a(ДОСТУПНО)"
        lore:
          - "&#FFAA00Нажмите, чтобы забрать подарок!"
      locked:
        material: GRAY_DYE
        amount: 1
        glow: false
        name: "&#FF5555✖ Награда #1 &7(Недоступно)"
        lore:
          - "&#FFAA00⏱ &fОсталось: &#FF5555%remaining_minutes% мин."
```

### Награда за условие (`CONDITION`)
```yaml
rewards:
  reward_link:
    slot: 47
    type: CONDITION
    condition:
      permission: "nexafree.linked"
      placeholder: "%telegram_linked%"
      equals: "true"
    vault-money: 25000.0
    commands: []
```
Если `permission` или `placeholder` не нужны, оставьте их пустыми (`""`).

## Установка
1. Скачайте готовый `.jar` файл из раздела **Releases**.
2. Поместите его в папку `plugins/` вашего сервера.
3. Убедитесь, что на сервере установлен **Vault** (и плагин экономики). Опционально можно установить **PlaceholderAPI**.
4. Перезапустите сервер и настройте `plugins/NexaFree/config.yml` и `plugins/NexaFree/messages.yml`.
