# Implementation Plan - Quiz Run Game Mode

Add a new game mode named **Quiz Run** where players don't have classes and have unlimited wildcard quiz questions. Answering correctly skips the turn; answering incorrectly forces number generation.

## Proposed Changes

### Core Game Definitions
#### [MODIFY] [Game.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/game/Game.java)
- Add `QUIZ_RUN` to `GameMode` enum.

### Home Screen Selection
#### [MODIFY] [home_screen_choose_mode.xml](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/res-home/layout/home_screen_choose_mode.xml)
- Add a new selection button for Quiz Run mode.

#### [MODIFY] [HomeScreen.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/home/HomeScreen.java)
- Bind click listener for Quiz Run mode button.

### Player Selection
#### [MODIFY] [PlayerChoice.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/playerChoice/PlayerChoice.java)
- Skip class choice popup and auto-assign `NO_CLASS` when `QUIZ_RUN` is active.

### Gameplay Logic & UI
#### [MODIFY] [MainActivityGame.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/mainActivity/MainActivityGame.java)
- Add tracking flag `isGenerateButtonUnlocked`.
- Disable/fade the generate button at the start of a turn if in `QUIZ_RUN` mode.
- Render infinity symbol `∞` for wildcards.
- Force only quiz wildcards to be selected.
- Modify `wildCardContinue` to handle turn skipping on success or button unlocking on failure.

#### [MODIFY] [ActiveAbilities.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/mainActivity/classAbilities/ActiveAbilities.java)
- Hide the class ability button in `QUIZ_RUN` mode.

#### [MODIFY] [WildCardQuiz.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/mainActivity/wildCards/WildCardQuiz.java)
- Customize final feedback text for Quiz Run mode rules.

## Verification Plan
### Manual Verification
- Verify mode selection on Home Screen.
- Verify automatic skipping of class selection.
- Test correct answer -> advances turn immediately.
- Test incorrect answer -> enables Generate button, disables Wildcard.
