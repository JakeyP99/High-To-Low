# High to Low

Android drinking game in Java. The package is still `com.mydomain.countingdowngame`.
Quick build check: `./gradlew assembleDebug -q`. There are no tests in the repo.

## Design decisions

- White and navy only. No teal, and no large blocks of dark blue.
- Home screen: original layout plus the spinning countdown wheel (kept thin) and rising fizz.
  Bubbles are on the home screen only, and must disappear behind buttons. A full arcade-style redesign was tried and rejected.
- Choose Mode popup: a 2x2 grid of cards (icon, name, short line saying what the mode does), white with navy outlines.
- Class picker: a character select screen. The chosen class stands on a stage at the top with ability cards below it,
  and a small round portrait of every class to pick from. No swiping, no hidden text.
- Player selection: players sit around a table in turn order, with no count or text in the middle.
  The table starts small with 2 seats and grows as players join, up to full size at 6. After that the seats shrink.
  Hold a player to edit or delete. The "+" tile creates a player. In Standard Mode a player joins the table
  only after confirming a class. The Play button is narrow in width.
- Number choice: Quick (10), Normal (100) and Long (5000) buttons, or type any number. No random button.
  "About X rolls" shows the average game length. The last number is remembered.
  Start is disabled while faint, with no sound or vibration.
- Roulette uses the same screen but asks "How many chambers?" with buttons for 2 to 9. Each player always gets 1 bullet.
H
## Game rules decided (don't "fix" these)

- Lower numbers give higher odds of winning a class in Class Hunt and Crazy. This is intended.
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
