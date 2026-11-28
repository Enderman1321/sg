# Visualsy+ (Fabric, Minecraft 1.21.4)

Etap 1 + 2: ClickGUI z configami i zmianą fontu, komendy `/aura config ...`, moduły Combat, HUD, Custom Crosshair.

## Jak zbudować jara
**GitHub Actions (polecane):** wrzuć ten folder do repo -> zakładka Actions -> `build` -> artefakt `visualsy-plus` (jar).
**Lokalnie:** JDK 21 + Gradle 8.12:  `gradle build`  -> `build/libs/visualsy-plus-0.3.0.jar`
Wymagane: Fabric Loader >= 0.16, Fabric API, MC 1.21.4. Mod jest client-only.

## Sterowanie
- **Right Shift** - ClickGUI (LPM: włącz/wyłącz moduł, PPM: ustawienia; w ustawieniach LPM/PPM zmienia tryb, suwaki przeciągasz)
- Zakładka **HUD -> Edit HUD positions** (albo Settings) - przeciąganie elementów HUD
- `/aura gui`
- `/aura config share` - kopiuje kod do schowka (zapisuje tylko wartości różne od domyślnych, więc jest krótki)
- `/aura config load <kod>` albo samo `/aura config load` - wczytuje kod ze schowka (czat ma limit 256 znaków)
- `/aura config save <nazwa>`, `/aura config use <nazwa>`, `/aura config delete <nazwa>`, `/aura config list`
- Pliki: `config/visualsy_plus/current.json` i `config/visualsy_plus/configs/*.json`

## Moduły
Combat: Hit Marker, Damage Numbers, Hit particles, Hit Bubbles, Target ESP, Totem pop, Hit Color, Hitbox Customizer
HUD: Hud Style, Watermark, Target HUD (3 layouty + opcje), Potions, Cooldowns, Combo Counter, Cooldown Ring, Custom Crosshair

## Własny font
W ClickGUI -> Settings -> GUI font -> "Custom". Domyślnie wskazuje na font `uniform`. Żeby dać własny, zrób resource pack
z plikiem `assets/visualsy_plus/font/custom.json` (provider `ttf` + plik `.ttf`).

## Etap 3 (jeszcze nie zrobiony)
Kill efekty (+ tung tung sahur), pelerynki na elytrze, Player Animations, Custom Sky, Cinematic Text, więcej saturation, optymalizacja FPS, ranga Discord.


## Etap 3 (dodane)
Kill Effect (w tym Tung Tung Sahur), Hit Sounds, Jump Circles/Particles, Ambient Particles, Trails, Halo, China Hat, Atmosphere, Custom Sky, Aspect Ratio, Fullbright, Swing Animations, Hurt Cam, Performance, Cinematic Text (`/aura cinematic <tekst>`).
Nie zrobione: Motion Blur, Color Saturation (shader), pelerynki na elytrze, Player Animations, ranga Discord (wymaga serwera).

## v0.2 - przebudowa wizualna
- ClickGUI: animacja otwarcia, płynny scroll, **wyszukiwarka** (po prostu pisz), poświata włączonych modułów, gradientowe logo.
- HUD: nowe szkło (cień, gradient, ramka, gradientowa linia), styl **Neon**, kolorowy Watermark (FPS/ping), Target HUD z pop-in i śladem obrażeń, paski czasu w Potions, pasek czasu i kolory tierów w Combo, gładszy Cooldown Ring.
- Świat: Target ESP z kometami (+ tryby Dashed, Cylinder), glow na ringach/Halo, China Hat z gradientem, Trails z gradientem i trybem Ribbon, **Shockwave** po zabójstwie, **Vignette** w Color Saturation.
- Hit Marker rozszerza się z białym błyskiem, Damage Numbers rosną z obrażeniami, płynniejsze floating texty.

