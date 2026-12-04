Ivelisse Garcia, Ali Sobhy
CSC413-01
12/3/2026

M9-Pitch

1. GROUP MEMBERS (2)
   - Name: Ivelisse Garcia
   - GitHub Username: ivelisseg5
   - What to work on: Sound-effects & AI-narrator voice lines (base goal), special effects (stretch goal)
   
   - Name: Ali Sobhy
   - GitHub Username: asohby04
   - What to work on: Voice Agent implementation (base goal), special effects (stretch goal)

2. THE IDEA
    A Jujutsu-Kaisen inspired chess game that implements special effects from the show and an AI-voice agent to say funny voicelines after players make certain moves.  

3. WHY IT'S INTERESTING
   It's interesting because it adds a slight creative element to the project, when we were talking about adding in an AI-commentator we thought the voice should sound like Jujutsu-Kaisen's narrator. From there, it snowballed into us potentially using an API key to have our agent sound just like the anime's narrator and have it comment on real plays. When talking about the characters and the show in general it sort of just felt right to incorporate the characters themselves into the game. Changing the chess pieces png's to png's of the characters (maybe we can even add in a table-of-contents or rules tab to show which characters are which specific pieces)

4. BASE GOAL
    Music starts as soon as the player makes their first move. The voice agent will make a comment on the players move, whether it's valid or invalid, if a player is in check, if a piece gets a promotion and when a player wins or loses. There could be a tab at the bottom that shows the text of what the narrator is saying at the bottom of the board view. When the game ends, a window pops up asking the player if they want to quit or play again. Pressing "play-again" will start a fresh game. 

5. STRETCH GOAL
    Honestly, the hardest part of this project is going to be implementing the AI-voiceover and having it sound similar to the narrator from the anime. But we decided that our stretch goal would be some UX/UI changes to make the project more fun, for example changing the chess-piece PNG's to the anime character PNG's and adding in a table of contents, so as to not have the players get confused as to which pieces do which moves. As well as adding in a pop-up PNG and voice lines from characters in the show too depending on which side wins. 

6. HOW IT WORKS
    We'll add a new interface called Narrator that gets called when the voice agent needs to speak. The voice agent should not listen to the player. We'd need a couple helper functions (or a separate file) that append the lines said by the agent to a list so some of the lines can get reused (not too sure if this will work but it's worth a try?) The GameController should be implemented into this file in some way so that way the narrator can access player actions, maybe the game controller can get scripted. 

7. WHAT IT BREAKS
   For the GameController, if the player were to play again the [private final Game game] object can no longer be final, unless the view builds an entirely new controller to start a new game but that can get kind of messy. Every method on BoardView finishes before the next one starts, but a voice agent can't do that. When render is called everything loads immediately, but there's going to be a delay in when things happen in the game vs when the voice agent is speaking. Printing 2 lines of text onto the view is possible but speaking them is the harder part. We'd have to queue up voice lines in anticipation of something happening and potentially cutting it off in the event that something else happens in the game. 

8. RISK
   There's a possibility that the voice agent might not speak when it needs to, it could stay silent for long periods of time when it shouldn't. Another huge issue that could arise is the agent speaking continuously nonstop, speaking before the game starts, and there's a possibility it might break the GameController if something gets overwritten. Some voice lines might not even finish, it could loop on the same word, so much can go wrong. 