# EventItems 1.0.0

Plugin do Paper 1.21.x (Java 21). Eventowe przedmioty z zdolnościami, definiowane w `config.yml`.

## 1. Zbuduj plik JAR

Potrzebujesz JDK 21 oraz Mavena 3.9+ (albo IntelliJ IDEA, który ma Mavena wbudowanego).
Maven musi mieć dostęp do `https://repo.papermc.io`, bo stamtąd pobiera `paper-api`.

W katalogu z plikiem `pom.xml` uruchom:

```
mvn clean package
```

Gotowy plugin: `target/EventItems.jar`

W IntelliJ: otwórz `pom.xml`, potem Maven → EventItems → Lifecycle → `package`.

## 2. Instalacja

1. Skopiuj `EventItems.jar` do folderu `plugins/` na serwerze.
2. Zrestartuj serwer. Przy pierwszym starcie powstanie `plugins/EventItems/config.yml`.

## 3. Komendy

| Komenda | Opis |
|---|---|
| `/eventitem give <gracz> <id> [ilość]` | daje przedmiot graczowi online (alias `/ei`) |
| `/eventitem list` | lista ID przedmiotów |
| `/eventitem reload` | przeładowanie `config.yml` bez restartu |

Uprawnienie `eventitems.admin` ma domyślnie tylko operator (op).

Przykład: `/ei give Steve lodowy_excalibur 1`

## 4. Przedmioty w domyślnym configu

- `lodowy_excalibur`: zamraża wroga przy trafieniu, prawy klik to lodowy piorun
- `pajeczy_miecz`: stawia pajęczyny 3×9 wokół wroga
- `kosa_zabojcy`: zamyka atakującego i wroga w klatce 9×9

## 5. Własne przedmioty

Dopisz wpis w `plugins/EventItems/config.yml` i wpisz `/eventitem reload`.
Typy zdolności oraz pola, których używają, są opisane w komentarzach na początku configu.
