# DEA Labs LAN Chat (Android Java + XML)

Offline peer-to-peer LAN chat application for Android (`com.dealabs.landchat`). Works over Wi-Fi routers or Android Mobile Hotspots with zero internet, zero SIM cards, and zero cloud servers.

## Project Structure
- `app/src/main/java/com/dealabs/landchat/activities/` — Splash, Setup, Home, Host, Join, Group Chat, Private Chat, Settings, Profile
- `app/src/main/java/com/dealabs/landchat/network/` — `ChatServer` (`ServerSocket` port 5000), `ChatClient` (`Socket` auto-reconnect), `LanScanner` (UDP discovery), `MessageProtocol` (JSON)
- `app/src/main/java/com/dealabs/landchat/database/` — Room SQLite persistence (`ChatDatabase`, `MessageDao`, `UserDao`, `ChatRoomDao`)
- `app/src/main/java/com/dealabs/landchat/adapters/` — `MessageAdapter`, `UsersAdapter`, `OnlineMembersAdapter`, `PrivateChatAdapter`, `RecentRoomsAdapter`
- `app/src/main/java/com/dealabs/landchat/utils/` — `NetworkUtils`, `TimeUtils`, `NotificationUtils`, `ReactionUtils`, `PrefsManager`, `QrUtils`
- `.github/workflows/` — Automated Debug APK (`build.yml`) and tagged Release APK (`release.yml`)
