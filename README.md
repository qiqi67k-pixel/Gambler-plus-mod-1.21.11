# Donut Tracker (Fabric, Minecraft 1.21.4)

Client-side mod with:

- **Text overlays** – put any text on your screen, change its colour, size, shadow/background, and drag it wherever you want.
- **Profit/loss tracker** for DonutSMP – reads your money and shows how much you've made or lost this session.
- **Sessions** – every session is saved with its date, length and profit/loss; you can browse history, delete sessions, or add past ones by hand.

## Build

You need **JDK 21**.

1. Open this folder in IntelliJ IDEA (it imports the Gradle project), or run `gradle build` in a terminal.
   (If you want a wrapper script: `gradle wrapper --gradle-version 8.12`.)
2. The jar is in `build/libs/donut-tracker-1.0.0.jar` (not the `-sources` one).
3. Put it in your `.minecraft/mods` folder together with **Fabric Loader** and **Fabric API** for 1.21.4.

## Use

Press **Right Shift** in game (rebind under Controls > Donut Tracker) to open the GUI.

### Overlay tab
- `<` `>` switch between your texts, **+ Add** / **Delete** manage them.
- Type the text, pick a colour (swatches or a hex code like `FF8800`), toggle Visible / Shadow / Background / Rainbow, resize with `-` `+`.
- **Move on screen** opens a drag editor: drag with the mouse, arrow keys nudge (Shift = 10px), scroll to resize, Esc when done.
- Live placeholders you can use in any text: `{profit}` (this session), `{total}` (all sessions), `{balance}`, `{session}` (timer).
- "Green/red by profit" colours the text green when you're up and red when you're down.

### Tracker tab
- Shows your balance, this session's profit/loss and your all-time total.
- **Start/Stop session**, **Reset session**, **Auto session** (starts a session when your balance is first read and saves it when you disconnect).
- **Scoreboard word** – the mod looks for a sidebar line containing this word (default `money`) and reads the amount next to it. If DonutSMP labels it differently, change the word.
- **Manual win/loss** – add an amount like `-500k` or `+2.5M` to the current session by hand.
- **Set balance** – fallback if your balance can't be read automatically.
- **Only on DonutSMP** – tracking only runs on servers whose address contains "donut". Turn it off to test elsewhere.

### Sessions tab
Lifetime total, best/worst/average, and a paged list of past sessions (newest first). `X` deletes one. Use the bottom row to add a session by hand (name + profit/loss).

## Good to know

- Profit is simply *balance now − balance at session start*, so it counts everything that changes your money (selling, buying, /pay, gambling), not just gambling.
- If the scoreboard shows abbreviated numbers (e.g. `1.25M`), changes smaller than the rounding won't show up.
- Settings and sessions are saved in `.minecraft/config/donuttracker.json`.
- I couldn't test this against a live DonutSMP or compile it against Minecraft in my environment, so the balance-reading format (scoreboard line / `/bal` chat message) is the part most likely to need a tweak.
