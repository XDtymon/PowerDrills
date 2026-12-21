# UpgradeTable

Plugin do **Paper 26.3** dodający **Stół Ulepszeń**: wkładasz kilof / broń / zbroję, wybierasz ulepszenie
(np. Efficiency, Sharpness) i płacisz przedmiotami oraz poziomami XP.
Menu zrobione w **InvUI 2.5.2**, struktura i `build.gradle.kts` oparte o PluginTemplate.

## Build
```
gradle build          # jar: build/libs/UpgradeTable-1.4.0.jar (InvUI jest w środku)
gradle runServer      # testowy serwer Paper 26.3
```
Java 25. Brak `gradlew` (tak jak w templacie) - użyj Gradle 9.9.2 albo wygeneruj wrapper: `gradle wrapper`.

## Użycie
- Spójrz na blok i wpisz `/upgradetable apply` - ten jeden blok staje się Stołem Ulepszeń (zapis w `tables.yml`).
  `/upgradetable remove` albo zniszczenie bloku cofa to. Prawy klik na taki blok otwiera stół.
- `/upgradetable` (lub `/upgradetable open [gracz]`, alias `/ut`) otwiera stół z dowolnego miejsca.
  Wyłączysz to w `config.yml`: `command.enabled: false`.
- `/upgradetable status` - liczba ulepszeń, stołów i stan Vaulta; `/upgradetable reload`
- Uprawnienia: `upgradeTable.command` (true), `upgradeTable.use` (true), `upgradeTable.apply`,
  `upgradeTable.open-others`, `upgradeTable.reload`; `upgradeTable.admin` = wszystko

## Drille
Drill to narzędzie z własnym zbiornikiem paliwa, slotami na ulepszenia i zapisanym twórcą (dane w PDC itemu).
- Komendy (`upgradeTable.give`): `/upgradetable give drill <id> [gracz]` (gracz zostaje twórcą),
  `/upgradetable give fuel <id> [ilość] [gracz]`, `/upgradetable give drillupgrade <id> [ilość] [gracz]`.
- **Układ stołu** (6 rzędów): `D` dane przedmiotu, `T` slot narzędzia, `F` slot paliwa, `O` x3 sloty ulepszeń,
  `x` ulepszenia-enchanty (strony), `<` `>` strony. `F` i `O` są zablokowane, dopóki w `T` nie leży drill;
  potem `F` przyjmuje paliwo (od razu do zbiornika), a tyle slotów `O`, ile ma drill, przyjmuje **itemy-ulepszenia**.
- **Ulepszenia drilla to przedmioty** (`drill-upgrades:`): `area` (np. `3x3x1`, `3x3x3`; `fuel-mode: ONCE` albo `PER_BLOCK`),
  `speed`, `tank`, `stattrak`. Nie są przypisane do drilla - każdy drill ma `upgrade-whitelist` / `upgrade-blacklist`
  oraz `fuel-whitelist` / `fuel-blacklist`. Jeden typ ulepszenia na drill, każde zajmuje 1 slot.
- **Ulepszenie stałe** (`removable: false`, domyślnie StatTrak): nie da się go wyjąć. Przy wkładaniu otwiera się menu
  potwierdzenia (ostrzeżenie na górze, ulepszenie, czerwony guzik = anuluj, zielony = potwierdź).
- Każdy blok zużywa paliwo (`fuel-per-block`), bez paliwa drill nie kopie. **Pasek wytrzymałości = paliwo**,
  drill nigdy się nie niszczy (nie działa też naprawa Mendingiem).
- Lore drilla: enchanty, ulepszenia i puste sloty, paliwo, licznik StatTrak, twórca (`drill-lore:`).
  Domyślny tooltip enchantów i atrybutów (np. attack speed) jest ukryty.
- **Wygląd itemów**: w każdym `material` można wpisać materiał, **głowę w Base64** (`head:...`) albo link do skina.
  Itemy tworzone przez plugin mają też `custom-model-data` i `model`.

