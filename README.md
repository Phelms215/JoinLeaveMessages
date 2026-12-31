## JoinLeave Messages

Server-side mod that by default disables the vanilla join/leave messages. The configuration below
lets you bring them back, customise them (colours, first-join, rename and private welcome messages)
or write them in any language - the config file is read as UTF-8, so Korean, Japanese, Chinese,
Cyrillic etc. work as typed.

Downloads: [Modrinth](https://modrinth.com/mod/joinleavemessages) -
Source: [GitHub](https://github.com/Phelms215/JoinLeaveMessages) -
Issues: [GitHub issues](https://github.com/Phelms215/JoinLeaveMessages/issues)

| Minecraft | Fabric | NeoForge | Forge |
|---|---|---|---|
| 26.4 | 2.2.0 | 2.2.0 | |
| 26.3 | 2.2.0 | 2.2.0 | |
| 26.2 | 2.2.0 | 2.2.0 | |
| 26.1 - 26.1.2 | 2.2.0 | 2.2.0 | |
| 1.21.9 - 1.21.11 | 2.2.0 | 2.2.0 | |
| 1.21.5 - 1.21.8 | 2.2.0 | 2.2.0 | |
| 1.21.2 - 1.21.4 | 2.2.0 | 2.2.0 | |
| 1.21 - 1.21.1 | 2.2.0 | 2.2.0 | |
| 1.20.5 - 1.20.6 | 2.2.0 | | |
| 1.20.3 - 1.20.4 | 2.2.0 | | |
| 1.20.2 | 2.0.1 (legacy) | | 2.0.1 (legacy) |
| 1.19.3 - 1.20.1 | 2.0.1 (legacy) | | 2.0.1 (legacy) |
| 1.18.2 | 2.0.1 (legacy) | | 2.0.1 (legacy) |

The Fabric builds no longer need Fabric API.

#### Vanished players
Works with [Vanish](https://modrinth.com/mod/vanish) on Fabric and [Vanishmod](https://modrinth.com/mod/vanishmod)
on NeoForge. When a vanished player joins or leaves, only players who can see them get the message. When someone
vanishes or comes back, everyone gets your normal leave or join message, if you have those turned on.

#### Configuration File:</strong> Location At config/joinleavemessages.properties
```
# WARNING: Enables debug for all server logs
debug = false

# use %p to replace the players name.
# use %o for the old players name (only available on rename)
# colors work with the same system as Minecraft MOTD

# Send a message when a player joins a server for the first time
first_join_message_enabled              = false

# Defaults to in game join message if set to false
custom_first_join_message               = false
custom_first_join_message_text          = \u00a75\u00a7lWelcome to our server for the first time %p!

# Send a message the first time a player joins after changing their minecraft name
rename_message_enabled                  = false
custom_rename_message                   = false
custom_rename_message_text              = Hello %o or should I say %p!

# Send a message anytime a player joins the server
# Is NOT sent with the first join message
join_message_enabled                    = false
custom_join_message                     = false
custom_join_message_text                = Hello again %p!

# Send a message anytime a player leaves the server
leave_message_enabled                   = false
custom_leave_message                    = false
custom_leave_message_text               = \u00a7e\u00a7l%p signs off!

# Send a private message when the player first joins.
private_first_join_message              = false
private_first_join_message_text         = Glad you are here %p! If you need any help just let us know!

# Send a message only to the user who signed on.
# Is NOT sent with the first private join message
private_join_message                    = false
private_join_message_text               = Welcome back %p! If you need any help just let us know!
```

## Building

Modern targets (Minecraft 1.20.4 and newer) build from the repository root with Gradle 9 / Java 25
(the wrapper fetches a matching JDK; the 1.20.x/1.21.x targets compile with Java 21):

```
./gradlew :common:test collectJars        # every jar ends up in build/libs/
./gradlew :fabric:1.21.11:build           # one target
./gradlew :fabric:1.21.11:runServer       # dev server in fabric/1.21.11/run
```

Layout:

* `common/` - loader-independent config/logging code (+ tests)
* `modern/src/main` - the Mojang-mapped mixin and logic shared by Fabric and NeoForge
* `modern/src/names-*` - the two user-cache APIs (`gameprofilecache` up to 1.21.8, `nameandid` from 1.21.9)
* `modern/fabric`, `modern/neoforge` - loader entry points and metadata
* `fabric/<mc>/gradle.properties`, `neoforge/<mc>/gradle.properties` - one per Minecraft version (versions, declared range)
* `legacy/` - the original 1.18.2 - 1.20.2 builds (`cd legacy && ./gradlew BuildAllMinecraft`, Gradle 8 on Java 17);
  their sources are still in `fabric/1.18.2|1.19.3|1.20.2` and `forge/*`

Adding a Minecraft version is usually just a new `fabric/<mc>/gradle.properties` (and/or `neoforge/<mc>/`)
plus a line in `settings.gradle`.

Publishing: publishing a GitHub release runs `.github/workflows/publish.yml`, which builds all
targets and uploads each jar to Modrinth with its loader and game versions.

## Support This Project
Never required, but always appreciated. 

[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/B0B1J6ITH)
