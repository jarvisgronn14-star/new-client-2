# Fishlad Client (Fabric, Minecraft 1.21.11)

A PvP-focused client mod: 50 HUD/utility modules, a sectioned purple-galaxy menu,
a changeable sky backdrop, graphics settings and a resource-pack switcher.
Press **Right Shift** in a world to open the menu.

## Build it with GitHub (no installs)
1. Upload this whole folder to a GitHub repository (include the `.github` folder).
2. Open the **Actions** tab - the build starts on its own (about 10-20 minutes).
3. When it has a green tick, open the run and download the **fishlad-client** artifact.
4. Put both jars from it into your Minecraft instance's `mods` folder (Fabric 1.21.11).

## Your own sky pictures
Add 16:9 PNG files named `sky1.png` ... `sky8.png` to
`src/main/resources/assets/reefclient/textures/sky/` and rebuild.
They appear in the menu's **Sky** section.
