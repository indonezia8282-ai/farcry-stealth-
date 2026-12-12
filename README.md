
Far Cry Stealth [TACZ] — Техническая документация проекта


1. Суть мода

• Игра и загрузчик: Minecraft 1.20.1, Minecraft Forge 47.x (modId = "farcry_stealth").
• Назначение: Стелс-механики, направленное конусное зрение (130°), индикация обнаружения из Far Cry 5 и акустическая реакция мобов на оружие Timeless and Classics Zero (TACZ) с поддержкой мультиплеера.

2. Структура проекта

• build.gradle / settings.gradle — сборка ForgeGradle 1.20.1 (Java 17).
• .github/workflows/build.yml — автосборка .jar в GitHub Actions.
• src/main/resources/META-INF/mods.toml — описание мода.
• src/main/java/com/farcry/stealth/FarCryStealthMod.java — весь исходный код (серверная логика ИИ, пакеты CrawlPacket, GunshotPacket, SyncDetectionPacket, GUI настроек StealthConfigScreen и клиентский рендер ClientEvents).

3. Реализованный функционал

• Конус зрения и скрытность: обзор мобов строго по повороту головы (yHeadRot), проверка стен (hasDirectLineOfSight), скрытность в траве (isPlayerInGrass), ползание на C (CrawlPacket), удар в спину ×3 (onBackstab).
• Интеграция с TACZ: выстрелы без глушителя привлекают враждебных мобов в радиусе 48 блоков (handleServerGunshot), с глушителем — бесшумны.
• Защита ванильного поведения (isStrictlyVanillaMob / isVanillaNeutralBehavior): Эндермены, Големы, Пчёлы, Зомби-пиглины, Пиглины в золоте, Волки (включая защиту прирученных), Дельфины, Белые медведи, Ламы, Панды, Пауки днём, Утопленники днём на суше, Варден, Лиса, Иглобрюх и Коза не агрятся на выстрелы без глушителя и сохраняют свои ванильные триггеры и стайный агр.
• Настройки: переключатель видимости конуса обзора в меню Mods -> Far Cry Stealth -> Config (StealthConfigScreen).

4. Правила для новых чатов

• Сборка происходит через GitHub Actions (локального IDE нет).
• При обновлении кода через PowerShell дженерики (List<DetectionArcData>, Optional<UUID>) подставляются через [char]60 / [char]62, чтобы избежать обрезания угловых скобок при копировании из браузера.