## Wytrzymałość bloków (toughness)
- Każdy blok ma toughness 1. Narzędzie niszczy tylko bloki nie twardsze niż jego **Breakable Toughness**
  (narzędzie bez wartości = 1, pokazuje się jako pierwsza linia lore). Za twardy blok = kopanie jest blokowane.
- Bloki: sekcja `toughnesses:` w configu (`blocks:` + opcjonalnie `speed:` - mnożnik prędkości kopania, np. `0.8`)
  oraz komendy `/upgradetable toughness-manager add <blok> <liczba>`, `remove <blok>`, `list` (GUI; klik usuwa wpis
  dodany komendą). Komendowe wpisy są w `toughness.yml` i wygrywają z configiem.
- Narzędzia: `toughness.tools:` (materiał -> wartość), drille mają `toughness:`, a item może mieć własną wartość w PDC.
- Skrót do listy: `toughness.list-aliases: [ wytrzymalosci ]` => `/wytrzymalosci`.
- Uprawnienia: `upgradeTable.toughness` (add/remove), `.toughness.list` (domyślnie true), `.toughness.bypass`.

## Komenda główna
`command.name` i `command.aliases` w configu (np. `[ ut, ulepszenia ]` => `/ulepszenia` robi to samo co `/upgradetable`).
Zmiana nazw wymaga restartu. Itemy z pluginu (paliwa, ulepszenia, drille) nie mogą być postawione, nawet jako głowy.

## Konfiguracja
Wszystkie opcje są opisane w komentarzach `config.yml`. Najważniejsze:
- **Koszt per poziom** (`cost:`) - każda podsekcja to próg: `levels: 0-9`, `levels: 10`, `levels: 11+`
  (chodzi o AKTUALNY poziom przedmiotu, 0 = bez ulepszenia). W progu: `items`, `xp`, `money`.
- **Własne itemy** - przedmiot kosztu może mieć `name`, `lore` i `enchantments` (np. zenchantowany lapis).
  Item z samym `material` przyjmuje tylko zwykłe przedmioty (bez nazwy, lore i enchantów).
- **Vault** - `money:` w koszcie. Vault jest opcjonalny; jego brak / brak pluginu ekonomii jest zgłaszany
  w konsoli, administratorom przy wejściu i w `/upgradetable status`. Ulepszenia z pieniędzmi są wtedy zablokowane.
- **Wartość** (`value:`) - `value: 5` (+5 za każdy poziom) albo progi poziomów. Wartość przedmiotu to suma
  wartości jego ulepszeń; zapisuje się też w PDC (`upgradetable:upgrade_value`).
- **Lore przedmiotu** (`item-lore:`) - placeholdery `<value>`, `<level_ID>`, `<value_ID>`, `<max_ID>`,
  `<upgrade_ID>` (gotowa linia, np. ` - Efficiency: 5`), `<upgrades>` (wszystkie linie), `<upgrade_count>`.
Wiadomości: `language/en.yml`, `language/pl.yml` (MiniMessage).

## Struktura
```
UpgradeTable            główna klasa (initialize / reload)
configuration/          PluginConfiguration (config.yml + język)
messages/               Message, Messages
registry/               KeyManager, ParsingException
upgrade/                ToolType, Upgrade, LevelRange, CostTier, ItemRequirement, ValueSpec,
                        UpgradeRegistry, UpgradeService, ItemLoreRenderer
drill/                  DrillRegistry, DrillManager, DrillService, DrillLoreRenderer, DrillData, AreaShape...
economy/                VaultManager (bezpieczny dostęp), VaultHook (jedyna klasa używająca Vaulta)
table/                  TableManager (bloki z /upgradetable apply)
gui/                    UpgradeTableGui (InvUI)
handler/                ListenerHandler + listeners
command/                CommandBase + drzewo /upgradetable
```
