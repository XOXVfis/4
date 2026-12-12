# AutoRynek (Fabric 1.21.1)

Skupuje z rynku itemy tańsze niż Twój próg i wystawia je za Twoją cenę.

## Build
Potrzebny JDK 21 i Gradle 8.8+:
    gradle wrapper && ./gradlew build
Jar: build/libs/autorynek-1.0.0.jar (do folderu mods razem z Fabric API).

## Użycie
- Weź item do ręki: /ar add <maxKupnoZaSzt> <sprzedażZaSzt>
- /ar list, /ar remove, /ar start, /ar stop  (klawisz ] = start/stop)
- Otwórz GUI rynku i wciśnij F8 – w czacie dostaniesz numery slotów, itemy, lore i wykrytą cenę.
- Ustaw pod swój serwer: /ar set <klucz> <wartość>
  marketCommand, sellCommand ({price} = cena całego stacka), priceLineContains,
  priceIsPerUnit, sortSlot, sortClicks, nextPageSlot, maxPages,
  actionDelayTicks, refreshDelayTicks, marketFee, confirmItems (po przecinku)
