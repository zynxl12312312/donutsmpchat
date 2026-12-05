# Chat Giveaway (Fabric 1.21.11, client side)

## Build on GitHub
1. Make a new repo and upload everything in this folder, including the .github folder.
2. Open Actions, wait for "build", download the "chatgiveaway" artifact.
3. Put chatgiveaway-1.0.0.jar (not -sources) into .minecraft/mods together with Fabric API.

## Use
/chatgiveaway https://www.tiktok.com/@name/live   set the stream
/chatgiveaway start 5m                            show widget, picks a winner instantly
/chatgiveaway stop                                stop and remove widget
/chatgiveaway skip                                pick someone else
/chatgiveaway test <name>                         fake a !join while running

Viewers type: !join TheirMinecraftName
A winner is settled when the server says "You paid <name> <amount>".