## v0.2 - nowe moduły HUD
Info HUD (XYZ, kierunek, prędkość), Armor HUD (pancerz + % wytrzymałości), Item Counter (totemy, kryształy, perły, gapple), Keystrokes (WASD + spacja), Low Health Warning (pulsujące czerwone krawędzie przy niskim HP). Wszystkie przeciągasz w HUD -> Edit HUD positions.
Dodatkowo: CPS Counter, Clock (czas realny + w grze), Nearby Players (najbliżsi gracze z HP i dystansem), Session Stats (trafienia, zabójstwa, najlepsze combo).
Układ HUD: domyślne pozycje nie nakładają się (lewa kolumna / prawa kolumna / klawisze na dole). Jeśli masz stary zapis pozycji: ClickGUI -> HUD -> "Reset HUD layout to defaults" albo klawisz L w edytorze HUD. Motywy kolorów: ClickGUI -> Click GUI -> Colour theme.
Compass (pasek kierunków na górze ekranu) i Death Point (po śmierci: współrzędne na czacie, wiązka światła w miejscu śmierci i dystans na ekranie).


## v0.3 - Cosmetics + emotki (nowa zakładka "Cosmetics" w ClickGUI)
Wszystko jest rysowane po stronie klienta (line-art w stylu reszty moda), więc widzisz to tylko Ty. Każdy moduł ma przełącznik
"Other players" - wtedy rysuje to samo także na innych graczach (u nich nic się nie zmienia, widzisz to tylko Ty).
Cosmetics widać w trzeciej osobie (w pierwszej osobie nie rysują się na Tobie). Ukrywają się podczas lotu na elytrze, pływania i czołgania.
- **Wings** - style: Angel, Bat, Butterfly, Fairy. Rozmiar, kąt rozłożenia, machanie (Off / w powietrzu / zawsze), gradient, glow, kolor.
- **Cape** - kołysząca się peleryna (rusza się przy bieganiu, uniku w bok i spadaniu). Wzory: Grid, Stripes, Dense mesh; szerokość, długość, gradient.
- **Ears** - Cat, Rabbit, Fox, Bear, Mouse, Elf, Devil horns. Rozmiar, pochylenie, opadanie (królik), drganie, ruch przy skokach, kolor środka ucha.
- **Tail** - Cat, Fox (biała końcówka), Bunny (pompon), Devil (grot). Rozmiar, merdanie.
- **Emotes** - 12 emotek nad głową (serce, uśmiech, smutek, złość, GG, czaszka, gwiazda, nuta, xD, cool, ogień, zzz) z animacją i cząsteczkami.
  Klawisz **B** otwiera koło emotek (klik albo 1-9, 0, -, =), albo `/aura emote <nazwa>` (np. `/aura emote heart`). Klawisz zmienisz w Controls.


## v0.4 - przezroczyste GUI + Spotify
- **ClickGUI** przebudowane: czarne, przezroczyste "szkło" (widać grę pod spodem), wąski pasek ikon po lewej (nazwa zakładki po najechaniu),
  karty modułów w dwóch kolumnach (ikona, nazwa, opis, `>` = ustawienia, biały przełącznik), licznik `5/15`, wyszukiwarka i przycisk zamknięcia.
  Na małym oknie / dużym GUI scale okno samo się zmniejsza, a karty przechodzą w jedną kolumnę.
- **Music HUD** (HUD -> Music): czarna kapsuła na górze ekranu, wjeżdża gdy puścisz muzykę w Spotify. Tytuł + wykonawca, equalizer, czas i pasek postępu.
  Ustawienia: Spotify only, Center on screen, Equalizer, Show time, Progress bar, Hide after pause.
  Pozycję zmienisz w HUD -> Edit HUD positions (wyłącz "Center on screen", jeśli chcesz przesuwać też w poziomie).
- **Zakładka Music** w ClickGUI: pełny odtwarzacz (płyta, tytuł, pasek, przyciski prev / play-pause / next) + ustawienia paska.
- Komendy: `/aura music playpause`, `/aura music next`, `/aura music prev`.
- Jak to działa: Windows - systemowa sesja multimediów (ukryty PowerShell, bez żadnych bibliotek); macOS - AppleScript; Linux - `playerctl`.
  Działa z aplikacją Spotify (desktop). Spotify w przeglądarce widać po wyłączeniu "Spotify only".
