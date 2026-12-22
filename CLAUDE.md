# High to Low

Android drinking game in Java. The package is still `com.mydomain.countingdowngame`.
Quick build check: `./gradlew assembleDebug -q`. There are no tests in the repo.
To see any screen or popup without playing: run "Screen Gallery" in Android Studio (or `./gradlew showGallery`).
It is a separate app in `app/src/gallery` with its own players and statistics. Add new screens to `GalleryScreens`. It opens muted.
Its first page stays short: each `category` card holds `group`s that fold open inside it. Put new screens in an existing group.
After finishing a change, always run `./gradlew showGallery` to put it on Jake's connected phone. No need to ask.

## Design decisions

- White and navy only. No teal, and no large blocks of dark blue.
- Home screen: original layout plus the spinning countdown wheel (kept thin) and rising fizz.
  Bubbles are on the home screen only, and must disappear behind buttons. A full arcade-style redesign was tried and rejected.
- Choose Mode popup: a 2x2 grid of cards (icon, name, short line saying what the mode does), white with navy outlines.
- Class picker: two calm pages. First only the icon and name of every class, then the tapped class with its abilities in large
  text (18sp or more). No quotes, no boxes around things, no swiping. No Class is picked straight away.
- Player selection: players sit around a table in turn order, with no count or text in the middle.
  The table starts small with 2 seats and grows as players join, up to full size at 6. After that the seats shrink.
  Hold a player to edit or delete. The "+" tile creates a player. In Standard Mode a player joins the table
  only after confirming a class. The Play button is narrow in width.
- Drawing a portrait: the canvas is round, as every photo is shown in a circle. Pen, fill, eraser and stickers, with only the
  chosen tool's options showing. Stickers can be dragged, pinched, or dragged off to remove. The dice makes a random face.
- Number choice: Quick (10), Normal (100) and Long (5000) buttons, or type any number. No random button.
  "About X rolls" shows the average game length. The last number is remembered.
  Start is disabled while faint, with no sound or vibration.
- Roulette uses the same screen but asks "How many chambers?" with buttons for 2 to 9. Each player always gets 1 bullet.
- Game screen: the round roll button is a glass holding the drinks in play. It fills as drinks are added, sloshes on a roll,
  tips when the phone is tilted and cracks and smashes when someone hits 0 (`ShatterView`), or mends if they are saved.
  Get Out of Jail Free is always shown being used (`JailCard`): it flies from beside the name to where the glass was. No "Saved" text on it. Its ring stays still and only spins during a roll.
  The number beats like a heart from about 30 down. Rolls slam down and hold before the turn passes, longer when tense,
  with short callouts for memorable rolls ("Phew!", "Timber!"). The next player waits beside the current one and swoops in.
  Wildcards and ability are two cards at the bottom, with count and cooldown badges.
- The player's class icon sits on their photo. The photo and power-up icons don't highlight when held. How to play, music and exit live in the menu button, top right.
- Every popup uses `PopupFrame` (a game card with its picture in a badge on top that springs in) with `GamePopupTheme`.
  No dividers or repeated titles. Several events at once are a pile of cards you tap away one by one; wildcards flip over.
- The Gambler's three games share one card table (`GamblerGames`), with poker chips showing who owes how many drinks.
- Normal rolls spin a slot machine reel (`NumberReelView`) that slows straight onto the result. No fake near misses, and keep it readable, not blurry.
- Wildcards (`WildCardPopup`) flip in face up, with no tap to turn them over. They end on the reason, a glass per drink (`DrinkGlassesView`:
  fills when giving, tips and empties when drinking) and big words ("Give 1").
  Quiz: game show tiles A to D, a drum roll, then the answer. No countdown on questions. Truth: shown straight away, no "hold to peek".
  Task: just the task and Done, no timer. Done and Never close the card straight away: no stamps ("DONE", "INNOCENT") on cards. No "chicken out" button on tasks or truths.
- Survivor's ability slices the number in two (`NumberSliceView`), the halves drop, then the halved number lands.
- Double or Nothing asks "Activate?" Yes or No first, then is a coin toss (`DoubleOrNothing`): 0 on one side, the doubled drinks on the other. It teeters on its edge first. No third "keep my drinks" button on the coin screen.
- Confetti is drawn in code: `PopupFrame.throwConfetti(view)`. Don't use `confetti.gif`, it looks blurry.

## Game rules decided (don't "fix" these)

- Lower numbers give higher odds of winning a class in Class Hunt and Crazy. This is intended.
- Witch memory potion: one quick round so others aren't kept waiting. Seven ingredients are shown once, then repeated; the first
  mistake ends it. 0-1 right: drink 2, 2-4: give 1, 5-6: give 3, all 7: immune to 0 once. The cauldron just fills up, with no labels beside it.
- The minimum drink number is 1.
- Split the Pain rounding down on odd numbers is fine.
- When the number reaches 0 the game is over, so a Gambler bet result isn't shown.
- Quiz Magician can't be picked or won when quizzes are turned off.
- Angry Jim gains all other passives below 50, including the Troll's.
- High Stakes: +3 drinks now, but the 2 wildcards arrive on that player's next turn.

## Known open issues (as of 2026-12-21)

- Retaking a player's photo can create a new player if Android kills the app while the camera is open. Jake said to leave it for now.
- If Android kills the app mid-game, the game starts over as Classic. The fix is saving the game as it is played.
- Release builds are signed with the debug key, which Google Play won't accept.
- The December 2026 bug fixes were compiled but not confirmed on a real phone.
