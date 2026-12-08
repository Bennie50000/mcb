# Jukebox Menu (Fabric, Minecraft 1.20.1)

Een blok "Muziekspeler" met een menu. Zet mp3-bestanden in `config/jukebox/` op de server,
rechtsklik op het blok, kies een nummer. Spelers in de buurt horen het.

## Bouwen
Vereist Java 17 (of nieuwer) op je pc.

    ./gradlew build          (Windows: gradlew.bat build)

De mod staat daarna in `build/libs/jukebox-menu-1.0.0.jar` (niet de `-sources` jar).

## Installeren
Zet de jar in de `mods`-map van de **server** en van **alle spelers**, samen met Fabric API 0.92.2+1.20.1.

## Gebruiken
- Craften: 1 jukebox + 1 noten-blok (shapeless), of `/give @s jukeboxmod:music_player`.
- Mp3's in `config/jukebox/` op de server. Nieuwe bestanden verschijnen bij het openen van het menu.
- Spelers downloaden elk nummer één keer van de server naar `.minecraft/jukeboxmod-cache/`.
