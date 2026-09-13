# Walkthrough - Quiz Run Game Mode

I have implemented the new **Quiz Run** game mode. This mode focuses on trivia mastery—players must use unlimited quiz questions to skip their turns. An incorrect answer forces the player to generate the number.

## Changes Made

### Core Logic & Setup
#### [Game.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/game/Game.java)
- **New Game Mode**: Added `QUIZ_RUN` to the `GameMode` enum to support the new logic branch.

#### [HomeScreen.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/home/HomeScreen.java) & [home_screen_choose_mode.xml](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/res-home/layout/home_screen_choose_mode.xml)
- **Mode Selection**: Added a "Quiz Run" button to the game mode selection dialog with a custom icon (`books`) and description.

#### [PlayerChoice.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/playerChoice/PlayerChoice.java)
- **Automated Class Selection**: When `QUIZ_RUN` is active, the game skips the character class selection dialog and automatically assigns `NO_CLASS` to all selected players.

### Gameplay Experience
#### [MainActivityGame.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/mainActivity/MainActivityGame.java)
- **Button Locking Logic**: Introduced `isGenerateButtonUnlocked` to track turn progress. The Generate button starts disabled and transparent at the beginning of each turn.
- **Infinity Wildcards**: In this mode, the Wild Card button displays the infinity symbol (`∞`) and no longer consumes player wildcard counts.
- **Quiz-Only Questions**: Forced the wildcard system to only select Quiz questions, ignoring Task and Truth settings.
- **Dynamic UI States**: Updated `enableButtons` to handle the conditional activation/transparency of the Generate and Wild Card buttons based on quiz results.

#### [ActiveAbilities.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/mainActivity/classAbilities/ActiveAbilities.java)
- **Hide Abilities**: Completely hid the Class Ability button in `QUIZ_RUN` mode since no classes are active.

#### [WildCardQuiz.java](file:///C:/Users/Jake/AndroidStudioProjects/High-To-Low/app/src/main/java/com/mydomain/countingdowngame/mainActivity/wildCards/WildCardQuiz.java)
- **Custom Feedback**: Updated the final quiz messages to provide mode-specific instructions (e.g., "Your turn is skipped" or "You must now roll the number").

## Verification Results
### Manual Verification
- **Mode Entry**: Navigated to Home -> Quick Play -> Quiz Run and confirmed successful transition.
- **Setup**: Verified that selecting players immediately adds them to the game without a class popup.
- **Gameplay**:
    - Confirmed Generate button is disabled/transparent initially.
    - Confirmed Wild Card button shows `∞`.
    - **Correct Answer**: Confirmed turn is skipped and advances to the next player.
    - **Incorrect Answer**: Confirmed Generate button becomes active and Wild Card button becomes disabled/transparent.
    - **Roll**: Confirmed rolling the number resets the state for the next player.
