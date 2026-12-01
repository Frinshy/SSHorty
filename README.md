# SSHorty

Run the commands you use all the time on your servers with a single tap. Save your SSH servers and your favourite
commands once, then restart containers, update your Raspberry Pi or check disk space without opening a terminal.

<p align="center">
  <img src="screenshots/snippets.png" alt="Snippets: saved commands, each with the server it runs on" width="23%">
  <img src="screenshots/servers.png" alt="Servers: three online, one offline" width="23%">
  <img src="screenshots/editor.png" alt="Editing a snippet: name, description, server, command and ask before running" width="23%">
  <img src="screenshots/settings.png" alt="Settings: theme, dynamic colors, version, developer and source code" width="23%">
</p>

## Features

- **Snippets:** save a command, pick the server it runs on and run it with one tap. You see right away whether it
  worked, and the output is one tap away. `sudo` just works: SSHorty enters your password when it asks.
- **No accidents:** snippets ask before running by default, so a stray tap can't reboot your server. Turn it off per
  snippet for one-tap runs.
- **Servers:** all your SSH servers in one list, with a live status showing which ones are online.
- **Material 3 Expressive** design with light and dark theme and colors from your wallpaper.
- **Private:** no account, no tracking, no ads. Everything stays on your phone.

## Install

Download the latest `SSHorty-<version>.apk` from [Releases](../../releases/latest) and open it on your phone (Android 7.0 or newer).
If Android asks, allow installing unknown apps. To update, install a newer APK the same way; your data is kept.

Want new features early? Every change is also published as a `dev-<number>` prerelease on the
[releases page](../../releases).

## Getting started

1. In **Servers**, tap **+** and enter the host, port (usually `22`), user name and password.
2. In **Snippets**, tap **+**, pick the server and enter a command, e.g. `sudo apt update && sudo apt upgrade -y`.
3. Tap **▶** next to the snippet and confirm to run it. Tap **Details** on the message to see the output.

Tap a server or snippet to edit or delete it.

On Android 17 and newer, SSHorty asks for access to **nearby devices**. That's Android's name for local network
access, which the app needs to reach servers on your home network. It doesn't use your location.

## Good to know

- Sign-in is by password only; SSH keys aren't supported yet.
- Server host keys aren't verified, so use SSHorty on networks you trust (e.g. at home or over a VPN).
- Your servers and passwords are kept out of cloud backups.

## Contributing

Issues and pull requests are welcome. To build, open the project in Android Studio or run `./gradlew installDebug`
with a phone connected. Please run `./gradlew lint test` before opening a pull request.

Release builds are shrunk with R8. If something works in a debug build but not in a release build
(`./gradlew installRelease`), it most likely needs a keep rule in `app/src/main/keepRules/rules.keep`.

## License

[GPL-3.0](LICENSE)
