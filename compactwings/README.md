# Wings (Fabric 1.21.11)

Gratis vleugels-menu. Druk op **K** in het spel om te kiezen uit 16 vleugels.
Je keuze wordt onthouden (config/wings.txt).

## Bouwen
**Via GitHub (makkelijkst):**
1. Maak een gratis account op github.com en klik op "New repository" (naam: wings).
2. Upload alle bestanden uit deze map (ook de verborgen map `.github`).
3. Ga naar het tabblad "Actions", wacht tot "build" groen is.
4. Klik op die run, onderaan bij "Artifacts" download je `Artifacts`. In het zipje zit `wings-1.0.0.jar`.

**Op je computer:** installeer Java 21 of nieuwer, open een terminal in deze map en run `./gradlew build` (Windows: `gradlew build`). Het bestand staat dan in `build/libs/wings-1.0.0.jar`.

Zet het .jar bestand in je `mods` map, samen met Fabric API.

## Anderen zien jouw vleugels?
Alleen als de **server** de mod ook heeft. Zonder de mod op de server zie je alleen je eigen vleugels.
